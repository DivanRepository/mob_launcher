package com.kilo.mobcannon.network;

import com.kilo.mobcannon.MobCannonMod;
import com.kilo.mobcannon.common.MobCannonItems;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public record AmmoSyncPacket(int gunpowder, int dynamite) implements CustomPacketPayload {

    public static final CustomPacketPayload.Type<AmmoSyncPacket> TYPE =
        new CustomPacketPayload.Type<>(ResourceLocation.fromNamespaceAndPath(MobCannonMod.MOD_ID, "ammo_sync"));

    public static final StreamCodec<RegistryFriendlyByteBuf, AmmoSyncPacket> CODEC = StreamCodec.of(
        (buf, pkt) -> {
            buf.writeInt(pkt.gunpowder());
            buf.writeInt(pkt.dynamite());
        },
        buf -> new AmmoSyncPacket(buf.readInt(), buf.readInt())
    );

    @Override
    public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(AmmoSyncPacket pkt, IPayloadContext ctx) {
        ctx.enqueueWork(() -> {
            if (ctx.player() instanceof ServerPlayer sp) {
                ItemStack stack = sp.getMainHandItem();
                if (stack.is(MobCannonItems.MOB_CANNON.get())) {
                    stack.set(MobCannonMod.GUNPOWDER_COUNT, pkt.gunpowder());
                    stack.set(MobCannonMod.DYNAMITE_COUNT, pkt.dynamite());
                }
            }
        });
    }
}