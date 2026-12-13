package com.catseed.heartfruit;

import static com.catseed.heartfruit.HeartFruit.text;
import static net.minecraft.commands.Commands.argument;
import static net.minecraft.commands.Commands.literal;

import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.exceptions.SimpleCommandExceptionType;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.attributes.RangedAttribute;
import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;

final class FruitHealth {
    private static final ResourceLocation ID = ResourceLocation.fromNamespaceAndPath(HeartFruit.ID, "max_health");

    private static double bonus(Player player) {
        AttributeModifier modifier = player.getAttribute(Attributes.MAX_HEALTH).getModifier(ID);
        return modifier == null ? 0 : modifier.amount();
    }

    private static void setBonus(Player player, double amount) {
        AttributeInstance attribute = player.getAttribute(Attributes.MAX_HEALTH);
        if (amount == 0) {
            attribute.removeModifier(ID);
        } else {
            attribute.addOrReplacePermanentModifier(
                    new AttributeModifier(ID, amount, AttributeModifier.Operation.ADD_VALUE));
        }
        if (player.getHealth() > player.getMaxHealth()) {
            player.setHealth(player.getMaxHealth());
        }
    }

    static void change(Player player, long hearts) {
        // Bound only our contribution. Temporary effects and equipment must never become permanent.
        double base = player.getAttributeBaseValue(Attributes.MAX_HEALTH);
        double before = base + bonus(player);
        double limit = ((RangedAttribute) Attributes.MAX_HEALTH.value()).getMaxValue();
        double after = Mth.clamp(before + 2.0 * hearts, 2.0, limit);
        if (after == before) {
            player.displayClientMessage(text(hearts > 0 ? "health.max" : "health.min"), true);
            return;
        }
        setBonus(player, after - base);
        player.displayClientMessage(text("health.changed", player.getMaxHealth() / 2.0F), true);
    }

    static void onClone(PlayerEvent.Clone event) {
        double amount = bonus(event.getOriginal());
        if (event.isWasDeath() && amount != 0) {
            Player player = event.getEntity();
            setBonus(player, amount);
            player.setHealth(player.getMaxHealth());
        }
    }

    static void registerCommand(RegisterCommandsEvent event) {
        event.getDispatcher().register(literal("resetmaxhealth")
                .requires(source -> source.hasPermission(2))
                .executes(ctx -> reset(ctx.getSource(), ctx.getSource().getPlayerOrException()))
                .then(argument("player", EntityArgument.player())
                        .executes(ctx -> reset(ctx.getSource(), EntityArgument.getPlayer(ctx, "player")))));
    }

    private static int reset(CommandSourceStack source, ServerPlayer target) throws CommandSyntaxException {
        if (!target.isAlive()) {
            throw new SimpleCommandExceptionType(text("reset.dead")).create();
        }
        setBonus(target, 0);
        var message = text("reset.done", target.getDisplayName(), target.getMaxHealth() / 2.0F);
        source.sendSuccess(() -> message, false);
        if (source.getEntity() != target) {
            target.displayClientMessage(message, true);
        }
        return 1;
    }
}
