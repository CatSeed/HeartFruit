package com.catseed.heartfruit;

import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.DataSlot;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;

final class UpgradeMenu extends AbstractContainerMenu {
    static final int SUCCESS = 1;
    static final int FAILURE = 2;
    static final int SHORT = 3;

    final DataSlot fading = addDataSlot(DataSlot.standalone());
    final DataSlot count = addDataSlot(DataSlot.standalone());
    final DataSlot level = addDataSlot(DataSlot.standalone());
    final DataSlot chance = addDataSlot(DataSlot.standalone());
    final DataSlot powder = addDataSlot(DataSlot.standalone());
    final DataSlot result = addDataSlot(DataSlot.standalone());
    // Sent last. Each vanilla menu click must echo the current server-issued value.
    final DataSlot request = addDataSlot(DataSlot.standalone());

    private final Inventory inventory;
    private final Level world;
    private final InteractionHand hand;
    private final int selected;
    private ItemStack expected = ItemStack.EMPTY;
    private int inventoryVersion;

    UpgradeMenu(int id, Inventory inventory) {
        this(id, inventory, null);
    }

    UpgradeMenu(int id, Inventory inventory, InteractionHand hand) {
        super(HeartFruit.MENU.get(), id);
        this.inventory = inventory;
        this.world = inventory.player.level();
        this.hand = hand;
        this.selected = inventory.selected;
        // The active menu owns slot synchronization, including the HUD behind this screen.
        // Count and consume from these same slots in order, using the offhand last.
        for (int i = 0; i < Inventory.INVENTORY_SIZE; i++) {
            addInventoryMirror(i);
        }
        addInventoryMirror(Inventory.SLOT_OFFHAND);
        if (hand != null) {
            ItemStack stack = inventory.player.getItemInHand(hand);
            fading.set(stack.is(HeartFruit.FADE.get()) ? 1 : 0);
            updateFruit(stack);
            updatePowder();
            nextRequest();
        }
    }

    private void addInventoryMirror(int index) {
        addSlot(new Slot(inventory, index, 0, 0) {
            @Override
            public boolean isActive() {
                return false;
            }

            @Override
            public boolean mayPlace(ItemStack stack) {
                return false;
            }

            @Override
            public boolean mayPickup(Player player) {
                return false;
            }
        });
    }

    private void updateFruit(ItemStack stack) {
        expected = stack.copy();
        count.set(stack.getCount());
        Upgrade upgrade = Upgrade.of(stack);
        level.set(upgrade.level());
        chance.set(fading.get() == 1 ? 100 : upgrade.chance());
    }

    private void nextRequest() {
        int next;
        do {
            next = inventory.player.getRandom().nextInt(Integer.MAX_VALUE) + 1;
        } while (next == request.get());
        request.set(next);
    }

    private void updatePowder() {
        int total = 0;
        for (Slot slot : slots) {
            ItemStack stack = slot.getItem();
            if (stack.is(Items.BLAZE_POWDER)) {
                total += stack.getCount();
            }
        }
        powder.set(total);
        inventoryVersion = inventory.getTimesChanged();
    }

    @Override
    public void broadcastChanges() {
        if (hand != null && inventoryVersion != inventory.getTimesChanged()) {
            updatePowder();
        }
        super.broadcastChanges();
    }

    @Override
    public boolean stillValid(Player player) {
        return hand != null && player == inventory.player && player.isAlive() && !player.isSpectator()
                && player.level() == world && inventory.selected == selected
                && expected.getItem() instanceof FruitItem && count.get() > 0 && count.get() <= 64
                && ItemStack.matches(expected, player.getItemInHand(hand));
    }

    @Override
    public boolean clickMenuButton(Player player, int id) {
        if (player.containerMenu != this || id == 0 || id != request.get() || !stillValid(player)
                || level.get() == Integer.MAX_VALUE) {
            return false;
        }
        nextRequest();
        updatePowder();
        int cost = count.get();
        if (powder.get() < cost) {
            result.set(SHORT);
            return true;
        }

        // The server thread owns the stacks. Check the full cost first, then mutate only the stacks used.
        int remaining = cost;
        for (Slot slot : slots) {
            ItemStack stack = slot.getItem();
            if (stack.is(Items.BLAZE_POWDER)) {
                int take = Math.min(remaining, stack.getCount());
                stack.shrink(take);
                remaining -= take;
                if (remaining == 0) break;
            }
        }
        if (player.getRandom().nextInt(100) < chance.get()) {
            ItemStack fruit = player.getItemInHand(hand);
            int nextChance = fading.get() == 1 ? 100 : 10 + player.getRandom().nextInt(91);
            fruit.set(HeartFruit.UPGRADE.get(), new Upgrade(level.get() + 1, nextChance));
            updateFruit(fruit);
            result.set(SUCCESS);
        } else {
            result.set(FAILURE);
        }
        inventory.setChanged();
        updatePowder();
        return true;
    }

    @Override
    public void clicked(int slot, int button, ClickType type, Player player) {
        // Slots only synchronize the inventory. This screen accepts button actions exclusively.
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        return ItemStack.EMPTY;
    }
}
