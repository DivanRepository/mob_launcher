package com.kilo.mobcannon.client;

import com.kilo.mobcannon.MobCannonMod;
import com.kilo.mobcannon.common.MobCannonItems;

import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;

@EventBusSubscriber(modid = MobCannonMod.MOD_ID, value = Dist.CLIENT)
public class ClientSuckParticles {

    @SubscribeEvent
    public static void onClientTick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        if (player == null || !player.isUsingItem()) return;

        var stack = player.getMainHandItem();
        if (!stack.is(MobCannonItems.MOB_CANNON.get())) return;
        if (!player.isShiftKeyDown()) return;

        var level = player.level();
        RandomSource random = level.random;

        Vec3 eyePos = player.getEyePosition(1.0f);
        Vec3 look = player.getLookAngle();
        Vec3 attractPoint = com.kilo.mobcannon.common.item.MobCannonItem.getAttractPoint(player, 1.0f);

        // Spawn 1 white particle per tick, spread out, moving to the muzzle
        for (int i = 0; i < 1; i++) {
            double spread = 0.5;
            Vec3 randomDir = new Vec3(
                look.x + (random.nextDouble() - 0.5) * spread,
                look.y + (random.nextDouble() - 0.5) * spread,
                look.z + (random.nextDouble() - 0.5) * spread
            ).normalize();
            double dist = 3.0 + random.nextDouble() * 3.0;
            Vec3 spawnPos = eyePos.add(randomDir.scale(dist));

            Vec3 toAttract = attractPoint.subtract(spawnPos).normalize().scale(0.35);

            level.addParticle(MobCannonMod.SUCK_PARTICLE.get(),
                spawnPos.x, spawnPos.y, spawnPos.z,
                toAttract.x, toAttract.y, toAttract.z);
        }
    }
}