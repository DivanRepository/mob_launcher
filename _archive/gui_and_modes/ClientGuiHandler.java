package com.kilo.mobcannon.client;

import com.kilo.mobcannon.MobCannonMod;
import com.kilo.mobcannon.common.menu.MobCannonMenu;

import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;

@EventBusSubscriber(modid = MobCannonMod.MOD_ID, value = Dist.CLIENT, bus = EventBusSubscriber.Bus.MOD)
public class ClientGuiHandler {

    @SubscribeEvent
    public static void registerScreens(RegisterMenuScreensEvent event) {
        event.register(MobCannonMod.MENU_TYPE_HOLDER.get(), MobCannonScreen::new);
    }
}