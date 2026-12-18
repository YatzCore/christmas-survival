package com.christmassurvival.ritual;

import net.minecraft.network.chat.Component;
import net.minecraft.util.RandomSource;

/** Holiday & winter dad-jokes rolled when pulling a Christmas Cracker. */
public final class CrackerJokes {
    public static final int COUNT = 20;

    private CrackerJokes() {}

    public static Component pickRandom(RandomSource random) {
        return byIndex(random.nextInt(COUNT));
    }

    public static Component byIndex(int index) {
        int safe = Math.floorMod(index, COUNT);
        return Component.translatable("cracker.christmassurvival.joke." + safe);
    }
}
