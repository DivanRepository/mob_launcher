package com.kilo.mobcannon.client;

import net.minecraft.client.resources.sounds.AbstractSoundInstance;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;

/**
 * Зацикленный звук (isLooping = true) для непрерывного всасывания.
 * Проигрывается на клиенте, пока игрок держит ПКМ с Shift.
 */
public class LoopingSoundInstance extends AbstractSoundInstance {

    public LoopingSoundInstance(SoundEvent sound, SoundSource source, float volume, float pitch) {
        super(sound, source, RandomSource.create());
        this.volume = volume;
        this.pitch = pitch;
        this.looping = true;
        // Звук проигрывается «от слушателя» (без позиции/затухания) — чтобы не отставал от игрока.
        this.relative = true;
    }
}