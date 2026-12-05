package com.kilo.mobcannon.client;

import com.kilo.mobcannon.MobCannonMod;
import com.kilo.mobcannon.common.component.MobCannonMagazine;
import com.kilo.mobcannon.common.component.MobEntry;
import com.kilo.mobcannon.common.firemode.FireMode;
import com.kilo.mobcannon.common.menu.MobCannonMenu;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;

public class MobCannonScreen extends AbstractContainerScreen<MobCannonMenu> {

    private static final ResourceLocation TEXTURE =
        ResourceLocation.fromNamespaceAndPath(MobCannonMod.MOD_ID, "textures/gui/mob_cannon.png");

    public MobCannonScreen(MobCannonMenu menu, Inventory inv, Component title) {
        super(menu, inv, title);
    }

    @Override
    protected void init() {
        super.init();
        this.titleLabelX = 8;
        this.titleLabelY = 6;
        this.inventoryLabelX = 8;
        this.inventoryLabelY = 72;
    }

    @Override
    public void render(GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTick) {
        super.render(guiGraphics, mouseX, mouseY, partialTick);
        this.renderTooltip(guiGraphics, mouseX, mouseY);
        renderMobList(guiGraphics);
    }

    @Override
    protected void renderBg(GuiGraphics guiGraphics, float partialTick, int mouseX, int mouseY) {
        guiGraphics.blit(TEXTURE, this.leftPos, this.topPos, 0, 0, this.imageWidth, this.imageHeight, this.imageWidth, this.imageHeight);
    }

    @Override
    protected void renderLabels(GuiGraphics guiGraphics, int mouseX, int mouseY) {
        guiGraphics.drawString(this.font, this.title, this.titleLabelX, this.titleLabelY, 0x3F3F3F, false);
        guiGraphics.drawString(this.font, this.playerInventoryTitle, this.inventoryLabelX, this.inventoryLabelY, 0x3F3F3F, false);
    }

    private void renderMobList(GuiGraphics guiGraphics) {
        int x = this.leftPos + 8;
        int y = this.topPos + 48;

        var player = net.minecraft.client.Minecraft.getInstance().player;
        if (player == null) return;
        ItemStack stack = player.getMainHandItem();
        if (stack.isEmpty()) return;

        MobCannonMagazine magazine = stack.getOrDefault(MobCannonMod.MAGAZINE, MobCannonMagazine.empty());
        FireMode mode = stack.getOrDefault(MobCannonMod.MODE_COMPONENT, FireMode.GENTLE);

        guiGraphics.drawString(this.font, "Режим: " + mode.ruName(), x, y, 0x3F3F3F, false);
        y += 14;

        if (magazine.isEmpty()) {
            guiGraphics.drawString(this.font, "Магазин пуст", x, y, 0x808080, false);
        } else {
            for (MobEntry entry : magazine.entries()) {
                guiGraphics.drawString(this.font,
                    entry.count() + "x " + entry.entityType(),
                    x, y, 0x3F3F3F, false);
                y += 12;
            }
        }
    }
}