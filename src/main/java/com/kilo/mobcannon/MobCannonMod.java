package com.kilo.mobcannon;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.kilo.mobcannon.common.MobCannonCreativeTabs;
import com.kilo.mobcannon.common.MobCannonItems;
import com.kilo.mobcannon.common.MobCannonSounds;
import com.kilo.mobcannon.common.SuckState;
import com.kilo.mobcannon.common.component.MobCannonMagazine;
import com.kilo.mobcannon.common.firemode.FireMode;
import com.kilo.mobcannon.network.ModeChangePacket;

import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.bus.api.SubscribeEvent;
    import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.attachment.AttachmentType;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

@Mod(MobCannonMod.MOD_ID)
public class MobCannonMod {

    public static final String MOD_ID = "mobcannon";
    public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

    public static final DeferredRegister<DataComponentType<?>> DATA_COMPONENTS =
        DeferredRegister.createDataComponents(Registries.DATA_COMPONENT_TYPE, MOD_ID);

    public static final DataComponentType<MobCannonMagazine> MAGAZINE;
    public static final DataComponentType<FireMode> MODE_COMPONENT;

    public static final DeferredRegister<AttachmentType<?>> ATTACHMENT_TYPES =
        DeferredRegister.create(net.neoforged.neoforge.registries.NeoForgeRegistries.Keys.ATTACHMENT_TYPES, MOD_ID);

    public static final net.neoforged.neoforge.registries.DeferredHolder<AttachmentType<?>, AttachmentType<SuckState>> SUCK_ATTACHMENT =
        ATTACHMENT_TYPES.register("suck_state", () ->
            AttachmentType.builder(() -> new SuckState(false))
                .sync(SuckState.CODEC)
                .build()
        );

    public static final DeferredRegister<ParticleType<?>> PARTICLE_TYPES =
        DeferredRegister.create(Registries.PARTICLE_TYPE, MOD_ID);

    public static final net.neoforged.neoforge.registries.DeferredHolder<ParticleType<?>, net.minecraft.core.particles.SimpleParticleType> SUCK_PARTICLE =
        PARTICLE_TYPES.register("suck", () -> new net.minecraft.core.particles.SimpleParticleType(false));

    static {
        MAGAZINE = DataComponentType.<MobCannonMagazine>builder()
            .persistent(MobCannonMagazine.CODEC)
            .build();
        DATA_COMPONENTS.register("magazine", () -> MAGAZINE);

        MODE_COMPONENT = DataComponentType.<FireMode>builder()
            .persistent(FireMode.CODEC)
            .build();
        DATA_COMPONENTS.register("mode", () -> MODE_COMPONENT);
    }

    private static final Set<UUID> firedMobs = new HashSet<>();

    public MobCannonMod(IEventBus modEventBus, ModContainer modContainer) {
        NeoForge.EVENT_BUS.register(this);

        MobCannonItems.init();
        MobCannonCreativeTabs.init();

        MobCannonItems.ITEMS.register(modEventBus);
        MobCannonCreativeTabs.TABS.register(modEventBus);

        DATA_COMPONENTS.register(modEventBus);
        ATTACHMENT_TYPES.register(modEventBus);
        PARTICLE_TYPES.register(modEventBus);
        MobCannonSounds.SOUNDS.register(modEventBus);

        modEventBus.addListener(this::registerPackets);

        modContainer.registerConfig(net.neoforged.fml.config.ModConfig.Type.COMMON,
            com.kilo.mobcannon.common.config.MobCannonConfig.SPEC);
    }

    private void registerPackets(RegisterPayloadHandlersEvent event) {
        event.registrar("1")
            .playToServer(ModeChangePacket.TYPE, ModeChangePacket.CODEC, ModeChangePacket::handle);
    }

    @SubscribeEvent
    public void onServerTick(ServerTickEvent.Post event) {
        for (ServerLevel level : event.getServer().getAllLevels()) {
            for (net.minecraft.world.entity.Entity entity : level.getAllEntities()) {
                if (entity instanceof Mob mob && firedMobs.contains(entity.getUUID())) {
                    tickFiredMob(mob, level);
                }
                // Reset stale suck states (noGravity leak) - runs ALWAYS
                if (entity instanceof Mob mob) {
                    var state = mob.getData(SUCK_ATTACHMENT.get());
                    if (state.isBeingSucked()) {
                        int last = com.kilo.mobcannon.common.item.MobCannonItem.getLastSuckedTick(mob.getUUID());
                        if (level.getGameTime() - last > 2) {
                            mob.setData(SUCK_ATTACHMENT.get(), SuckState.IDLE);
                            mob.setNoGravity(false);
                            mob.setNoAi(false);
                            mob.setDeltaMovement(mob.getDeltaMovement().scale(0.1));
                        }
                    }
                }
            }
        }
    }

    private void tickFiredMob(Mob mob, ServerLevel level) {
        CompoundTag tag = mob.getPersistentData();
        if (!tag.getBoolean("mobcannon_fired")) {
            firedMobs.remove(mob.getUUID());
            return;
        }

        int ticks = tag.getInt("mobcannon_ticks") + 1;
        tag.putInt("mobcannon_ticks", ticks);

        FireMode mode = FireMode.byKey(tag.getString("mobcannon_mode"));
        Vec3 velocity = new Vec3(
            tag.getDouble("mobcannon_vel_x"),
            tag.getDouble("mobcannon_vel_y"),
            tag.getDouble("mobcannon_vel_z")
        );
        double speed = velocity.length();
        String ownerId = tag.getString("mobcannon_owner");
        float sizeDamage = com.kilo.mobcannon.common.item.MobCannonItem.getMobDamage(mob);

        // === MID-FLIGHT ENTITY COLLISION (MEDIUM mode) ===
        if (mode == FireMode.MEDIUM && speed > 0.5) {
            AABB hitbox = mob.getBoundingBox().inflate(0.3);
            net.minecraft.nbt.ListTag hitList = tag.getList("mobcannon_hit", net.minecraft.nbt.Tag.TAG_STRING);
            for (LivingEntity target : level.getEntitiesOfClass(LivingEntity.class, hitbox,
                    e -> !e.getUUID().equals(mob.getUUID()) && e.isAlive())) {
                if (target.getStringUUID().equals(ownerId) && ticks <= 10) {
                    continue;
                }
                String targetId = target.getStringUUID();
                boolean alreadyHit = false;
                for (int i = 0; i < hitList.size(); i++) {
                    if (hitList.getString(i).equals(targetId)) {
                        alreadyHit = true;
                        break;
                    }
                }
                if (!alreadyHit) {
                    var aggro = com.kilo.mobcannon.common.config.MobCannonConfig.AGGRO_MODE.get();
                    if (aggro == com.kilo.mobcannon.common.firemode.AggroMode.MOB) {
                        target.hurt(level.damageSources().mobAttack(mob), sizeDamage);
                        // Prevent the fired mob from aggroing on itself
                        mob.setTarget(null);
                        mob.setLastHurtByMob(null);
                    } else if (aggro == com.kilo.mobcannon.common.firemode.AggroMode.PLAYER) {
                        var owner = level.getPlayerByUUID(ownerId != null ? java.util.UUID.fromString(ownerId) : null);
                        target.hurt(level.damageSources().playerAttack(owner != null ? owner : null), sizeDamage);
                    } else {
                        target.hurt(level.damageSources().mobAttack(null), sizeDamage);
                    }
                    target.push(velocity.x * 0.3, 0.2, velocity.z * 0.3);
                    hitList.add(net.minecraft.nbt.StringTag.valueOf(targetId));
                }
            }
            tag.put("mobcannon_hit", hitList);
        }

        if (!mob.isAlive()) {
            tag.putBoolean("mobcannon_fired", false);
            firedMobs.remove(mob.getUUID());
            return;
        }

        // === MANUAL MOVEMENT (bypass AI, vanilla swept collision) ===
        Vec3 movement = new Vec3(velocity.x * 0.98, (velocity.y - 0.08) * 0.98, velocity.z * 0.98);
        tag.putDouble("mobcannon_vel_x", movement.x);
        tag.putDouble("mobcannon_vel_y", movement.y);
        tag.putDouble("mobcannon_vel_z", movement.z);
        mob.setDeltaMovement(Vec3.ZERO);
        mob.move(net.minecraft.world.entity.MoverType.SELF, movement);

        // === LANDING DETECTION ===
        boolean landed = ticks > 5 && (mob.onGround() || mob.horizontalCollision || mob.verticalCollision);

        if (landed) {
            mob.setNoAi(false);
            mob.setNoGravity(false);
            mob.setDeltaMovement(Vec3.ZERO);

            switch (mode) {
                case MEDIUM -> mob.hurt(level.damageSources().fall(), sizeDamage);
                case GENTLE -> { }
            }

            tag.putBoolean("mobcannon_fired", false);
            firedMobs.remove(mob.getUUID());
            return;
        }

        if (ticks > 200) {
            mob.setNoAi(false);
            tag.putBoolean("mobcannon_fired", false);
            firedMobs.remove(mob.getUUID());
        }
    }

    public static void trackFiredMob(Mob mob) {
        firedMobs.add(mob.getUUID());
    }
}