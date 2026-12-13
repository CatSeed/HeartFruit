package com.catseed.heartfruit;

import static com.catseed.heartfruit.HeartFruit.*;
import static net.minecraft.core.component.DataComponents.CUSTOM_DATA;
import static net.minecraft.core.component.DataComponents.CUSTOM_NAME;
import static net.minecraft.world.InteractionHand.MAIN_HAND;
import static net.minecraft.world.InteractionHand.OFF_HAND;

import java.util.List;
import net.minecraft.core.NonNullList;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerSynchronizer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder(ID)
@PrefixGameTestTemplate(false)
public final class FruitGameTests {
    private static Player player(GameTestHelper test, GameType mode) {
        Player player = test.makeMockPlayer(mode);
        mode.updatePlayerAbilities(player.getAbilities());
        player.setPos(test.absoluteVec(new Vec3(1.5, 0.5, 1.5)));
        player.setNoGravity(true);
        return player;
    }

    private static UpgradeMenu open(Player player, InteractionHand hand, ItemStack stack) {
        player.setItemInHand(hand, stack);
        var menu = new UpgradeMenu(1, player.getInventory(), hand);
        player.containerMenu = menu;
        return menu;
    }

    private static void eat(GameTestHelper test, Player player, InteractionHand hand) {
        player.getItemInHand(hand).use(test.getLevel(), player, hand);
        test.assertValueEqual(player.getUseItemRemainingTicks(), 16, "eat duration");
        for (int i = 0; i < 15; i++) player.tick();
        test.assertTrue(player.isUsingItem(), "finished early");
        player.tick();
        test.assertFalse(player.isUsingItem(), "still eating");
    }

    @GameTest(template = "empty")
    public static void syncWhileOpen(GameTestHelper test) {
        Player server = player(test, GameType.SURVIVAL);
        Player client = player(test, GameType.SURVIVAL);
        server.getInventory().items.set(2, new ItemStack(Items.BLAZE_POWDER, 1));
        server.getInventory().items.set(9, new ItemStack(Items.BLAZE_POWDER, 64));
        UpgradeMenu menu = open(server, OFF_HAND, FADE.toStack(3));
        // Mirror an already visible inventory and apply only changes sent by the active menu.
        for (int i = 0; i < server.getInventory().getContainerSize(); i++) {
            client.getInventory().setItem(i, server.getInventory().getItem(i).copy());
        }
        UpgradeMenu view = new UpgradeMenu(menu.containerId, client.getInventory());
        menu.setSynchronizer(new ContainerSynchronizer() {
            @Override
            public void sendInitialData(AbstractContainerMenu source, NonNullList<ItemStack> items,
                                        ItemStack carried, int[] data) {
                view.initializeContents(0, items.stream().map(ItemStack::copy).toList(), carried.copy());
                for (int i = 0; i < data.length; i++) view.setData(i, data[i]);
            }

            @Override
            public void sendSlotChange(AbstractContainerMenu source, int index, ItemStack stack) {
                view.setItem(index, 0, stack.copy());
            }

            @Override
            public void sendCarriedChange(AbstractContainerMenu source, ItemStack stack) {
                view.setCarried(stack.copy());
            }

            @Override
            public void sendDataChange(AbstractContainerMenu source, int index, int value) {
                view.setData(index, value);
            }
        });
        for (int i = 1; i <= 2; i++) {
            test.assertTrue(menu.clickMenuButton(server, view.request.get()), "click rejected");
            menu.broadcastChanges();
            test.assertTrue(client.getInventory().getItem(2).isEmpty(), "stale hotbar while open");
            test.assertValueEqual(client.getInventory().getItem(9).getCount(), 65 - 3 * i, "inventory stack");
            test.assertValueEqual(view.powder.get(), client.getInventory().countItem(Items.BLAZE_POWDER), "stock mismatch");
            test.assertValueEqual(Upgrade.of(client.getOffhandItem()).level(), i, "offhand level");
        }
        test.succeed();
    }

    @GameTest(template = "empty")
    public static void recipesAndTab(GameTestHelper test) {
        var world = test.getLevel();
        var tab = BuiltInRegistries.CREATIVE_MODE_TAB.getOptional(ResourceLocation.fromNamespaceAndPath(ID, "fruits")).orElseThrow();
        tab.buildContents(new CreativeModeTab.ItemDisplayParameters(world.enabledFeatures(), false, world.registryAccess()));
        var items = List.copyOf(tab.getDisplayItems());
        test.assertValueEqual(items.size(), 3, "creative entries");
        test.assertTrue(items.get(2).is(GUIDE.get()) && items.get(2).getMaxStackSize() == 1, "guide missing");
        for (int i = 0; i < 2; i++) {
            var x = new ItemStack(i == 0 ? Items.GLISTERING_MELON_SLICE : Items.FERMENTED_SPIDER_EYE);
            var input = CraftingInput.of(3, 3, List.of(x, x, x, x, new ItemStack(Items.BEETROOT), x, x, x, x));
            var recipe = world.getRecipeManager().getRecipeFor(RecipeType.CRAFTING, input, world).orElseThrow();
            var result = recipe.value().assemble(input, world.registryAccess());
            test.assertTrue(ItemStack.matches(result, items.get(i)), "wrong crafting output");
            test.assertTrue(result.hasFoil() && result.getMaxStackSize() == 64, "stack or glint");
        }
        test.succeed();
    }

    @GameTest(template = "empty")
    public static void crossStackAndReplay(GameTestHelper test) {
        var player = player(test, GameType.SURVIVAL);
        var items = player.getInventory().items;
        items.set(2, new ItemStack(Items.BLAZE_POWDER, 11));
        items.set(9, new ItemStack(Items.BLAZE_POWDER, 64));
        items.set(10, new ItemStack(Items.BLAZE_POWDER, 64));
        items.get(10).set(CUSTOM_NAME, Component.literal("keep"));
        var fruit = FADE.toStack(12);
        var menu = open(player, MAIN_HAND, fruit);
        for (int i = 1; i <= 8; i++) {
            int id = menu.request.get();
            test.assertTrue(menu.clickMenuButton(player, id), "click rejected");
            test.assertFalse(menu.clickMenuButton(player, id), "replay accepted");
            test.assertValueEqual(player.getInventory().countItem(Items.BLAZE_POWDER), 139 - 12 * i, "actual powder");
            test.assertValueEqual(menu.powder.get(), 139 - 12 * i, "displayed powder");
            test.assertValueEqual(Upgrade.of(fruit), new Upgrade(i, 100), "purple upgrade");
            if (i == 1) {
                test.assertTrue(items.get(2).isEmpty() && items.get(9).getCount() == 63
                        && items.get(10).getCount() == 64, "wrong slots charged");
            }
        }
        test.assertTrue(items.get(9).isEmpty() && items.get(10).getCount() == 43, "wrong remainder");
        test.assertValueEqual(items.get(10).get(CUSTOM_NAME), Component.literal("keep"), "powder metadata");
        test.succeed();
    }

    @GameTest(template = "empty")
    public static void insufficientAndFailedRoll(GameTestHelper test) {
        var player = player(test, GameType.SURVIVAL);
        var fruit = HEART.toStack(5);
        fruit.set(UPGRADE.get(), new Upgrade(4, 0));
        var menu = open(player, MAIN_HAND, fruit);
        var items = player.getInventory().items;
        items.set(8, new ItemStack(Items.BLAZE_POWDER, 4));
        menu.clickMenuButton(player, menu.request.get());
        test.assertValueEqual(menu.result.get(), UpgradeMenu.SHORT, "short result");
        test.assertValueEqual(items.get(8).getCount(), 4, "charged without stock");
        items.set(9, new ItemStack(Items.BLAZE_POWDER, 3));
        menu.clickMenuButton(player, menu.request.get());
        test.assertValueEqual(menu.result.get(), UpgradeMenu.FAILURE, "failed result");
        test.assertValueEqual(player.getInventory().countItem(Items.BLAZE_POWDER), 2, "wrong failure cost");
        test.assertValueEqual(Upgrade.of(fruit), new Upgrade(4, 0), "failure changed level");
        test.succeed();
    }

    @GameTest(template = "empty")
    public static void offhandPowderExactCost(GameTestHelper test) {
        var player = player(test, GameType.SURVIVAL);
        var inventory = player.getInventory();
        inventory.setItem(2, new ItemStack(Items.BLAZE_POWDER, 63));
        player.setItemInHand(OFF_HAND, new ItemStack(Items.BLAZE_POWDER));
        var fruit = FADE.toStack(64);
        var menu = open(player, MAIN_HAND, fruit);
        test.assertValueEqual(menu.powder.get(), 64, "offhand missing from displayed stock");
        int request = menu.request.get();
        test.assertTrue(menu.clickMenuButton(player, request), "exact cost rejected");
        test.assertFalse(menu.clickMenuButton(player, request), "duplicate upgrade");
        test.assertValueEqual(Upgrade.of(fruit).level(), 1, "full stack not upgraded");
        test.assertValueEqual(fruit.getCount(), 64, "fruit count changed");
        test.assertTrue(inventory.getItem(2).isEmpty() && player.getOffhandItem().isEmpty(), "powder left");
        test.assertValueEqual(menu.powder.get(), 0, "stock not refreshed");
        test.succeed();
    }

    @GameTest(template = "empty")
    public static void offhandPowderRemainder(GameTestHelper test) {
        var player = player(test, GameType.SURVIVAL);
        var powder = new ItemStack(Items.BLAZE_POWDER, 8);
        powder.set(CUSTOM_NAME, Component.literal("keep"));
        player.setItemInHand(OFF_HAND, powder);
        player.getInventory().setItem(35, new ItemStack(Items.BLAZE_POWDER, 3));
        var fruit = HEART.toStack(5);
        fruit.set(UPGRADE.get(), new Upgrade(4, 0));
        var menu = open(player, MAIN_HAND, fruit);
        for (int remaining : new int[]{6, 1}) {
            menu.clickMenuButton(player, menu.request.get());
            test.assertValueEqual(menu.result.get(), UpgradeMenu.FAILURE, "wrong result");
            test.assertTrue(player.getInventory().getItem(35).isEmpty(), "main inventory must be used first");
            test.assertValueEqual(player.getOffhandItem().getCount(), remaining, "wrong offhand cost");
            test.assertValueEqual(menu.powder.get(), remaining, "wrong displayed remainder");
        }
        menu.clickMenuButton(player, menu.request.get());
        test.assertValueEqual(menu.result.get(), UpgradeMenu.SHORT, "shortage not detected");
        test.assertValueEqual(player.getOffhandItem().getCount(), 1, "charged despite shortage");
        test.assertValueEqual(player.getOffhandItem().get(CUSTOM_NAME), Component.literal("keep"), "offhand data lost");
        test.assertValueEqual(Upgrade.of(fruit), new Upgrade(4, 0), "failed upgrade changed fruit");
        test.succeed();
    }

    @GameTest(template = "empty")
    public static void offhandRoundTrip(GameTestHelper test) {
        var player = player(test, GameType.SURVIVAL);
        var registries = test.getLevel().registryAccess();
        var fruit = HEART.toStack(2);
        fruit.set(CUSTOM_NAME, Component.literal("种子猫"));
        fruit.enchant(registries.lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(Enchantments.UNBREAKING), 1);
        CustomData.update(CUSTOM_DATA, fruit, tag -> tag.putInt("other", 0));
        var original = fruit.copy();
        player.setItemInHand(MAIN_HAND, new ItemStack(Items.BLAZE_POWDER, 6));
        var menu = open(player, OFF_HAND, fruit);
        menu.clickMenuButton(player, menu.request.get());
        test.assertTrue(player.getOffhandItem() == fruit, "stack replaced");
        var upgrade = Upgrade.of(fruit);
        test.assertTrue(upgrade.level() == 1 && upgrade.chance() >= 10 && upgrade.chance() <= 100, "red roll");
        original.set(UPGRADE.get(), upgrade);
        var decoded = ItemStack.parse(registries, fruit.save(registries)).orElseThrow();
        test.assertTrue(ItemStack.matches(decoded, original), "component loss");
        test.assertValueEqual(player.getMainHandItem().getCount(), 4, "main hand powder");
        test.succeed();
    }

    @GameTest(template = "empty")
    public static void rejectStaleTarget(GameTestHelper test) {
        var player = player(test, GameType.SURVIVAL);
        player.getInventory().items.set(9, new ItemStack(Items.BLAZE_POWDER, 64));
        var fruit = HEART.toStack(8);
        var menu = open(player, MAIN_HAND, fruit);
        int id = menu.request.get();
        player.getInventory().selected = 1;
        test.assertFalse(menu.clickMenuButton(player, id), "switched hand");
        player.getInventory().selected = 0;
        fruit.shrink(1);
        test.assertFalse(menu.clickMenuButton(player, id), "stack changed");
        fruit.grow(1);
        test.assertFalse(menu.clickMenuButton(player, 0), "invalid id");
        var reopened = open(player, MAIN_HAND, fruit);
        test.assertFalse(menu.clickMenuButton(player, id), "old menu");
        test.assertFalse(reopened.clickMenuButton(player, id), "old request");
        test.assertValueEqual(player.getInventory().countItem(Items.BLAZE_POWDER), 64, "stale cost");
        test.succeed();
    }

    @GameTest(template = "empty")
    public static void redEatingAndEffects(GameTestHelper test) {
        var player = player(test, GameType.SURVIVAL);
        var fruit = HEART.toStack(2);
        test.assertValueEqual(Upgrade.of(fruit).eatChance(), 10, "base chance");
        test.assertValueEqual(new Upgrade(5, 100).eatChance(), 55, "midpoint");
        test.assertValueEqual(new Upgrade(10, 10).eatChance(), 100, "level ten");
        fruit.set(UPGRADE.get(), new Upgrade(11, 10));
        player.setItemInHand(OFF_HAND, fruit);
        eat(test, player, OFF_HAND);
        test.assertValueEqual(player.getMaxHealth(), 24F, "level 11");
        test.assertValueEqual(fruit.getCount(), 1, "survival consumed one");
        test.assertLivingEntityHasMobEffect(player, MobEffects.REGENERATION, 4);
        test.assertLivingEntityHasMobEffect(player, MobEffects.FIRE_RESISTANCE, 0);
        test.succeed();
    }

    @GameTest(template = "empty")
    public static void creativeAndFloor(GameTestHelper test) {
        Player player = player(test, GameType.CREATIVE);
        var fruit = FADE.toStack(3);
        fruit.set(UPGRADE.get(), new Upgrade(100, 100));
        player.setItemInHand(MAIN_HAND, fruit);
        eat(test, player, MAIN_HAND);
        test.assertValueEqual(player.getMaxHealth(), 2F, "one-heart limit");
        test.assertValueEqual(player.getHealth(), 2F, "current health clamp");
        test.assertValueEqual(fruit.getCount(), 3, "creative consumption");
        eat(test, player, MAIN_HAND);
        test.assertValueEqual(player.getMaxHealth(), 2F, "went below limit");
        test.succeed();
    }

    @GameTest(template = "empty")
    public static void interruptedAndSneaking(GameTestHelper test) {
        var player = player(test, GameType.SURVIVAL);
        var fruit = FADE.toStack();
        player.setItemInHand(MAIN_HAND, fruit);
        fruit.use(test.getLevel(), player, MAIN_HAND);
        player.tick();
        player.releaseUsingItem();
        fruit.use(test.getLevel(), player, MAIN_HAND);
        player.getInventory().selected = 1;
        for (int i = 0; i < 17; i++) player.tick();
        player.getInventory().selected = 0;
        player.setShiftKeyDown(true);
        fruit.use(test.getLevel(), player, MAIN_HAND);
        test.assertFalse(player.isUsingItem(), "sneak started eating");
        test.assertValueEqual(player.getMaxHealth(), 20F, "partial use changed health");
        test.assertValueEqual(fruit.getCount(), 1, "partial use ate fruit");
        test.succeed();
    }

    @GameTest(template = "empty")
    public static void saveAndRespawn(GameTestHelper test) {
        var player = player(test, GameType.SURVIVAL);
        FruitHealth.change(player, 3);
        CompoundTag saved = new CompoundTag();
        player.saveWithoutId(saved);
        var loaded = player(test, GameType.SURVIVAL);
        loaded.load(saved);
        test.assertValueEqual(loaded.getMaxHealth(), 26F, "health save");
        var replacement = player(test, GameType.SURVIVAL);
        FruitHealth.onClone(new PlayerEvent.Clone(replacement, loaded, true));
        test.assertValueEqual(replacement.getMaxHealth(), 26F, "respawn");
        test.assertValueEqual(replacement.getHealth(), 26F, "respawn health");
        test.succeed();
    }

    @GameTest(template = "empty")
    @SuppressWarnings("removal")
    public static void commandAndNativeMenu(GameTestHelper test) throws Exception {
        var player = test.makeMockServerPlayerInLevel();
        try {
            player.setItemInHand(MAIN_HAND, HEART.toStack());
            player.setShiftKeyDown(true);
            player.getMainHandItem().use(test.getLevel(), player, MAIN_HAND);
            test.assertTrue(player.containerMenu instanceof UpgradeMenu, "native menu did not open");
            player.closeContainer();
            var attribute = player.getAttribute(Attributes.MAX_HEALTH);
            attribute.addTransientModifier(new AttributeModifier(ResourceLocation.fromNamespaceAndPath("other", "hearts"),
                    4, AttributeModifier.Operation.ADD_VALUE));
            FruitHealth.change(player, 3);
            var dispatcher = player.getServer().getCommands().getDispatcher();
            var source = player.createCommandSourceStack().withSuppressedOutput();
            test.assertFalse(dispatcher.getRoot().getChild("resetmaxhealth").canUse(source.withPermission(0)), "missing permission");
            test.assertValueEqual(dispatcher.execute("resetmaxhealth", source.withPermission(2)), 1, "self command");
            test.assertValueEqual(player.getMaxHealth(), 24F, "external modifier lost");
            FruitHealth.change(player, -1);
            var console = player.getServer().createCommandSourceStack().withSuppressedOutput();
            test.assertValueEqual(dispatcher.execute("resetmaxhealth " + player.getGameProfile().getName(), console), 1, "target");
            test.assertValueEqual(player.getMaxHealth(), 24F, "target max");
        } finally {
            player.getServer().getPlayerList().remove(player);
        }
        test.succeed();
    }
}
