package com.catseed.heartfruit;

import static com.catseed.heartfruit.HeartFruit.*;

import net.minecraft.data.PackOutput;
import net.minecraft.data.recipes.RecipeCategory;
import net.minecraft.data.recipes.RecipeOutput;
import net.minecraft.data.recipes.RecipeProvider;
import net.minecraft.data.recipes.ShapedRecipeBuilder;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ItemLike;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.model.generators.ItemModelProvider;
import net.neoforged.neoforge.common.data.LanguageProvider;
import net.neoforged.neoforge.data.event.GatherDataEvent;

@EventBusSubscriber(modid = ID)
public final class FruitData {
    @SubscribeEvent
    public static void gather(GatherDataEvent event) {
        var generator = event.getGenerator();
        PackOutput output = generator.getPackOutput();
        generator.addProvider(event.includeServer(), new RecipeProvider(output, event.getLookupProvider()) {
            @Override
            protected void buildRecipes(RecipeOutput recipes) {
                fruit(recipes, HEART, Items.GLISTERING_MELON_SLICE);
                fruit(recipes, FADE, Items.FERMENTED_SPIDER_EYE);
            }

            private void fruit(RecipeOutput recipes, ItemLike result, ItemLike surround) {
                ShapedRecipeBuilder.shaped(RecipeCategory.FOOD, result)
                        .define('B', Items.BEETROOT).define('X', surround)
                        .pattern("XXX").pattern("XBX").pattern("XXX")
                        .unlockedBy("has_beetroot", has(Items.BEETROOT))
                        .save(recipes);
            }
        });
        generator.addProvider(event.includeClient(), new ItemModelProvider(output, ID, event.getExistingFileHelper()) {
            @Override
            protected void registerModels() {
                basicItem(HEART.getId());
                basicItem(FADE.getId());
                withExistingParent(GUIDE.getId().getPath(), ResourceLocation.withDefaultNamespace("item/book"));
            }
        });
        generator.addProvider(event.includeClient(), language(output, true));
        generator.addProvider(event.includeClient(), language(output, false));
    }

    private static LanguageProvider language(PackOutput output, boolean zh) {
        return new LanguageProvider(output, ID, zh ? "zh_cn" : "en_us") {
            private void line(String key, String chinese, String english) {
                add(ID + "." + key, zh ? chinese : english);
            }

            @Override
            protected void addTranslations() {
                String heartName = zh ? "生命之果" : "HeartFruit";
                String fadingName = zh ? "褪命之果" : "Fading HeartFruit";
                add("itemGroup.heartfruit", heartName);
                add(HEART.get(), heartName);
                add(FADE.get(), fadingName);
                add(GUIDE.get(), heartName + (zh ? "指南" : " Guide"));
                line("level", "等级 %s", "Level %s");
                line("tooltip.heart", "食用后有 %s%% 的概率增加 %s 颗心", "%s%% chance to gain %s heart(s)");
                line("tooltip.fade", "食用后减少 %s 颗心，至少保留一颗", "Lose %s heart(s), down to one");
                line("tooltip.use", "潜行右键强化手中整组果实", "Sneak and use to upgrade the held stack");
                line("health.changed", "当前生命上限为 %s 颗心", "Maximum health is now %s hearts");
                line("health.miss", "这次没有增加生命上限", "No extra hearts this time");
                line("health.min", "已经只剩一颗心了", "Already at one heart");
                line("health.max", "已达到生命上限", "Maximum health limit reached");
                line("reset.dead", "请等目标玩家复活后再试", "Wait for the player to respawn");
                line("reset.done", "已重置 %s 的果实效果，当前上限为 %s 颗心", "Reset fruit effects for %s. New maximum is %s hearts.");
                line("upgrade.title", "强化%s", "Upgrade %s");
                line("upgrade.action", "强化", "Upgrade");
                line("upgrade.level", "等级 %s → %s", "Level %s → %s");
                line("upgrade.stack", "待强化 %s 颗", "Stack of %s");
                line("upgrade.cost", "需要烈焰粉 × %s", "Blaze Powder × %s");
                line("upgrade.owned", "持有 %s 个", "Owned %s");
                line("upgrade.chance", "强化成功率", "Upgrade chance");
                line("upgrade.next", "下次强化成功率", "Next upgrade chance");
                line("upgrade.hint", "每颗消耗 1 个烈焰粉，少量强化请先拆分", "Split the stack to upgrade fewer.");
                line("upgrade.risk", "强化失败也会消耗烈焰粉", "A failed roll still uses powder.");
                line("upgrade.short", "还缺 %s 个烈焰粉", "Need %s more Blaze Powder");
                line("upgrade.success", "强化成功，已消耗 %s 个烈焰粉", "Success! Used %s Blaze Powder.");
                line("upgrade.fail", "强化失败，已消耗 %s 个烈焰粉", "Failed. Used %s Blaze Powder.");
                line("upgrade.wait", "正在强化，请稍候", "Upgrading…");
                line("upgrade.timeout", "未收到结果，请核对背包后重开", "Check inventory before reopening.");
                line("upgrade.max", "已达最高等级", "Maximum level reached");
                line("guide.heart", heartName + "\n\n食用后有概率增加一颗心。\n初始 10%%，每级 +9%%。\n10 级时概率达到 100%%。\n之后每级多加一颗心。",
                        heartName + "\n10%% chance to gain\none extra heart.\n+9%% per level, up to\n100%% at level 10.\nEach level past 10\nadds one more heart.");
                line("guide.fade", fadingName + "\n\n每颗减少一颗心，每级再多减一颗，最低保留一颗心。强化必定成功。",
                        fadingName + "\n\nLose one heart plus one per level. You keep at least one heart. Upgrades always succeed.");
                line("guide.upgrade", "强化果实\n\n潜行右键打开强化界面。每次强化手中整组，每颗消耗一个烈焰粉，失败也消耗。\n\n只强化一颗请先拆分。红果升级后，下次强化成功率随机变为 10%% 至 100%%。",
                        "Upgrades\n\nSneak and use a fruit. Each attempt costs one blaze powder per fruit, even on failure. Split stacks first.\n\nUpgrading " + heartName + " rerolls its upgrade chance to 10–100%%.");
                line("guide.reset", "恢复生命上限\n\n死亡后，果实对生命上限的影响依然保留。\n\n管理员可用以下命令清除自己的果实效果。在命令后加上空格和玩家名，即可为该玩家重置。\n\n/resetmaxhealth",
                        "Resetting health\n\nFruit effects persist through death.\n\nOperators can reset their own fruit effects with\n/resetmaxhealth\nor add a player name to reset that player.");
            }
        };
    }
}
