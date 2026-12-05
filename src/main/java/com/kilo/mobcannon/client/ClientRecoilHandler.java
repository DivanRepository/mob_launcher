package com.kilo.mobcannon.client;

import com.kilo.mobcannon.MobCannonMod;
import com.kilo.mobcannon.common.MobCannonItems;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RenderHandEvent;

@EventBusSubscriber(modid = MobCannonMod.MOD_ID, value = Dist.CLIENT)
public class ClientRecoilHandler {

    private static float prevRecoil = 0.0f;
    private static float currentRecoil = 0.0f;

    public static void triggerRecoil() {
        currentRecoil = 1.0f;
    }

    @SubscribeEvent
    public static void onClientTick(ClientTickEvent.Post event) {
        prevRecoil = currentRecoil;
        currentRecoil = Math.max(0.0f, currentRecoil - 0.18f);
    }

    @SubscribeEvent
    public static void onRenderHand(RenderHandEvent event) {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        if (player == null) return;

        var stack = event.getHand() == InteractionHand.MAIN_HAND
            ? player.getMainHandItem()
            : player.getOffhandItem();
        if (!stack.is(MobCannonItems.MOB_CANNON.get())) return;

        if (currentRecoil > 0.0f || prevRecoil > 0.0f) {
            float smoothRecoil = Mth.lerp(event.getPartialTick(), prevRecoil, currentRecoil);
            float curve = smoothRecoil * smoothRecoil;
            PoseStack poseStack = event.getPoseStack();
            poseStack.translate(0.0f, 0.02f * curve, 0.18f * curve);
            poseStack.mulPose(Axis.XP.rotationDegrees(14.0f * curve));
        }
    }
}