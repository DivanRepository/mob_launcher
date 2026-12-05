package com.kilo.mobcannon.common;

import com.kilo.mobcannon.MobCannonMod;
import com.kilo.mobcannon.common.item.MobCannonItem;

import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public class MobCannonCreativeTabs {

    public static final DeferredRegister<CreativeModeTab> TABS =
        DeferredRegister.create(Registries.CREATIVE_MODE_TAB, MobCannonMod.MOD_ID);

    public static final DeferredHolder<CreativeModeTab, CreativeModeTab> MOB_CANNON_TAB =
        TABS.register("mob_cannon_tab", () -> CreativeModeTab.builder()
            .icon(() -> new ItemStack(MobCannonItems.MOB_CANNON.get()))
            .title(Component.literal("Mob Cannon"))
            .displayItems((parameters, output) -> {
                output.accept(MobCannonItems.MOB_CANNON.get());
            })
            .build());

    public static void init() {
    }
}
