package com.kilo.mobcannon.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.client.particle.TextureSheetParticle;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;

@OnlyIn(Dist.CLIENT)
public class SuckParticle extends TextureSheetParticle {

    public SuckParticle(ClientLevel level, double x, double y, double z, double vx, double vy, double vz, SpriteSet sprite) {
        super(level, x, y, z, vx, vy, vz);
        this.lifetime = 30;
        this.gravity = 0;
        this.friction = 1.0f;
        this.pickSprite(sprite);
    }

    @Override
    public ParticleRenderType getRenderType() {
        return ParticleRenderType.PARTICLE_SHEET_OPAQUE;
    }

    @Override
    public void tick() {
        LocalPlayer player = Minecraft.getInstance().player;
        if (player == null) {
            remove();
            return;
        }
        Vec3 target = com.kilo.mobcannon.common.item.MobCannonItem.getAttractPoint(player, 1.0f);
        Vec3 pos = new Vec3(x, y, z);
        Vec3 toTarget = target.subtract(pos);
        double dist = toTarget.length();
        if (dist < 0.3) {
            remove();
            return;
        }
        Vec3 vel = toTarget.normalize().scale(0.2);
        this.xd = vel.x;
        this.yd = vel.y;
        this.zd = vel.z;
        super.tick();
    }

    @OnlyIn(Dist.CLIENT)
    public static class Provider implements ParticleProvider<SimpleParticleType> {
        private final SpriteSet sprite;

        public Provider(SpriteSet sprite) {
            this.sprite = sprite;
        }

        @Override
        public net.minecraft.client.particle.Particle createParticle(SimpleParticleType type, ClientLevel level, double x, double y, double z, double vx, double vy, double vz) {
            return new SuckParticle(level, x, y, z, vx, vy, vz, sprite);
        }
    }
}