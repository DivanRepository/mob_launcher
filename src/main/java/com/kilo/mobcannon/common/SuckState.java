package com.kilo.mobcannon.common;

import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.RegistryFriendlyByteBuf;

public record SuckState(boolean isBeingSucked) {

    public static final SuckState IDLE = new SuckState(false);

    public static final StreamCodec<RegistryFriendlyByteBuf, SuckState> CODEC = StreamCodec.composite(
        ByteBufCodecs.BOOL,
        SuckState::isBeingSucked,
        SuckState::new
    );
}