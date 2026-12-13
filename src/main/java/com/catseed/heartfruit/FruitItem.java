package com.catseed.heartfruit;

import static com.catseed.heartfruit.HeartFruit.text;

import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

final class FruitItem extends Item {
    private final boolean fading;

    FruitItem(boolean fading) {
        super(new Properties().food(food(fading)));
        this.fading = fading;
    }

    private static FoodProperties food(boolean fading) {
        var food = new FoodProperties.Builder().nutrition(4).saturationModifier(0.3F).alwaysEdible();
        if (!fading) {
            food.effect(() -> new MobEffectInstance(MobEffects.REGENERATION, 600, 4), 1)
                    .effect(() -> new MobEffectInstance(MobEffects.FIRE_RESISTANCE, 600), 1);
        }
        return food.build();
    }

    @Override
    public int getUseDuration(ItemStack stack, LivingEntity entity) {
        return 16;
    }

    @Override
    public boolean isFoil(ItemStack stack) {
        return true;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        if (!player.isShiftKeyDown()) {
            return super.use(level, player, hand);
        }
        ItemStack stack = player.getItemInHand(hand);
        if (!level.isClientSide && !player.isSpectator()) {
            player.openMenu(new SimpleMenuProvider((id, inventory, owner) ->
                    new UpgradeMenu(id, inventory, hand), text("upgrade.title", getDescription())));
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }

    @Override
    public ItemStack finishUsingItem(ItemStack stack, Level level, LivingEntity entity) {
        Upgrade upgrade = Upgrade.of(stack);
        ItemStack result = super.finishUsingItem(stack, level, entity);
        if (!level.isClientSide && entity instanceof Player player && player.isAlive()) {
            if (fading || player.getRandom().nextInt(100) < upgrade.eatChance()) {
                FruitHealth.change(player, upgrade.hearts(fading));
            } else {
                player.displayClientMessage(text("health.miss"), true);
            }
        }
        return result;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
        Upgrade upgrade = Upgrade.of(stack);
        lines.add(Component.translatable("heartfruit.level", upgrade.level()).withStyle(ChatFormatting.GOLD));
        lines.add(fading ? text("tooltip.fade", -upgrade.hearts(true))
                : text("tooltip.heart", upgrade.eatChance(), upgrade.hearts(false)));
        lines.add(Component.translatable("heartfruit.tooltip.use").withStyle(ChatFormatting.GRAY));
    }
}
