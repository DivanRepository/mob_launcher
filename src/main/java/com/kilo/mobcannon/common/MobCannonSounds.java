package com.kilo.mobcannon.common;

import com.kilo.mobcannon.MobCannonMod;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public class MobCannonSounds {

    public static final DeferredRegister<SoundEvent> SOUNDS =
        DeferredRegister.create(Registries.SOUND_EVENT, MobCannonMod.MOD_ID);

    public static final DeferredHolder<SoundEvent, SoundEvent> FIRE =
        SOUNDS.register("fire", () -> SoundEvent.createVariableRangeEvent(
            ResourceLocation.fromNamespaceAndPath(MobCannonMod.MOD_ID, "fire")));
    public static final DeferredHolder<SoundEvent, SoundEvent> CAPTURE =
        SOUNDS.register("capture", () -> SoundEvent.createVariableRangeEvent(
            ResourceLocation.fromNamespaceAndPath(MobCannonMod.MOD_ID, "capture")));
    public static final DeferredHolder<SoundEvent, SoundEvent> DRY_FIRE =
        SOUNDS.register("dry_fire", () -> SoundEvent.createVariableRangeEvent(
            ResourceLocation.fromNamespaceAndPath(MobCannonMod.MOD_ID, "dry_fire")));
    public static final DeferredHolder<SoundEvent, SoundEvent> FULL =
        SOUNDS.register("full", () -> SoundEvent.createVariableRangeEvent(
            ResourceLocation.fromNamespaceAndPath(MobCannonMod.MOD_ID, "full")));
    public static final DeferredHolder<SoundEvent, SoundEvent> MODE_SWITCH =
        SOUNDS.register("mode_switch", () -> SoundEvent.createVariableRangeEvent(
            ResourceLocation.fromNamespaceAndPath(MobCannonMod.MOD_ID, "mode_switch")));
    public static final DeferredHolder<SoundEvent, SoundEvent> SUCK_START =
        SOUNDS.register("suck_start", () -> SoundEvent.createVariableRangeEvent(
            ResourceLocation.fromNamespaceAndPath(MobCannonMod.MOD_ID, "suck_start")));
    public static final DeferredHolder<SoundEvent, SoundEvent> SUCK_LOOP =
        SOUNDS.register("suck_loop", () -> SoundEvent.createVariableRangeEvent(
            ResourceLocation.fromNamespaceAndPath(MobCannonMod.MOD_ID, "suck_loop")));
    public static final DeferredHolder<SoundEvent, SoundEvent> SUCK_END =
        SOUNDS.register("suck_end", () -> SoundEvent.createVariableRangeEvent(
            ResourceLocation.fromNamespaceAndPath(MobCannonMod.MOD_ID, "suck_end")));
}