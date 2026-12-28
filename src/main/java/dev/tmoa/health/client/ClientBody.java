package dev.tmoa.health.client;

import dev.tmoa.health.HealthNetwork;
import dev.tmoa.health.rules.Body;
import dev.tmoa.health.rules.BodyWire;
import dev.tmoa.health.rules.Treatment;
import dev.tmoa.health.rules.Tuning;
import dev.tmoa.health.ui.EffectRow;
import dev.tmoa.health.ui.Sight;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.world.Difficulty;

/** What the client knows about bodies: the own one, the one on the open screen, and the treatment under way. */
final class ClientBody implements HealthNetwork.Receiver {
    static final ClientBody INSTANCE = new ClientBody();

    Body own = new Body();
    // Worked out once per news, because the screen asks in every frame.
    private double bleeding, draining;
    double haze;
    boolean hurt;
    /** The stage of each sign with an icon. */
    final int[] signs = new int[EffectRow.Sign.ALL.length];
    /** How dark the last stretch before death is drawn now, and one tick before. */
    double dark, darkBefore;

    /** Entity id of the other player whose screen is open, or -1. */
    int patient = -1;
    Body patientBody = new Body();
    float patientCondition = 1;

    /** The treatment under way, or null. */
    Treatment running;
    String runningText = "";
    private int runningTicks, runningTotal;

    final Messages messages = new Messages();

    private ClientBody() {
    }

    /** A new life or another world: the server tells everything anew. */
    void forget() {
        set(new Body());
        messages.forget();
        dark = darkBefore = 0;
        running = null;
        patient = -1;
    }

    // News of the server

    @Override
    public void body(int entity, int[] data, float condition) {
        Minecraft minecraft = Minecraft.getInstance();
        receive(entity, minecraft.player == null || entity == minecraft.player.getId(), data, condition);
    }

    void receive(int entity, boolean mine, int[] data, float condition) {
        Body body = BodyWire.decode(data, Tuning.active);
        if (mine) {
            messages.tell(body);
            set(body);
        } else {
            patient = entity;
            patientBody = body;
            patientCondition = condition;
        }
    }

    private void set(Body body) {
        Tuning t = Tuning.active;
        own = body;
        bleeding = body.bleeding(t);
        draining = body.ill.loss(body, t);
        haze = body.effects(t).haze();
        hurt = !body.wounds.isEmpty() || body.bloodLoss > 0 || body.anyTourniquet();
        for (EffectRow.Sign sign : EffectRow.Sign.ALL) {
            signs[sign.ordinal()] = sign.stage(body, t);
        }
    }

    @Override
    public void progress(int treatment, int ticks) {
        running = treatment < 0 || treatment >= Treatment.ALL.length ? null : Treatment.ALL[treatment];
        runningText = running == null ? "" : I18n.get("tmoa_health.treat." + running.id);
        runningTicks = 0;
        runningTotal = Math.max(1, ticks);
    }

    @Override
    public void open(int entity) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.level != null && minecraft.level.getEntity(entity) != null && minecraft.screen == null) {
            minecraft.setScreen(new HealthScreen(entity, minecraft.level.getEntity(entity).getDisplayName().getString()));
        }
    }

    @Override
    public void signs(int entity, int signs) {
        SignsInSight.sign(entity, signs);
    }

    // Time

    void tickTreatment() {
        if (running != null && runningTicks < runningTotal) {
            runningTicks++;
        }
    }

    /** How far the treatment is, 0 to a little over 1. */
    double progress(float partial) {
        return running == null ? 0 : (double) (runningTicks + partial) / runningTotal;
    }

    /** Every tick: the darkness before death, and the warnings. The numbers are those of {@link Messages#watch}. */
    void watch(double danger, double condition, double blood, double drain, long now) {
        darkBefore = dark;
        dark = Sight.ease(dark, condition > 0 ? Sight.dark(condition, blood + drain) : 0);
        messages.watch(own, danger, condition, blood, drain, now);
    }

    // The own player

    static double condition(LocalPlayer player) {
        return player.getHealth() / player.getMaxHealth();
    }

    /** Health lost to bleeding per second. In peaceful there is no danger to life. */
    double bleeding(LocalPlayer player) {
        return player.level().getDifficulty() == Difficulty.PEACEFUL ? 0 : bleeding;
    }

    /** Health lost to an illness. It dims the sight like bleeding, but it is no reason to speak of blood. */
    double draining(LocalPlayer player) {
        return player.level().getDifficulty() == Difficulty.PEACEFUL ? 0 : draining;
    }
}
