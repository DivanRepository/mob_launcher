package com.kilo.mobcannon.client;

import com.kilo.mobcannon.MobCannonMod;

import net.minecraft.resources.ResourceLocation;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ModelEvent;

@EventBusSubscriber(modid = MobCannonMod.MOD_ID, value = Dist.CLIENT, bus = EventBusSubscriber.Bus.MOD)
public class ClientModelHandler {

    @SubscribeEvent
    public static void onRegisterAdditional(ModelEvent.RegisterAdditional event) {
        event.register(net.minecraft.client.resources.model.ModelResourceLocation.standalone(
            ResourceLocation.fromNamespaceAndPath(MobCannonMod.MOD_ID, "item/mob_cannon_body")));
        event.register(net.minecraft.client.resources.model.ModelResourceLocation.standalone(
            ResourceLocation.fromNamespaceAndPath(MobCannonMod.MOD_ID, "item/mob_cannon_body_gentle")));
        event.register(net.minecraft.client.resources.model.ModelResourceLocation.standalone(
            ResourceLocation.fromNamespaceAndPath(MobCannonMod.MOD_ID, "item/mob_cannon_cog")));
        event.register(net.minecraft.client.resources.model.ModelResourceLocation.standalone(
            ResourceLocation.fromNamespaceAndPath(MobCannonMod.MOD_ID, "item/mob_cannon_magazine")));
    }
}