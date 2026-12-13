package com.catseed.heartfruit;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.BookViewScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.ShapedRecipe;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;

@EventBusSubscriber(modid = HeartFruit.ID, value = Dist.CLIENT)
final class HeartFruitClient {
    @SubscribeEvent
    public static void register(RegisterMenuScreensEvent event) {
        event.register(HeartFruit.MENU.get(), UpgradeScreen::new);
    }

    static void openGuide() {
        List<Component> pages = List.of("heart", "fade", "upgrade", "reset").stream()
                .map(page -> HeartFruit.text("guide." + page)).toList();
        Minecraft.getInstance().setScreen(new Guide(new BookViewScreen.BookAccess(pages)));
    }

    private static final class Guide extends BookViewScreen {
        private final int pageCount;
        private int page;
        private final List<List<ItemStack>> recipes;

        Guide(BookAccess access) {
            super(access);
            pageCount = access.getPageCount();
            recipes = List.of(recipe(HeartFruit.HEART.getId()), recipe(HeartFruit.FADE.getId()));
        }

        // Use the connected world's recipes, including data pack replacements.
        private static List<ItemStack> recipe(ResourceLocation id) {
            var world = Minecraft.getInstance().level;
            var holder = world.getRecipeManager().byKey(id);
            if (holder.isEmpty() || !(holder.get().value() instanceof ShapedRecipe recipe)
                    || recipe.getWidth() != 3 || recipe.getHeight() != 3) {
                return List.of();
            }
            var icons = new ArrayList<ItemStack>();
            for (var ingredient : recipe.getIngredients()) {
                var choices = ingredient.getItems();
                icons.add(choices.length == 0 ? ItemStack.EMPTY : choices[0]);
            }
            icons.add(recipe.getResultItem(world.registryAccess()));
            return icons;
        }

        @Override
        public boolean setPage(int index) {
            if (!super.setPage(index)) return false;
            page = Math.clamp(index, 0, pageCount - 1);
            return true;
        }

        @Override
        protected void pageForward() {
            setPage(page + 1);
        }

        @Override
        protected void pageBack() {
            setPage(page - 1);
        }

        @Override
        public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
            super.render(g, mouseX, mouseY, partialTick);
            if (page >= recipes.size() || recipes.get(page).isEmpty()) return;
            int start = (width - IMAGE_WIDTH) / 2 + PAGE_TEXT_X_OFFSET + 6;
            ItemStack hovered = ItemStack.EMPTY;
            for (int i = 0; i < 10; i++) {
                int x = start + (i == 9 ? 82 : i % 3 * 18);
                int y = 102 + (i == 9 ? 18 : i / 3 * 18);
                ItemStack stack = recipes.get(page).get(i);
                g.fill(x - 1, y - 1, x + 17, y + 17, 0xFF9A8062);
                g.fill(x, y, x + 16, y + 16, 0xFFF1DEBE);
                g.renderItem(stack, x, y);
                if (mouseX >= x && mouseX < x + 16 && mouseY >= y && mouseY < y + 16) {
                    hovered = stack;
                }
            }
            g.drawString(font, "→", start + 63, 124, 0x55341D, false);
            if (!hovered.isEmpty()) g.renderTooltip(font, hovered, mouseX, mouseY);
        }
    }
}
