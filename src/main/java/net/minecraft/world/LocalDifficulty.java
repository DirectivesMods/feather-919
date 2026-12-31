package net.minecraft.world;

import net.minecraft.util.math.MathHelper;

public class LocalDifficulty {
    private final Difficulty base;
    private final float difficulty;

    public LocalDifficulty(Difficulty base, long timeOfDay, long inhabitedTime, float moonSize) {
        this.base = base;
        this.difficulty = this.calculate(base, timeOfDay, inhabitedTime, moonSize);
    }

    public float get() {
        return this.difficulty;
    }

    public float getMultiplier() {
        if (this.difficulty < 2.0F) {
            return 0.0F;
        } else {
            return this.difficulty > 4.0F ? 1.0F : (this.difficulty - 2.0F) / 2.0F;
        }
    }

    private float calculate(Difficulty base, long timeOfDay, long inhabitedTime, float moonSize) {
        if (base == Difficulty.PEACEFUL) {
            return 0.0F;
        }

        boolean bl = base == Difficulty.HARD;
        float f = 0.75F;
        float g = MathHelper.clamp(((float)timeOfDay + -72000.0F) / 1440000.0F, 0.0F, 1.0F) * 0.25F;
        f += g;
        float h = 0.0F;
        h += MathHelper.clamp((float)inhabitedTime / 3600000.0F, 0.0F, 1.0F) * (bl ? 1.0F : 0.75F);
        h += MathHelper.clamp(moonSize * 0.25F, 0.0F, g);
        if (base == Difficulty.EASY) {
            h *= 0.5F;
        }

        f += h;
        return base.getId() * f;
    }
}
