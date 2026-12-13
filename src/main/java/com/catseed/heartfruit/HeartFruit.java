package com.catseed.heartfruit;

import java.util.List;
import java.util.function.Supplier;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

@Mod(HeartFruit.ID)
public final class HeartFruit {
    public static final String ID = "heartfruit";
    private static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(ID);
    private static final DeferredRegister.DataComponents COMPONENTS =
            DeferredRegister.createDataComponents(Registries.DATA_COMPONENT_TYPE, ID);
    private static final DeferredRegister<MenuType<?>> MENUS = DeferredRegister.create(Registries.MENU, ID);

    static final Supplier<DataComponentType<Upgrade>> UPGRADE = COMPONENTS.registerComponentType("upgrade",
            builder -> builder.persistent(Upgrade.CODEC).networkSynchronized(Upgrade.STREAM_CODEC));
    static final DeferredItem<FruitItem> HEART = ITEMS.register("fruit", () -> new FruitItem(false));
    static final DeferredItem<FruitItem> FADE = ITEMS.register("fade_fruit", () -> new FruitItem(true));
    static final DeferredItem<Item> GUIDE = ITEMS.register("helpbook", () -> new Item(new Item.Properties().stacksTo(1)) {
        @Override
        public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
            if (level.isClientSide) {
                HeartFruitClient.openGuide();
            }
            return InteractionResultHolder.sidedSuccess(player.getItemInHand(hand), level.isClientSide);
        }
    });
    static final Supplier<MenuType<UpgradeMenu>> MENU = MENUS.register("upgrade",
            () -> new MenuType<>(UpgradeMenu::new, FeatureFlags.DEFAULT_FLAGS));

    public HeartFruit(IEventBus bus) {
        COMPONENTS.register(bus);
        ITEMS.register(bus);
        MENUS.register(bus);
        DeferredRegister<CreativeModeTab> tabs = DeferredRegister.create(Registries.CREATIVE_MODE_TAB, ID);
        tabs.register("fruits", () -> CreativeModeTab.builder()
                .title(Component.translatable("itemGroup.heartfruit"))
                .icon(HEART::toStack)
                .displayItems(List.of(HEART, FADE, GUIDE))
                .build());
        tabs.register(bus);
        NeoForge.EVENT_BUS.addListener(FruitHealth::onClone);
        NeoForge.EVENT_BUS.addListener(FruitHealth::registerCommand);
    }

    static Component text(String key, Object... args) {
        return Component.translatable(ID + "." + key, args);
    }
}
