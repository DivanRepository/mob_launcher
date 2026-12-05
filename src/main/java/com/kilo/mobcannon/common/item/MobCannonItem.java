package com.kilo.mobcannon.common.item;

import com.kilo.mobcannon.MobCannonMod;
import com.kilo.mobcannon.common.SuckState;
import com.kilo.mobcannon.common.component.MobCannonMagazine;
import com.kilo.mobcannon.common.component.MobEntry;
import com.kilo.mobcannon.common.firemode.FireMode;
import com.simibubi.create.content.equipment.armor.BacktankUtil;
import com.simibubi.create.foundation.item.CustomArmPoseItem;

import java.util.List;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.HitResult;

import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;
import net.neoforged.neoforge.common.util.FakePlayer;

public class MobCannonItem extends Item implements CustomArmPoseItem {

    public static final int MAX_CAPACITY = 20;

    public static Vec3 getAttractPoint(Player player, float partialTick) {
        Vec3 look = player.getViewVector(partialTick);
        Vec3 up = player.getUpVector(partialTick);
        Vec3 right = look.cross(up).normalize();

        // Hand sign: 1 for right, -1 for left (accounting for main arm setting)
        boolean leftHand = player.getOffhandItem().is(com.kilo.mobcannon.common.MobCannonItems.MOB_CANNON.get())
            && !player.getMainHandItem().is(com.kilo.mobcannon.common.MobCannonItems.MOB_CANNON.get());
        int handSign = leftHand ? -1 : 1;
        if (player.getMainArm() == net.minecraft.world.entity.HumanoidArm.LEFT) {
            handSign = -handSign;
        }

        // First-person check (client only); server always uses first-person offsets
        boolean isFirstPerson = !player.level().isClientSide()
            || (player == net.minecraft.client.Minecraft.getInstance().player
                && net.minecraft.client.Minecraft.getInstance().options.getCameraType().isFirstPerson());

        if (isFirstPerson) {
            Vec3 base = player.getEyePosition(partialTick);
            double fwd = com.kilo.mobcannon.common.config.MobCannonConfig.FP_FORWARD.get();
            double rgt = com.kilo.mobcannon.common.config.MobCannonConfig.FP_RIGHT.get() * handSign;
            double dn = com.kilo.mobcannon.common.config.MobCannonConfig.FP_DOWN.get();
            return base
                .add(look.x * fwd, look.y * fwd, look.z * fwd)
                .add(right.x * rgt, right.y * rgt, right.z * rgt)
                .add(up.x * -dn, up.y * -dn, up.z * -dn);
        } else {
            Vec3 base = player.getPosition(partialTick).add(0, player.getEyeHeight() - 0.18, 0);
            double fwd = com.kilo.mobcannon.common.config.MobCannonConfig.TP_FORWARD.get();
            double rgt = com.kilo.mobcannon.common.config.MobCannonConfig.TP_RIGHT.get() * handSign;
            double dn = com.kilo.mobcannon.common.config.MobCannonConfig.TP_DOWN.get();
            return base
                .add(look.x * fwd, look.y * fwd, look.z * fwd)
                .add(right.x * rgt, right.y * rgt, right.z * rgt)
                .add(up.x * -dn, up.y * -dn, up.z * -dn);
        }
    }

    public MobCannonItem(Properties properties) {
        super(properties);
    }
    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        
        // Shift+RightClick = vacuum mode (start using item)
        if (player.isShiftKeyDown()) {
            if (level.isClientSide()) {
                return InteractionResultHolder.consume(stack);
            }
            // Hard block when the magazine is full: only the misfire sound, no animation/particles/loop
            MobCannonMagazine mag = stack.getOrDefault(MobCannonMod.MAGAZINE, MobCannonMagazine.empty());
            if (mag.capacityUsed() >= MAX_CAPACITY) {
                fullNotified.add(player.getUUID());
                level.playSound(null, player.getX(), player.getY(), player.getZ(),
                    com.kilo.mobcannon.common.MobCannonSounds.DRY_FIRE.get(),
                    net.minecraft.sounds.SoundSource.PLAYERS, 0.7f, 1.0f);
                player.displayClientMessage(Component.literal("Магазин полон!"), true);
                return InteractionResultHolder.consume(stack);
            }
            if (!player.isUsingItem()) {
                fullNotified.remove(player.getUUID());
                player.startUsingItem(hand);
                level.playSound(null, player.getX(), player.getY(), player.getZ(),
                    com.kilo.mobcannon.common.MobCannonSounds.SUCK_START.get(),
                    net.minecraft.sounds.SoundSource.PLAYERS, 0.7f, 1.0f);
            }
            return InteractionResultHolder.sidedSuccess(stack, false);
        }

        if (level.isClientSide()) {
            if (!player.isShiftKeyDown()) {
                com.kilo.mobcannon.client.ClientRecoilHandler.triggerRecoil();
            }
            return InteractionResultHolder.consume(stack);
        }

        MobCannonMagazine magazine = stack.getOrDefault(MobCannonMod.MAGAZINE, MobCannonMagazine.empty());
        if (magazine.isEmpty()) {
            level.playSound(null, player.getX(), player.getY(), player.getZ(),
                com.kilo.mobcannon.common.MobCannonSounds.DRY_FIRE.get(),
                net.minecraft.sounds.SoundSource.PLAYERS, 0.7f, 1.0f);
            return InteractionResultHolder.fail(stack);
        }

        FireMode mode = stack.getOrDefault(MobCannonMod.MODE_COMPONENT, FireMode.GENTLE);
        MobEntry peek = magazine.peek();
        if (peek == null) {
            return InteractionResultHolder.fail(stack);
        }

        java.util.Optional<EntityType<?>> entityTypeOpt = EntityType.byString(peek.entityType());
        if (entityTypeOpt.isEmpty()) {
            return InteractionResultHolder.fail(stack);
        }
        EntityType<?> entityType = entityTypeOpt.get();

        Entity entity = entityType.create((ServerLevel) level);
        if (!(entity instanceof Mob mob)) {
            return InteractionResultHolder.fail(stack);
        }

        mob.load(peek.entityData());

        // Raycast to find spawn point at crosshair
        Vec3 look = player.getLookAngle();
        Vec3 eyePos = player.getEyePosition();
        double reach = 20.0;
        Vec3 endPos = eyePos.add(look.x * reach, look.y * reach, look.z * reach);

        var clip = level.clip(new ClipContext(
            eyePos, endPos,
            ClipContext.Block.OUTLINE,
            ClipContext.Fluid.NONE,
            player
        ));

        // Spawn close to player, distance scales with mob hitbox width
        double spawnDist = 0.5 + mob.getBbWidth() / 2.0;

        // Don't spawn through walls - cap by raycast distance
        if (clip.getType() != HitResult.Type.MISS) {
            spawnDist = Math.min(spawnDist, eyePos.distanceTo(clip.getLocation()) - 0.5);
        }
        spawnDist = Math.max(spawnDist, 0.4);

        double spawnX = eyePos.x + look.x * spawnDist;
        double spawnY = eyePos.y + look.y * spawnDist;
        double spawnZ = eyePos.z + look.z * spawnDist;

        mob.moveTo(spawnX, spawnY, spawnZ, player.getYHeadRot(), 0);

        // Set velocity based on mode
        double speed = mode == FireMode.MEDIUM ? 2.2 : 1.5;

        // Tag mob for tracking
        CompoundTag tag = mob.getPersistentData();
        tag.putBoolean("mobcannon_fired", true);
        tag.putString("mobcannon_mode", mode.key());
        tag.putInt("mobcannon_ticks", 0);
        tag.putString("mobcannon_owner", player.getStringUUID());
        
        level.addFreshEntity(mob);
        MobCannonMod.trackFiredMob(mob);

        // Play fire sound (random pitch)
        float firePitch = 0.8f + level.random.nextFloat() * 0.4f;
        level.playSound(null, mob.getX(), mob.getY(), mob.getZ(),
            com.kilo.mobcannon.common.MobCannonSounds.FIRE.get(), SoundSource.PLAYERS, 1.0f, firePitch);

        // Store velocity for manual travel
        double vx = look.x * speed;
        double vy = look.y * speed + 0.3;
        double vz = look.z * speed;
        tag.putDouble("mobcannon_vel_x", vx);
        tag.putDouble("mobcannon_vel_y", vy);
        tag.putDouble("mobcannon_vel_z", vz);
        mob.setDeltaMovement(vx, vy, vz);
        mob.setNoAi(true);

        // Apply cooldown based on mob size (round(edge * 10) ticks)
        int cooldownTicks = getMobCooldownTicks(mob);
        player.getCooldowns().addCooldown(stack.getItem(), cooldownTicks);

        stack.set(MobCannonMod.MAGAZINE, magazine.consumeOne(peek.entityType()));

        // Consume air from Backtank or damage durability
        if (!player.getAbilities().instabuild) {
            var backtanks = BacktankUtil.getAllWithAir(player);
            if (!backtanks.isEmpty()) {
                // Has Backtank with air — consume fixed amount per shot
                BacktankUtil.consumeAir(player, backtanks.get(0), 5);
            } else {
                // No Backtank or empty — damage the cannon
                stack.hurtAndBreak(1, player, hand == InteractionHand.MAIN_HAND
                    ? net.minecraft.world.entity.EquipmentSlot.MAINHAND
                    : net.minecraft.world.entity.EquipmentSlot.OFFHAND);
            }
        }

        return InteractionResultHolder.sidedSuccess(stack, false);
    }

    private static double distanceToLine(Vec3 point, Vec3 lineStart, Vec3 lineDir) {
        // Perpendicular distance from point to line
        Vec3 toPoint = point.subtract(lineStart);
        double proj = toPoint.dot(lineDir.normalize());
        Vec3 closest = lineStart.add(lineDir.normalize().scale(proj));
        return point.distanceTo(closest);
    }

    // Largest hitbox edge (width == depth in Minecraft, so max(width, height))
    public static double getMobMaxEdge(Mob mob) {
        return Math.max(mob.getBbWidth(), mob.getBbHeight());
    }

    // Magazine slots: ceil(edge), minimum 1. 1.1 -> 2
    public static int getMobCapacityCost(Mob mob) {
        return Math.max(1, (int) Math.ceil(getMobMaxEdge(mob) - 1e-4));
    }

    // Cooldown ticks: round(edge * 10)
    public static int getMobCooldownTicks(Mob mob) {
        return (int) Math.round(getMobMaxEdge(mob) * 10.0);
    }

    // Damage: ceil(edge) * multiplier
    public static float getMobDamage(Mob mob) {
        return (float) (getMobCapacityCost(mob) * com.kilo.mobcannon.common.config.MobCannonConfig.DAMAGE_MULTIPLIER.get());
    }

    // Backward-compatible alias (capacity cost)
    public static int getMobCost(Mob mob) {
        return getMobCapacityCost(mob);
    }

    // Blacklist: entity types that cannot be caught
    public static boolean isBlacklisted(Mob mob) {
        var id = net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE.getKey(mob.getType());
        return com.kilo.mobcannon.common.config.MobCannonConfig.BLACKLIST.get().contains(id.toString());
    }

    public static FireMode getMode(ItemStack stack) {
        return stack.getOrDefault(MobCannonMod.MODE_COMPONENT, FireMode.GENTLE);
    }

    public static void setMode(ItemStack stack, FireMode mode) {
        stack.set(MobCannonMod.MODE_COMPONENT, mode);
    }

    @Override
    public boolean canAttackBlock(BlockState state, Level world, BlockPos pos, Player player) {
        return false;
    }

    @Override
    public UseAnim getUseAnimation(ItemStack stack) {
        return UseAnim.BOW;
    }

    @Override
    public boolean shouldCauseReequipAnimation(ItemStack oldStack, ItemStack newStack, boolean slotChanged) {
        return slotChanged || !ItemStack.isSameItem(oldStack, newStack);
    }

    @Override
    public boolean isBarVisible(ItemStack stack) {
        return BacktankUtil.isBarVisible(stack, 200);
    }

    @Override
    public int getBarWidth(ItemStack stack) {
        return BacktankUtil.getBarWidth(stack, 200);
    }

    @Override
    public int getBarColor(ItemStack stack) {
        return BacktankUtil.getBarColor(stack, 200);
    }

    @Override
    @OnlyIn(Dist.CLIENT)
    public net.minecraft.client.model.HumanoidModel.ArmPose getArmPose(ItemStack stack, net.minecraft.client.player.AbstractClientPlayer player, InteractionHand hand) {
        if (!player.swinging) {
            return net.minecraft.client.model.HumanoidModel.ArmPose.CROSSBOW_HOLD;
        }
        return null;
    }

    @Override
    public boolean onEntitySwing(ItemStack stack, LivingEntity entity, InteractionHand hand) {
        return true;
    }

    @Override
    public int getUseDuration(ItemStack stack, LivingEntity entity) {
        return 72000;
    }

    @Override
    public void onUseTick(Level level, LivingEntity entity, ItemStack stack, int remainingTicks) {
        if (level.isClientSide()) return;
        if (!(entity instanceof Player player)) return;
        if (!player.isShiftKeyDown()) {
            player.stopUsingItem();   // stop animation + play end sound + reset sucked mobs
            return;
        }

        int tick = player.tickCount;

        // Loop sound is handled client-side (ClientSuckHandler) as a true looping instance.

        // Consume air/durability every 10 ticks (2 per second)
        if (tick % 10 == 0 && !player.getAbilities().instabuild) {
            var backtanks = BacktankUtil.getAllWithAir(player);
            if (!backtanks.isEmpty()) {
                BacktankUtil.consumeAir(player, backtanks.get(0), 1);
            } else {
                stack.hurtAndBreak(1, player, player.getUsedItemHand() == InteractionHand.MAIN_HAND
                    ? net.minecraft.world.entity.EquipmentSlot.MAINHAND
                    : net.minecraft.world.entity.EquipmentSlot.OFFHAND);
                if (stack.isEmpty()) {
                    player.displayClientMessage(Component.literal("Пушка сломалась!"), true);
                    resetSuckedMobs(player, level);
                    player.stopUsingItem();
                    return;
                }
            }
        }

        MobCannonMagazine magazine = stack.getOrDefault(MobCannonMod.MAGAZINE, MobCannonMagazine.empty());
        int capacityUsed = magazine.capacityUsed();

        // Don't suck if magazine is full - reset any mobs being sucked
        if (capacityUsed >= MAX_CAPACITY) {
            resetSuckedMobs(player, level);
            if (tick % 20 == 0) {
                player.displayClientMessage(Component.literal("Магазин полон!"), true);
            }
            if (fullNotified.add(player.getUUID())) {
                level.playSound(null, player.getX(), player.getY(), player.getZ(),
                    com.kilo.mobcannon.common.MobCannonSounds.FULL.get(),
                    net.minecraft.sounds.SoundSource.PLAYERS, 1.0f, 1.0f);
            }
            // Block the suck animation while the magazine is full
            player.stopUsingItem();
            return;
        }
        fullNotified.remove(player.getUUID());
        int runningUsed = capacityUsed;

        Vec3 look = player.getLookAngle();
        Vec3 eyePos = player.getEyePosition(1.0f);
        // Attraction point: at the cannon muzzle (0.4 right, 0.1 down)
        Vec3 attractPoint = getAttractPoint(player, 1.0f);
        double range = 6.0;
        double cosCone = Math.cos(Math.toRadians(30));

        AABB box = player.getBoundingBox().expandTowards(look.x * range, look.y * range, look.z * range).inflate(1.5);
        List<Mob> mobs = level.getEntitiesOfClass(Mob.class, box,
            e -> e != (LivingEntity) player && e.isAlive());

        for (Mob mob : mobs) {
            if (isBlacklisted(mob)) continue;
            Vec3 toMob = mob.position().subtract(attractPoint);
            double dist = toMob.length();
            if (dist > range || dist < 0.1) continue;

            // Check 30-degree cone (skip when close to avoid distortion)
            Vec3 toMobFromEye = mob.position().subtract(eyePos);
            double angle = look.dot(toMobFromEye.normalize());
            if (dist > 2.5 && angle < cosCone) continue;

            // Skip mobs that don't fit in the magazine
            int cost = getMobCost(mob);
            if (runningUsed + cost > MAX_CAPACITY) continue;

            // Server-side suck ticks (not synced)
            int suckTicks = serverSuckTicks.getOrDefault(mob.getUUID(), 0) + 1;
            serverSuckTicks.put(mob.getUUID(), suckTicks);
            serverLastSuckedTick.put(mob.getUUID(), level.getGameTime());

            double suckMult = com.kilo.mobcannon.common.config.MobCannonConfig.SUCK_SPEED_MULTIPLIER.get();
            int effectiveTicks = (int) (suckTicks * suckMult);

            // Capture after effective 15 ticks, within 3.0 blocks of muzzle (center-based)
            Vec3 center = mob.getBoundingBox().getCenter();
            double centerDist = center.distanceTo(attractPoint);
            if (effectiveTicks >= MAX_SUCK_TICKS && centerDist <= 0.5) {
                if (captureMob(player, stack, mob, level, magazine, capacityUsed)) {
                    runningUsed += cost;
                }
                serverSuckTicks.remove(mob.getUUID());
                serverLastSuckedTick.remove(mob.getUUID());
                continue;
            }

            // Spring/damping: set velocity toward target (not add)
            Vec3 toTarget = attractPoint.subtract(center);
            double distance = toTarget.length();
            double speed = Math.min(distance * 0.45, 0.85) * suckMult;
            Vec3 vel = toTarget.normalize().scale(speed);
            mob.setDeltaMovement(vel);
            
            // Disable AI if configured (and move manually since travel is skipped)
            if (com.kilo.mobcannon.common.config.MobCannonConfig.DISABLE_AI_WHILE_SUCKING.get()) {
                mob.setNoAi(true);
                mob.move(net.minecraft.world.entity.MoverType.SELF, vel);
            }
            mob.hurtMarked = true;

            // Disable gravity so mob flies to the muzzle
            mob.setOnGround(false);
            mob.setNoGravity(true);
            mob.fallDistance = 0;

            // Set suck state (only boolean synced)
            mob.setData(MobCannonMod.SUCK_ATTACHMENT.get(), new SuckState(true));
        }
    }

    private static final java.util.Map<java.util.UUID, Integer> serverSuckTicks = new java.util.HashMap<>();
    private static final java.util.Map<java.util.UUID, Long> serverLastSuckedTick = new java.util.HashMap<>();
    private static final java.util.Set<java.util.UUID> fullNotified = new java.util.HashSet<>();

    public static final int MAX_SUCK_TICKS = 15;

    public static int getLastSuckedTick(java.util.UUID uuid) {
        return serverLastSuckedTick.getOrDefault(uuid, 0L).intValue();
    }

    private static void resetSuckedMobs(LivingEntity player, Level level) {
        for (var mob : level.getEntitiesOfClass(Mob.class, player.getBoundingBox().inflate(8.0),
                m -> m.getData(MobCannonMod.SUCK_ATTACHMENT.get()).isBeingSucked())) {
            mob.setData(MobCannonMod.SUCK_ATTACHMENT.get(), SuckState.IDLE);
            mob.noPhysics = false;
            mob.setNoGravity(false);
            mob.setNoAi(false);
            mob.setDeltaMovement(mob.getDeltaMovement().scale(0.1));
            serverSuckTicks.remove(mob.getUUID());
            serverLastSuckedTick.remove(mob.getUUID());
        }
    }

    @Override
    public void releaseUsing(ItemStack stack, Level level, LivingEntity entity, int remainingTicks) {
        // Play end sound
        if (!level.isClientSide()) {
            level.playSound(null, entity.getX(), entity.getY(), entity.getZ(),
                com.kilo.mobcannon.common.MobCannonSounds.SUCK_END.get(),
                net.minecraft.sounds.SoundSource.PLAYERS, 0.6f, 1.0f);
        }
        // Stop sucking - set isBeingSucked = false and restore physics
        if (level.isClientSide()) return;
        fullNotified.remove(entity.getUUID());
        resetSuckedMobs(entity, level);
    }

    private boolean captureMob(Player player, ItemStack stack, Mob mob, Level level, MobCannonMagazine magazine, int capacityUsed) {
        // Re-read the current magazine from the stack (may have changed this tick)
        MobCannonMagazine currentMagazine = stack.getOrDefault(MobCannonMod.MAGAZINE, MobCannonMagazine.empty());
        int currentUsed = currentMagazine.capacityUsed();

        int cost = getMobCost(mob);
        if (currentUsed + cost > MAX_CAPACITY) return false;

        // Reset gravity/AI before saving (so fired mob behaves normally)
        mob.setNoGravity(false);
        mob.setNoAi(false);
        mob.fallDistance = 0;

        CompoundTag mobData = mob.saveWithoutId(new CompoundTag());
        String typeName = BuiltInRegistries.ENTITY_TYPE.getKey(mob.getType()).toString();
        MobEntry entry = new MobEntry(typeName, mobData, 1, cost);

        MobCannonMagazine newMagazine = currentMagazine.withEntry(entry);
        if (newMagazine.capacityUsed() <= currentUsed) return false;

        stack.set(MobCannonMod.MAGAZINE, newMagazine);
        mob.remove(Entity.RemovalReason.KILLED);
        
        // Consume air/durability on capture (once)
        if (!player.getAbilities().instabuild) {
            var backtanks = BacktankUtil.getAllWithAir(player);
            if (!backtanks.isEmpty()) {
                BacktankUtil.consumeAir(player, backtanks.get(0), 5);
            } else {
                stack.hurtAndBreak(1, player, player.getUsedItemHand() == InteractionHand.MAIN_HAND
                    ? net.minecraft.world.entity.EquipmentSlot.MAINHAND
                    : net.minecraft.world.entity.EquipmentSlot.OFFHAND);
            }
        }
        
        float capPitch = 0.8f + level.random.nextFloat() * 0.4f;
        level.playSound(null, mob.getX(), mob.getY(), mob.getZ(),
            com.kilo.mobcannon.common.MobCannonSounds.CAPTURE.get(), net.minecraft.sounds.SoundSource.PLAYERS, 0.8f, capPitch);
        return true;
    }

    @OnlyIn(Dist.CLIENT)
    public void appendHoverText(ItemStack stack, TooltipContext context, java.util.List<Component> tooltip, TooltipFlag flag) {
        MobCannonMagazine magazine = stack.getOrDefault(MobCannonMod.MAGAZINE, MobCannonMagazine.empty());
        FireMode mode = stack.getOrDefault(MobCannonMod.MODE_COMPONENT, FireMode.GENTLE);
        boolean shift = net.minecraft.client.gui.screens.Screen.hasShiftDown();

        // Description block (inserted right after the item name), like Create's ItemDescription:
        // banner always; summary + condition/behaviour pairs (separate lines) only on Shift.
        java.util.List<Component> desc = new java.util.ArrayList<>();
        desc.add(Component.translatable("mobcannon.tooltip.hold").withStyle(ChatFormatting.DARK_GRAY));
        if (shift) {
            desc.add(Component.empty());
            desc.add(hl(Component.translatable("mobcannon.tooltip.summary").getString(), ChatFormatting.GOLD));
            for (int i = 1; i <= 4; i++) {
                String cond = Component.translatable("mobcannon.tooltip.condition" + i).getString();
                String beh = Component.translatable("mobcannon.tooltip.behaviour" + i).getString();
                desc.add(Component.literal(cond).withStyle(ChatFormatting.GRAY));
                desc.add(hl(beh, ChatFormatting.GOLD));
            }
        }
        tooltip.addAll(1, desc);

        // Characteristics (always when loaded, no Shift needed)
        MobEntry peek = magazine.peek();
        if (peek != null) {
            String name = peek.entityType();
            int cost = 1, dmg = 0, cd = 0;
            var type = net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE.get(
                net.minecraft.resources.ResourceLocation.tryParse(peek.entityType()));
            if (type != null) {
                name = type.getDescription().getString();
                double edge = Math.max(type.getWidth(), type.getHeight());
                cost = Math.max(1, (int) Math.ceil(edge - 1e-4));
                dmg = (int) (cost * com.kilo.mobcannon.common.config.MobCannonConfig.DAMAGE_MULTIPLIER.get());
                cd = (int) Math.round(edge * 10.0);
            }
            String modeName = Component.translatable(mode == FireMode.GENTLE ? "gui.mobcannon.gentle" : "gui.mobcannon.medium").getString();
            tooltip.add(Component.literal(name).withStyle(ChatFormatting.GRAY));
            tooltip.add(Component.literal("  " + Component.translatable("mobcannon.tooltip.attack_damage", dmg).getString()).withStyle(ChatFormatting.DARK_GREEN));
            tooltip.add(Component.literal("  " + Component.translatable("mobcannon.tooltip.reload_ticks", cd).getString()).withStyle(ChatFormatting.DARK_GREEN));
            tooltip.add(Component.literal("  " + Component.translatable("mobcannon.tooltip.mode", modeName).getString()).withStyle(ChatFormatting.DARK_GREEN));
        }
    }

    private static Component hl(String text, ChatFormatting base) {
        net.minecraft.network.chat.MutableComponent out = Component.empty();
        String[] parts = text.split("_", -1);
        for (int i = 0; i < parts.length; i++) {
            if (parts[i].isEmpty()) continue;
            out.append(Component.literal(parts[i]).withStyle(i % 2 == 1 ? ChatFormatting.YELLOW : base));
        }
        return out;
    }

    @OnlyIn(Dist.CLIENT)
    public void initializeClient(java.util.function.Consumer<net.neoforged.neoforge.client.extensions.common.IClientItemExtensions> consumer) {
        consumer.accept(new net.neoforged.neoforge.client.extensions.common.IClientItemExtensions() {
            @Override
            public net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer getCustomRenderer() {
                net.minecraft.client.Minecraft mc = net.minecraft.client.Minecraft.getInstance();
                return new com.kilo.mobcannon.client.MobCannonItemRenderer(
                    mc.getBlockEntityRenderDispatcher(), mc.getEntityModels());
            }
        });
    }
}
