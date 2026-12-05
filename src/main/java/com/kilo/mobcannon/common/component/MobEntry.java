package com.kilo.mobcannon.common.component;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.minecraft.nbt.CompoundTag;

public record MobEntry(
    String entityType,
    CompoundTag entityData,
    int count,
    int cost
) {

    public static final Codec<MobEntry> CODEC = RecordCodecBuilder.create(instance -> instance.group(
        Codec.STRING.fieldOf("entity_type").forGetter(MobEntry::entityType),
        CompoundTag.CODEC.fieldOf("entity_data").forGetter(MobEntry::entityData),
        Codec.INT.fieldOf("count").forGetter(MobEntry::count),
        Codec.INT.fieldOf("cost").forGetter(MobEntry::cost)
    ).apply(instance, MobEntry::new));
}
