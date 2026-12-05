package com.kilo.mobcannon.client;

import com.kilo.mobcannon.MobCannonMod;
import com.kilo.mobcannon.common.component.MobCannonMagazine;
import com.kilo.mobcannon.common.component.MobEntry;
import com.kilo.mobcannon.common.config.MobCannonConfig;
import com.kilo.mobcannon.common.firemode.FireMode;
import com.kilo.mobcannon.common.item.MobCannonItem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.geom.EntityModelSet;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderDispatcher;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.client.resources.model.ModelResourceLocation;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;

@OnlyIn(Dist.CLIENT)
public class MobCannonItemRenderer extends BlockEntityWithoutLevelRenderer {

    private static final ResourceLocation BODY =
        ResourceLocation.fromNamespaceAndPath(MobCannonMod.MOD_ID, "item/mob_cannon_body");
    private static final ResourceLocation BODY_GENTLE =
        ResourceLocation.fromNamespaceAndPath(MobCannonMod.MOD_ID, "item/mob_cannon_body_gentle");
    private static final ResourceLocation COG =
        ResourceLocation.fromNamespaceAndPath(MobCannonMod.MOD_ID, "item/mob_cannon_cog");
    private static final ResourceLocation MAGAZINE =
        ResourceLocation.fromNamespaceAndPath(MobCannonMod.MOD_ID, "item/mob_cannon_magazine");

    // Magazine attachment pivot (model units 0..16, configurable); defaults to top-center.
    // Converted to BEWLR (0..1) at render time.

    public MobCannonItemRenderer(BlockEntityRenderDispatcher dispatcher, EntityModelSet modelSet) {
        super(dispatcher, modelSet);
    }

    @Override
    public void renderByItem(ItemStack stack, ItemDisplayContext mode, PoseStack poseStack, MultiBufferSource buffer, int light, int overlay) {
        Minecraft mc = Minecraft.getInstance();
        ItemRenderer renderer = mc.getItemRenderer();

        BakedModel bodyModel = mc.getModelManager().getModel(ModelResourceLocation.standalone(BODY));
        BakedModel bodyGentleModel = mc.getModelManager().getModel(ModelResourceLocation.standalone(BODY_GENTLE));
        BakedModel cogModel = mc.getModelManager().getModel(ModelResourceLocation.standalone(COG));
        BakedModel magModel = mc.getModelManager().getModel(ModelResourceLocation.standalone(MAGAZINE));
        if (bodyModel == null || cogModel == null || magModel == null) return;

        VertexConsumer vc = buffer.getBuffer(RenderType.entityCutoutNoCull(InventoryMenu.BLOCK_ATLAS));

        // Body: texture swaps by fire mode (gentle / medium)
        FireMode fireMode = MobCannonItem.getMode(stack);
        BakedModel activeBody = (fireMode == FireMode.GENTLE && bodyGentleModel != null) ? bodyGentleModel : bodyModel;
        renderer.renderModelLists(activeBody, stack, light, overlay, poseStack, vc);

        // Spinning cog
        float partialTick = mc.getTimer().getGameTimeDeltaPartialTick(false);
        float time = (mc.level != null ? mc.level.getGameTime() + partialTick : partialTick) / 20.0f;
        float angle = (time * 90.0f) % 360.0f;

        poseStack.pushPose();
        poseStack.translate(0.5, 0.53125, 0.5);
        poseStack.mulPose(Axis.ZP.rotationDegrees(angle));
        poseStack.translate(-0.5, -0.53125, -0.5);
        renderer.renderModelLists(cogModel, stack, light, overlay, poseStack, vc);
        poseStack.popPose();

        // Magazine: standard size when empty, grows downward (anchored at the top attachment) with fill
        MobCannonMagazine mag = stack.getOrDefault(MobCannonMod.MAGAZINE, MobCannonMagazine.empty());
        double fill = mag.capacityMax() > 0 ? (double) mag.capacityUsed() / mag.capacityMax() : 0.0;
        double grow = MobCannonConfig.MAGAZINE_GROW_FACTOR.get();
        double s = 1.0 + fill * grow;

        double px = MobCannonConfig.MAGAZINE_PIVOT_X.get() / 16.0;
        double py = MobCannonConfig.MAGAZINE_PIVOT_Y.get() / 16.0;
        double pz = MobCannonConfig.MAGAZINE_PIVOT_Z.get() / 16.0;

        poseStack.pushPose();
        poseStack.translate(px, py, pz);
        poseStack.scale((float) s, (float) s, (float) s);
        poseStack.translate(-px, -py, -pz);
        renderer.renderModelLists(magModel, stack, light, overlay, poseStack, vc);
        poseStack.popPose();

        // Mini mob model in the inventory slot corner (GUI only).
        // Keep a fixed bottom-left anchor and normalize every entity to the same
        // maximum dimension, so large and small mobs use the same icon footprint.
        if (mode == ItemDisplayContext.GUI && mc.level != null) {
            MobCannonMagazine miniMag = stack.getOrDefault(MobCannonMod.MAGAZINE, MobCannonMagazine.empty());
            MobEntry peek = miniMag.peek();
            if (peek != null) {
                ResourceLocation entityId = ResourceLocation.tryParse(peek.entityType());
                EntityType<?> type = entityId != null
                    ? BuiltInRegistries.ENTITY_TYPE.get(entityId)
                    : null;

                if (type != null) {
                    net.minecraft.world.entity.Entity ent =
                        getCached(type, mc.level, peek.entityData());

                    if (ent != null) {
                        // Use the largest hitbox dimension for uniform scaling.
                        // A target of 0.30 keeps the mob compact, like Potato Cannon ammo.
                        double edge = Math.max(ent.getBbWidth(), ent.getBbHeight());
                        if (edge < 0.001) edge = 1.0;
                        float miniScale = (float) Mth.clamp(0.30 / edge, 0.001, 4.0);

                        float yaw = 180.0f;
                        ent.setPos(0, 0, 0);
                        ent.setDeltaMovement(net.minecraft.world.phys.Vec3.ZERO);
                        ent.setYRot(yaw);
                        ent.setXRot(0);
                        if (ent instanceof net.minecraft.world.entity.LivingEntity le) {
                            le.yBodyRot = yaw;
                            le.yHeadRot = yaw;
                            le.yRotO = yaw;
                            le.yHeadRotO = yaw;
                        }

                        poseStack.pushPose();

                        // Fixed bottom-left placement. The entity origin is at its
                        // feet, so do not vertically center it: that was causing
                        // different mobs to drift toward the middle of the icon.
                        poseStack.translate(0.22, 0.18, 0.5);
                        poseStack.scale(miniScale, miniScale, miniScale);

                        mc.getEntityRenderDispatcher().render(
                            ent, 0, 0, 0, yaw, 0.0f, poseStack, buffer, 0xF000F0
                        );

                        poseStack.popPose();
                    }
                }
            }
        }
    }

    // Cache by both entity type and serialized entity data. Caching by type alone
    // caused a newly captured mob of the same type to keep showing old data.
    private record EntityCacheKey(EntityType<?> type, net.minecraft.nbt.CompoundTag data) {}

    private static final java.util.LinkedHashMap<EntityCacheKey, net.minecraft.world.entity.Entity> CACHE =
        new java.util.LinkedHashMap<>(16, 0.75f, true) {
            @Override
            protected boolean removeEldestEntry(
                java.util.Map.Entry<EntityCacheKey, net.minecraft.world.entity.Entity> eldest
            ) {
                return size() > 64;
            }
        };

    private static net.minecraft.world.entity.Entity getCached(
        EntityType<?> type,
        net.minecraft.world.level.Level level,
        net.minecraft.nbt.CompoundTag data
    ) {
        net.minecraft.nbt.CompoundTag safeData =
            data == null ? new net.minecraft.nbt.CompoundTag() : data.copy();
        EntityCacheKey key = new EntityCacheKey(type, safeData);

        net.minecraft.world.entity.Entity entity = CACHE.get(key);
        if (entity != null) {
            return entity;
        }

        entity = type.create(level);
        if (entity == null) {
            return null;
        }

        entity.load(safeData);
        CACHE.put(key, entity);
        return entity;
    }
}
