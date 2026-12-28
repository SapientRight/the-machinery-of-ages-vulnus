package dev.tmoa.health.client;

import dev.tmoa.health.HealthConfig;
import dev.tmoa.health.ui.Swoon;
import net.minecraft.client.Minecraft;

/**
 * How strongly the own player feels heat, cold and dizziness right now. Each value moves softly towards what the body says,
 * one step per tick, and is drawn between the last two steps. So nothing ever sets in or stops with a jerk.
 */
public final class OwnSenses {
    private static double heat, heatBefore, dizzy, dizzyBefore, shaking, shakingBefore;

    private OwnSenses() {
    }

    /**
     * One tick. While aiming the head is kept stiller.
     *
     * @param swelter   how far the heat has gone to the head, 0 to 1
     * @param trembling how strongly the cold shakes the body, 0 to 1
     */
    static void tick(double swelter, double trembling, boolean concussed, boolean aiming) {
        heatBefore = heat;
        heat = Swoon.ease(heat, swelter);
        shakingBefore = shaking;
        shaking = Swoon.ease(shaking, trembling);
        dizzyBefore = dizzy;
        dizzy = Swoon.ease(dizzy, concussed ? HealthConfig.DIZZINESS.get() / 100.0 * (aiming ? 0.4 : 1) : 0);
    }

    static void clear() {
        heat = heatBefore = dizzy = dizzyBefore = shaking = shakingBefore = 0;
    }

    /** 0 to 1, for the warm tint and the sway. */
    static double heat(float partial) {
        return heatBefore + (heat - heatBefore) * partial;
    }

    static boolean cool() {
        return heat <= 0 && heatBefore <= 0;
    }

    /** The own shivering, without the steps in which others are told of it. */
    static double shaking(float partial) {
        return shakingBefore + (shaking - shakingBefore) * partial;
    }

    static boolean calm() {
        return shaking <= 0 && shakingBefore <= 0;
    }

    /** Asked by GameRendererMixin in every frame: the strength of the nausea picture, 0 while the head is clear. */
    public static float dizziness() {
        if (dizzy <= 0 && dizzyBefore <= 0) {
            return 0;
        }
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player == null) {
            return 0;
        }
        float partial = minecraft.getTimer().getGameTimeDeltaPartialTick(false);
        double wave = Swoon.dizzy((minecraft.player.tickCount + partial) / 20.0);
        return (float) ((dizzyBefore + (dizzy - dizzyBefore) * partial) * wave);
    }
}
