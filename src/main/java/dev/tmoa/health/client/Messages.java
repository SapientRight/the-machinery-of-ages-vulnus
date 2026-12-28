package dev.tmoa.health.client;

import dev.tmoa.health.HealthConfig;
import dev.tmoa.health.rules.Body;
import dev.tmoa.health.rules.Illnesses;
import dev.tmoa.health.rules.Tuning;
import dev.tmoa.health.ui.Changes;
import dev.tmoa.health.ui.Sight;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;

import java.util.ArrayList;
import java.util.List;

/**
 * The short lines above the hotbar. Two kinds: warnings, which prevent an unfair death and are on by default, and news about
 * everything else, which a player has to ask for.
 */
final class Messages {
    /** @param until game time at which it goes */
    record Line(String text, int colour, long until) {
    }

    private static final int WARNING = 0xFFE08A7C, NEWS = 0xFFE4E2D8;
    private static final int MOST_LINES = 4, NEWS_TICKS = 80, WARNING_TICKS = 100, LAST_WARNING_TICKS = 160;
    /** Ticks until a danger that is still there is told again. */
    private static final int REPEAT = 400;

    final List<Line> lines = new ArrayList<>();
    private final Changes changes = new Changes();
    private final Sight.LastCall last = new Sight.LastCall();
    private long nextWarning;

    void forget() {
        changes.forget();
        last.forget();
        nextWarning = 0;
        lines.clear();
    }

    /** What got worse since the last news of the own body. */
    void tell(Body body) {
        for (Changes.Change change : changes.read(body, Tuning.active)) {
            switch (change.kind()) {
                case NECK -> {
                    warn("tmoa_health.message.neck", WARNING_TICKS);
                    alarm();
                }
                case WOUND -> news(I18n.get("tmoa_health.message.wound", I18n.get("tmoa_health.wound." + change.wound().type.id),
                        I18n.get("tmoa_health.part." + change.wound().part.id)));
                case INFECTION -> news(I18n.get("tmoa_health.message.infection." + change.level()));
                case TOURNIQUET -> news(I18n.get(
                        change.level() == 2 ? "tmoa_health.message.tourniquet_late" : "tmoa_health.message.tourniquet_soon"));
                case ILLNESS -> {
                    if (!IllnessIcons.tells(change.illness())) {
                        warn("tmoa_health.message.illness." + change.illness().id + "." + change.level(), WARNING_TICKS);
                    }
                }
                case BLOOD -> news(I18n.get("tmoa_health.message.blood_low"));
                case DIRTY -> news(I18n.get("tmoa_health.message.dirty_dressing"));
            }
        }
    }

    /**
     * Every tick. Says it again from time to time for as long as death is near, and surely once in the last seconds.
     *
     * @param danger of bleeding to death, see {@link Sight#danger}
     * @param blood  share of health that bleeding takes per second
     * @param drain  the same for an illness
     */
    void watch(Body own, double danger, double condition, double blood, double drain, long now) {
        lines.removeIf(line -> line.until() <= now);
        if (last.due(condition, blood + drain)) {
            nextWarning = now + REPEAT;
            if (blood >= drain) {
                warn("tmoa_health.message.blood_critical", LAST_WARNING_TICKS);
            } else if (!IllnessIcons.tells(own.heat < 0 ? Illnesses.Kind.HYPOTHERMIA : Illnesses.Kind.HEAT)) {
                // With icons an illness never writes on the screen, not even at the end: the picture darkens instead.
                warn(own.heat < 0 ? "tmoa_health.message.illness.hypothermia.3" : "tmoa_health.message.illness.heat.2", LAST_WARNING_TICKS);
            }
        } else if (danger <= 0) {
            nextWarning = 0;
        } else if (now >= nextWarning) {
            nextWarning = now + REPEAT;
            warn("tmoa_health.message.blood_critical", WARNING_TICKS);
        }
    }

    private void warn(String key, int ticks) {
        if (Minecraft.getInstance().level != null && HealthConfig.WARNINGS.get()) {
            String text = I18n.get(key);
            // Never the same line twice at once.
            lines.removeIf(line -> line.text().equals(text));
            line(text, WARNING, ticks);
        }
    }

    private void news(String text) {
        if (Minecraft.getInstance().level != null && HealthConfig.ALL_MESSAGES.get()) {
            line(text, NEWS, NEWS_TICKS);
        }
    }

    private void line(String text, int colour, int ticks) {
        lines.add(new Line(text, colour, Minecraft.getInstance().level.getGameTime() + ticks));
        if (lines.size() > MOST_LINES) {
            lines.remove(0);
        }
    }

    /** Only for the neck, which leaves no time to notice a line of text. */
    private static void alarm() {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player != null && HealthConfig.WARNINGS.get()) {
            minecraft.player.playNotifySound(SoundEvents.NOTE_BLOCK_BASS.value(), SoundSource.PLAYERS, 1F, 0.6F);
        }
    }
}
