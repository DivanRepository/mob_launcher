package com.kilo.mobcannon.mixin;

import com.kilo.mobcannon.MobCannonMod;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Entity.class)
public class EntityPushMixin {

    @Inject(method = "push(Lnet/minecraft/world/entity/Entity;)V", at = @At("HEAD"), cancellable = true)
    private void mobcannon$cancelSuckPush(Entity other, CallbackInfo ci) {
        Entity self = (Entity) (Object) this;
        if (isBeingSucked(self) || isBeingSucked(other)) {
            ci.cancel();
        }
    }

    private static boolean isBeingSucked(Entity e) {
        if (!(e instanceof LivingEntity living)) return false;
        return living.getData(MobCannonMod.SUCK_ATTACHMENT.get()).isBeingSucked();
    }
}