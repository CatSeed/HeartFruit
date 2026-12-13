package com.catseed.heartfruit;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.ItemStack;

record Upgrade(int level, int chance) {
    static final Upgrade BASE = new Upgrade(0, 100);
    static final Codec<Upgrade> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Codec.intRange(0, Integer.MAX_VALUE).fieldOf("level").forGetter(Upgrade::level),
            Codec.intRange(0, 100).fieldOf("chance").forGetter(Upgrade::chance)
    ).apply(instance, Upgrade::new));
    static final StreamCodec<FriendlyByteBuf, Upgrade> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, Upgrade::level, ByteBufCodecs.VAR_INT, Upgrade::chance, Upgrade::new);

    Upgrade {
        if (level < 0 || chance < 0 || chance > 100) {
            throw new IllegalArgumentException("Invalid fruit upgrade");
        }
    }

    static Upgrade of(ItemStack stack) {
        return stack.getOrDefault(HeartFruit.UPGRADE.get(), BASE);
    }

    int eatChance() {
        return level >= 10 ? 100 : 10 + 9 * level;
    }

    long hearts(boolean fading) {
        return fading ? -1L - level : 1L + Math.max(0, level - 10);
    }
}
