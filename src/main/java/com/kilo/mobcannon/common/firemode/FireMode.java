package com.kilo.mobcannon.common.firemode;

import com.mojang.serialization.Codec;
import net.minecraft.util.StringRepresentable;

public enum FireMode implements StringRepresentable {
    MEDIUM("medium", "Обычный", 2),
    GENTLE("gentle", "Деликатный", 1);

    public static final Codec<FireMode> CODEC = StringRepresentable.fromEnum(FireMode::values);

    private final String key;
    private final String ruName;
    private final int id;

    FireMode(String key, String ruName, int id) {
        this.key = key;
        this.ruName = ruName;
        this.id = id;
    }

    public String key() {
        return this.key;
    }

    public String ruName() {
        return this.ruName;
    }

    public int id() {
        return this.id;
    }

    @Override
    public String getSerializedName() {
        return this.key;
    }

    public static FireMode byKey(String key) {
        for (FireMode mode : values()) {
            if (mode.key.equals(key)) {
                return mode;
            }
        }
        return GENTLE;
    }
}