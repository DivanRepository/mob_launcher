package com.kilo.mobcannon.common.component;

import com.kilo.mobcannon.MobCannonMod;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EntityType;

public record MobCannonMagazine(
    java.util.List<MobEntry> entries,
    int capacityUsed,
    int capacityMax
) {

    public static final Codec<MobCannonMagazine> CODEC = RecordCodecBuilder.create(instance -> instance.group(
        MobEntry.CODEC.listOf().fieldOf("entries").forGetter(MobCannonMagazine::entries),
        Codec.INT.fieldOf("capacity_used").forGetter(MobCannonMagazine::capacityUsed),
        Codec.INT.fieldOf("capacity_max").forGetter(MobCannonMagazine::capacityMax)
    ).apply(instance, MobCannonMagazine::new));

    public static MobCannonMagazine empty() {
        return new MobCannonMagazine(java.util.List.of(), 0, 20);
    }

    public MobCannonMagazine withEntry(MobEntry entry) {
        if (capacityUsed + entry.cost() > capacityMax) {
            return this;
        }
        java.util.List<MobEntry> newEntries = java.util.stream.Stream.concat(entries.stream(),
            java.util.stream.Stream.of(entry)).toList();
        return new MobCannonMagazine(newEntries, capacityUsed + entry.cost(), capacityMax);
    }

    public MobCannonMagazine consumeOne(String typeName) {
        for (int i = 0; i < entries.size(); i++) {
            MobEntry entry = entries.get(i);
            if (entry.entityType().equals(typeName)) {
                int newCount = entry.count() - 1;
                java.util.List<MobEntry> newEntries;
                if (newCount <= 0) {
                    newEntries = java.util.stream.Stream.concat(
                        entries.subList(0, i).stream(),
                        entries.subList(i + 1, entries.size()).stream()
                    ).toList();
                } else {
                    newEntries = entries.stream()
                        .map(e -> e.equals(entry) ? new MobEntry(e.entityType(), e.entityData(), newCount, e.cost()) : e)
                        .toList();
                }
                return new MobCannonMagazine(newEntries, capacityUsed - entry.cost(), capacityMax);
            }
        }
        return this;
    }

    public MobEntry peek() {
        if (entries.isEmpty()) return null;
        return entries.get(0);
    }

    public boolean isEmpty() {
        return entries.isEmpty();
    }
}
