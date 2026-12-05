package com.kilo.mobcannon.common;

import com.kilo.mobcannon.MobCannonMod;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingChangeTargetEvent;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;

@EventBusSubscriber(modid = MobCannonMod.MOD_ID)
public class SelfTargetHandler {

    @SubscribeEvent
    public static void onChangeTarget(LivingChangeTargetEvent event) {
        LivingEntity newTarget = event.getNewAboutToBeSetTarget();
        if (newTarget != null && newTarget.getUUID().equals(event.getEntity().getUUID())) {
            event.setCanceled(true);
            if (event.getEntity() instanceof Mob mob) {
                mob.setTarget(null);
                mob.setLastHurtByMob(null);
            }
        }
    }

    @SubscribeEvent
    public static void onDamagePost(LivingDamageEvent.Post event) {
        LivingEntity entity = event.getEntity();
        if (entity.getLastHurtByMob() != null && entity.getLastHurtByMob().getUUID().equals(entity.getUUID())) {
            entity.setLastHurtByMob(null);
            if (entity instanceof Mob mob) {
                mob.setTarget(null);
            }
        }
    }
}