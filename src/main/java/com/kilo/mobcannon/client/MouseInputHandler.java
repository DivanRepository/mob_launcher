package com.kilo.mobcannon.client;

import com.kilo.mobcannon.MobCannonMod;
import com.kilo.mobcannon.common.MobCannonItems;
import com.kilo.mobcannon.common.firemode.FireMode;
import com.kilo.mobcannon.common.item.MobCannonItem;
import com.kilo.mobcannon.network.ModeChangePacket;

import net.minecraft.client.Minecraft;
import net.minecraft.world.item.ItemStack;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.InputEvent.MouseScrollingEvent;
import net.neoforged.neoforge.network.PacketDistributor;

@EventBusSubscriber(modid = MobCannonMod.MOD_ID, value = Dist.CLIENT, bus = EventBusSubscriber.Bus.GAME)
@OnlyIn(Dist.CLIENT)
public class MouseInputHandler {

    @SubscribeEvent
    public static void onMouseScroll(final MouseScrollingEvent event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.screen != null) return;
        if (!mc.player.isShiftKeyDown()) return;

        ItemStack stack = mc.player.getMainHandItem();
        if (stack.isEmpty() || stack.getItem() != MobCannonItems.MOB_CANNON.get()) {
            return;
        }

        event.setCanceled(true);

        FireMode current = MobCannonItem.getMode(stack);
        FireMode next = switch (current) {
            case GENTLE -> FireMode.MEDIUM;
            case MEDIUM -> FireMode.GENTLE;
        };

        // Send to server
        PacketDistributor.sendToServer(new ModeChangePacket(next));

        // Update locally for immediate feedback
        MobCannonItem.setMode(stack, next);

        // Play switch sound
        mc.player.level().playLocalSound(
            mc.player.getX(), mc.player.getY(), mc.player.getZ(),
            com.kilo.mobcannon.common.MobCannonSounds.MODE_SWITCH.get(),
            net.minecraft.sounds.SoundSource.PLAYERS,
            0.6f, 1.0f, false
        );

        mc.player.displayClientMessage(
            net.minecraft.network.chat.Component.literal("Режим: " + next.ruName()),
            true
        );
    }
}
