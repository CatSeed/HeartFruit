package com.catseed.heartfruit;

import static com.catseed.heartfruit.HeartFruit.text;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

final class UpgradeScreen extends AbstractContainerScreen<UpgradeMenu> {
    private static final ResourceLocation BACKGROUND = ResourceLocation.withDefaultNamespace("popup/background");
    private static final ItemStack POWDER = new ItemStack(Items.BLAZE_POWDER);
    private final ItemStack heart = HeartFruit.HEART.toStack();
    private final ItemStack fade = HeartFruit.FADE.toStack();
    private Button upgrade;
    private int submitted;
    private int ticks;
    private int feedbackTicks;

    UpgradeScreen(UpgradeMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        imageWidth = 236;
        imageHeight = 146;
    }

    @Override
    protected void init() {
        super.init();
        upgrade = addRenderableWidget(Button.builder(text("upgrade.action"), button -> {
            if (!canSubmit()) return;
            submitted = menu.request.get();
            ticks = 0;
            feedbackTicks = 0;
            button.active = false;
            minecraft.gameMode.handleInventoryButtonClick(menu.containerId, submitted);
        }).bounds(leftPos + 13, topPos + 112, 102, 20).build());
        addRenderableWidget(Button.builder(CommonComponents.GUI_DONE, button -> onClose())
                .bounds(leftPos + 121, topPos + 112, 102, 20).build());
        upgrade.active = canSubmit();
    }

    private boolean canSubmit() {
        return menu.request.get() != 0 && submitted != menu.request.get()
                && menu.level.get() < Integer.MAX_VALUE && menu.powder.get() >= menu.count.get();
    }

    @Override
    protected void containerTick() {
        if (submitted != 0 && submitted == menu.request.get()) {
            ticks++;
        } else if (submitted != 0) {
            submitted = 0;
            ticks = 0;
            feedbackTicks = 40;
        } else if (feedbackTicks > 0) {
            feedbackTicks--;
        }
        upgrade.active = canSubmit();
    }

    @Override
    protected void renderBg(GuiGraphics g, float partialTick, int mouseX, int mouseY) {
        g.blitSprite(BACKGROUND, leftPos, topPos, imageWidth, imageHeight);
    }

    @Override
    protected void renderLabels(GuiGraphics g, int mouseX, int mouseY) {
        int center = imageWidth / 2;
        g.drawCenteredString(font, title, center, 12, 0xFFFFFF);
        if (menu.request.get() == 0) return;
        int amount = menu.count.get();
        int stock = menu.powder.get();
        int chance = menu.chance.get();
        int level = menu.level.get();
        boolean max = level == Integer.MAX_VALUE;
        g.renderItem(menu.fading.get() == 1 ? fade : heart, 14, 27);
        g.renderItem(POWDER, 14, 48);
        g.drawString(font, text("upgrade.stack", amount), 36, 31, 0xFFFFFF);
        right(g, max ? text("level", level) : text("upgrade.level", level, level + 1), 31, 0xFFDC86);
        g.drawString(font, text("upgrade.cost", amount), 36, 52, 0xFFFFFF);
        right(g, text("upgrade.owned", stock), 52, stock < amount ? 0xFF8888 : 0xA4ED8B);
        g.drawString(font, text(menu.result.get() == UpgradeMenu.SUCCESS ? "upgrade.next" : "upgrade.chance"), 14, 70, 0xFFFFFF);
        right(g, Component.literal(chance + "%"), 70, 0xFFFFFF);
        g.fill(14, 82, 222, 89, 0xFF101010);
        int end = 15 + 206 * chance / 100;
        if (end > 15) {
            g.fill(15, 83, end, 88, 0xFF619E28);
            g.fill(15, 83, end, 85, 0xFFABF268);
        }
        Component hint;
        int color = 0xDDDDDD;
        if (ticks > 2) {
            hint = text(ticks >= 160 ? "upgrade.timeout" : "upgrade.wait");
        } else if (feedbackTicks > 0 && menu.result.get() == UpgradeMenu.SUCCESS) {
            color = 0xA4ED8B;
            hint = text("upgrade.success", amount);
        } else if (feedbackTicks > 0 && menu.result.get() == UpgradeMenu.FAILURE) {
            color = 0xFF9999;
            hint = text("upgrade.fail", amount);
        } else if (max) {
            hint = text("upgrade.max");
        } else if (stock < amount) {
            color = 0xFF9999;
            hint = text("upgrade.short", amount - stock);
        } else {
            hint = text(chance == 100 ? "upgrade.hint" : "upgrade.risk");
        }
        g.drawCenteredString(font, hint, center, 96, color);
    }

    private void right(GuiGraphics g, Component label, int y, int color) {
        int width = font.width(label);
        if (width > 106) {
            g.pose().pushPose();
            g.pose().translate(imageWidth - 14, y, 0);
            g.pose().scale(106F / width, 1, 1);
            g.drawString(font, label, -width, 0, color);
            g.pose().popPose();
        } else {
            g.drawString(font, label, imageWidth - 14 - width, y, color);
        }
    }
}
