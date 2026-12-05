package com.kilo.mobcannon.client;

import com.kilo.mobcannon.MobCannonMod;
import com.kilo.mobcannon.common.MobCannonSounds;
import com.kilo.mobcannon.common.SuckState;
import com.kilo.mobcannon.common.item.MobCannonItem;

import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RenderLivingEvent;
import net.neoforged.neoforge.event.tick.EntityTickEvent;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

@EventBusSubscriber(modid = MobCannonMod.MOD_ID, value = Dist.CLIENT)
public class ClientSuckHandler {

    private static final Map<UUID, int[]> suckTicks = new HashMap<>();

    // Активный зацикленный звук всасывания (клиент).
    private static LoopingSoundInstance activeLoop;

    @SubscribeEvent
    public static void onClientTick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        if (player == null) {
            stopLoop(mc);
            return;
        }

        // Don't play the loop while the magazine is full
        var mag = player.getUseItem().getOrDefault(MobCannonMod.MAGAZINE,
            com.kilo.mobcannon.common.component.MobCannonMagazine.empty());
        boolean full = mag.capacityUsed() >= MobCannonItem.MAX_CAPACITY;

        boolean sucking = player.isUsingItem()
            && player.getUseItem().getItem() instanceof MobCannonItem
            && player.isShiftKeyDown()
            && !full;

        if (sucking) {
            if (activeLoop == null) {
                activeLoop = new LoopingSoundInstance(
                    MobCannonSounds.SUCK_LOOP.get(), SoundSource.PLAYERS, 0.5f, 1.0f);
                mc.getSoundManager().play(activeLoop);
            }
        } else {
            stopLoop(mc);
        }
    }

    private static void stopLoop(Minecraft mc) {
        if (activeLoop != null) {
            mc.getSoundManager().stop(activeLoop);
            activeLoop = null;
        }
    }

    @SubscribeEvent
    public static void onEntityTick(EntityTickEvent.Post event) {
        if (!event.getEntity().level().isClientSide()) return;
        if (!(event.getEntity() instanceof LivingEntity entity)) return;

        SuckState state = entity.getData(MobCannonMod.SUCK_ATTACHMENT.get());
        if (state.isBeingSucked()) {
            int[] ticks = suckTicks.computeIfAbsent(entity.getUUID(), k -> new int[]{0, 0});
            ticks[0] = ticks[1];
            ticks[1]++;
        } else {
            suckTicks.remove(entity.getUUID());
        }
    }

    @SubscribeEvent
    public static void onRenderLiving(RenderLivingEvent.Pre event) {
        LivingEntity entity = event.getEntity();
        int[] ticks = suckTicks.get(entity.getUUID());
        if (ticks == null) return;

        float partialTick = event.getPartialTick();
        float smoothTicks = Mth.lerp(partialTick, ticks[0], ticks[1]);

        double mult = com.kilo.mobcannon.common.config.MobCannonConfig.SUCK_SPEED_MULTIPLIER.get();
        float suckMult = (float) mult;
        float progress = Math.min(1.0f, smoothTicks * suckMult / com.kilo.mobcannon.common.item.MobCannonItem.MAX_SUCK_TICKS);
        float scale = Mth.lerp(progress, 1.0f, 0.05f);

        float halfHeight = entity.getBbHeight() * 0.5f;
        event.getPoseStack().translate(0.0, halfHeight, 0.0);
        event.getPoseStack().scale(scale, scale, scale);
        event.getPoseStack().translate(0.0, -halfHeight, 0.0);
    }
}