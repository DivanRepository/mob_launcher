package com.kilo.mobcannon.common;

import com.kilo.mobcannon.MobCannonMod;
import com.kilo.mobcannon.common.item.MobCannonItem;

import net.minecraft.core.registries.Registries;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public class MobCannonItems {

    public static final DeferredRegister<Item> ITEMS =
        DeferredRegister.create(Registries.ITEM, MobCannonMod.MOD_ID);

    public static final DeferredHolder<Item, MobCannonItem> MOB_CANNON =
        ITEMS.register("mob_cannon", () -> new MobCannonItem(new Item.Properties().stacksTo(1).durability(200).rarity(Rarity.RARE)));

    public static void init() {
    }
}
