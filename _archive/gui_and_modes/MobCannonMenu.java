package com.kilo.mobcannon.common.menu;

import com.kilo.mobcannon.MobCannonMod;
import com.kilo.mobcannon.network.AmmoSyncPacket;

import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.network.PacketDistributor;

public class MobCannonMenu extends AbstractContainerMenu {

    public static final int GUNPOWDER_SLOT = 0;
    public static final int DYNAMITE_SLOT = 1;
    public static final int MENU_SLOT_COUNT = 2;
    public static final int VANILLA_SLOT_COUNT = 36;

    private final SimpleContainer ammo = new SimpleContainer(MENU_SLOT_COUNT);
    private final int initialGunpowder;
    private final int initialDynamite;
    private boolean dirty = false;

    public MobCannonMenu(int containerId, Inventory playerInventory) {
        this(containerId, playerInventory, 0, 0);
    }

    public MobCannonMenu(int containerId, Inventory playerInventory, int gunpowder, int dynamite) {
        super(MobCannonMod.MENU_TYPE_HOLDER.get(), containerId);
        this.initialGunpowder = gunpowder;
        this.initialDynamite = dynamite;
        ammo.setItem(GUNPOWDER_SLOT, gunpowder > 0 ? new ItemStack(Items.GUNPOWDER, gunpowder) : ItemStack.EMPTY);
        ammo.setItem(DYNAMITE_SLOT, dynamite > 0 ? new ItemStack(Items.TNT, dynamite) : ItemStack.EMPTY);

        addSlot(new Slot(ammo, GUNPOWDER_SLOT, 62, 26) {
            @Override
            public boolean mayPlace(ItemStack stack) {
                return stack.is(Items.GUNPOWDER);
            }

            @Override
            public void setChanged() {
                super.setChanged();
                MobCannonMenu.this.dirty = true;
            }
        });

        addSlot(new Slot(ammo, DYNAMITE_SLOT, 98, 26) {
            @Override
            public boolean mayPlace(ItemStack stack) {
                return stack.is(Items.TNT);
            }

            @Override
            public void setChanged() {
                super.setChanged();
                MobCannonMenu.this.dirty = true;
            }
        });

        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                addSlot(new Slot(playerInventory, col + row * 9 + 9, 8 + col * 18, 84 + row * 18));
            }
        }

        for (int col = 0; col < 9; col++) {
            addSlot(new Slot(playerInventory, col, 8 + col * 18, 142));
        }
    }

    public int getGunpowderCount() {
        return ammo.getItem(GUNPOWDER_SLOT).getCount();
    }

    public int getDynamiteCount() {
        return ammo.getItem(DYNAMITE_SLOT).getCount();
    }

    @Override
    public void removed(Player player) {
        if (dirty && player instanceof net.minecraft.server.level.ServerPlayer sp) {
            int gunpowder = getGunpowderCount();
            int dynamite = getDynamiteCount();
            PacketDistributor.sendToPlayer(sp, new AmmoSyncPacket(gunpowder, dynamite));
        }
        super.removed(player);
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = slots.get(index);
        if (!slot.hasItem()) return ItemStack.EMPTY;
        ItemStack stack = slot.getItem();
        ItemStack copy = stack.copy();

        if (index < VANILLA_SLOT_COUNT) {
            if (!moveItemStackTo(stack, VANILLA_SLOT_COUNT, slots.size(), true)) {
                return ItemStack.EMPTY;
            }
        } else {
            if (stack.is(Items.GUNPOWDER)) {
                if (!moveItemStackTo(stack, GUNPOWDER_SLOT, GUNPOWDER_SLOT + 1, false)) {
                    return ItemStack.EMPTY;
                }
            } else if (stack.is(Items.TNT)) {
                if (!moveItemStackTo(stack, DYNAMITE_SLOT, DYNAMITE_SLOT + 1, false)) {
                    return ItemStack.EMPTY;
                }
            }
        }

        if (stack.isEmpty()) {
            slot.set(ItemStack.EMPTY);
        } else {
            slot.setChanged();
        }

        if (stack.getCount() == copy.getCount()) {
            return ItemStack.EMPTY;
        }

        slot.onTake(player, stack);
        return copy;
    }

    @Override
    public boolean stillValid(Player player) {
        return true;
    }
}