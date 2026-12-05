package com.kilo.mobcannon.network;

import com.kilo.mobcannon.MobCannonMod;
import com.kilo.mobcannon.common.firemode.FireMode;
import com.kilo.mobcannon.common.item.MobCannonItem;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public record ModeChangePacket(FireMode mode) implements CustomPacketPayload {

    public static final CustomPacketPayload.Type<ModeChangePacket> TYPE =
        new CustomPacketPayload.Type<>(ResourceLocation.fromNamespaceAndPath(MobCannonMod.MOD_ID, "mode_change"));

    public static final StreamCodec<RegistryFriendlyByteBuf, ModeChangePacket> CODEC = StreamCodec.of(
        (buf, pkt) -> buf.writeUtf(pkt.mode().key()),
        buf -> new ModeChangePacket(FireMode.byKey(buf.readUtf()))
    );

    @Override
    public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(ModeChangePacket pkt, IPayloadContext ctx) {
        ctx.enqueueWork(() -> {
            if (ctx.player() instanceof ServerPlayer sp) {
                ItemStack stack = sp.getMainHandItem();
                if (stack.getItem() instanceof MobCannonItem) {
                    MobCannonItem.setMode(stack, pkt.mode());
                }
            }
        });
    }
}