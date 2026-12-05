package com.kilo.mobcannon.common.config;

import net.neoforged.neoforge.common.ModConfigSpec;

public class MobCannonConfig {

    public static final ModConfigSpec SPEC;

    public static final ModConfigSpec.DoubleValue SUCK_SPEED_MULTIPLIER;
    public static final ModConfigSpec.BooleanValue DISABLE_AI_WHILE_SUCKING;
    public static final ModConfigSpec.EnumValue<com.kilo.mobcannon.common.firemode.AggroMode> AGGRO_MODE;

    public static final ModConfigSpec.DoubleValue DAMAGE_MULTIPLIER;
    public static final ModConfigSpec.ConfigValue<java.util.List<String>> BLACKLIST;

    public static final ModConfigSpec.DoubleValue MAGAZINE_GROW_FACTOR;
    public static final ModConfigSpec.DoubleValue MAGAZINE_PIVOT_X;
    public static final ModConfigSpec.DoubleValue MAGAZINE_PIVOT_Y;
    public static final ModConfigSpec.DoubleValue MAGAZINE_PIVOT_Z;

    public static final ModConfigSpec.DoubleValue FP_FORWARD;
    public static final ModConfigSpec.DoubleValue FP_RIGHT;
    public static final ModConfigSpec.DoubleValue FP_DOWN;

    public static final ModConfigSpec.DoubleValue TP_FORWARD;
    public static final ModConfigSpec.DoubleValue TP_RIGHT;
    public static final ModConfigSpec.DoubleValue TP_DOWN;

    static {
        ModConfigSpec.Builder builder = new ModConfigSpec.Builder();

        SUCK_SPEED_MULTIPLIER = builder
            .comment("Multiplier for suck/shrink speed. <1 = slower, >1 = faster")
            .defineInRange("suckSpeedMultiplier", 1.0, 0.1, 2.0);

        DISABLE_AI_WHILE_SUCKING = builder
            .comment("Disable mob AI while being sucked (restored when suck stops)")
            .define("disableAiWhileSucking", false);

        AGGRO_MODE = builder
            .comment("Aggro mode: none = no aggro, mob = aggro on mob projectile, player = aggro on shooter")
            .defineEnum("aggroMode", com.kilo.mobcannon.common.firemode.AggroMode.MOB);

        DAMAGE_MULTIPLIER = builder
            .comment("Damage = ceil(maxEdge) * this multiplier")
            .defineInRange("damageMultiplier", 5.0, 0.0, 1000.0);

        BLACKLIST = builder
            .comment("Entity type IDs that cannot be caught by the cannon (bosses, warden)")
            .define("blacklist", java.util.List.of(
                "minecraft:warden",
                "minecraft:ender_dragon",
                "minecraft:wither",
                "minecraft:elder_guardian"));

        MAGAZINE_GROW_FACTOR = builder
            .comment("Extra magazine scale added at full load: scale = 1 + fill * this")
            .defineInRange("magazineGrowFactor", 0.5, 0.0, 3.0);

        MAGAZINE_PIVOT_X = builder
            .comment("Magazine attachment pivot X (model units 0..16)")
            .defineInRange("magazinePivotX", 7.95711, -16.0, 16.0);
        MAGAZINE_PIVOT_Y = builder
            .comment("Magazine attachment pivot Y (model units 0..16)")
            .defineInRange("magazinePivotY", 7.8, -16.0, 16.0);
        MAGAZINE_PIVOT_Z = builder
            .comment("Magazine attachment pivot Z (model units 0..16)")
            .defineInRange("magazinePivotZ", 3.0, -16.0, 16.0);

        FP_FORWARD = builder.comment("First-person: forward offset").defineInRange("fpForward", 0.85, 0.0, 5.0);
        FP_RIGHT = builder.comment("First-person: right offset").defineInRange("fpRight", 0.32, -2.0, 2.0);
        FP_DOWN = builder.comment("First-person: down offset").defineInRange("fpDown", 0.25, 0.0, 2.0);

        TP_FORWARD = builder.comment("Third-person: forward offset").defineInRange("tpForward", 1.5, 0.0, 5.0);
        TP_RIGHT = builder.comment("Third-person: right offset").defineInRange("tpRight", -0.1, -2.0, 2.0);
        TP_DOWN = builder.comment("Third-person: down offset").defineInRange("tpDown", 0.55, 0.0, 2.0);

        SPEC = builder.build();
    }
}