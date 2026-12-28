package dev.tmoa.health;

import dev.tmoa.health.rules.Tuning;
import net.minecraft.network.chat.Component;
import net.neoforged.fml.event.config.ModConfigEvent;
import net.neoforged.neoforge.common.ModConfigSpec;
import net.neoforged.neoforge.common.ModConfigSpec.BooleanValue;
import net.neoforged.neoforge.common.ModConfigSpec.DoubleValue;
import net.neoforged.neoforge.common.ModConfigSpec.EnumValue;
import net.neoforged.neoforge.common.ModConfigSpec.IntValue;
import net.neoforged.neoforge.common.TranslatableEnum;

import java.lang.reflect.Field;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;

/**
 * The settings of the mod. The server file has the rules, holds every number of {@link Tuning} and travels to the clients
 * at login. The client file only changes what one player sees and hears.
 * <p>
 * The settings screen of NeoForge lists the entries in the order in which they are defined here, so the switches that most
 * players look for come first and the many numbers are in groups below them. Its texts are in the language files under
 * {@code tmoa_health.configuration}. A key and its group must never change: the value that a player set would be lost.
 */
public final class HealthConfig {
    /** {@link Tuning.Difficulty} with a name for the settings screen, because the rules know no Minecraft class. */
    public enum Level implements TranslatableEnum {
        EASY(Tuning.Difficulty.EASY), NORMAL(Tuning.Difficulty.NORMAL), HARD(Tuning.Difficulty.HARD);

        private final Tuning.Difficulty rules;

        Level(Tuning.Difficulty rules) {
            this.rules = rules;
        }

        @Override
        public Component getTranslatedName() {
            return choice("difficulty", this);
        }
    }

    public enum Corner implements TranslatableEnum {
        TOP_LEFT, TOP_RIGHT, BOTTOM_LEFT, BOTTOM_RIGHT;

        public boolean right() {
            return this == TOP_RIGHT || this == BOTTOM_RIGHT;
        }

        public boolean bottom() {
            return this == BOTTOM_LEFT || this == BOTTOM_RIGHT;
        }

        @Override
        public Component getTranslatedName() {
            return choice("figureCorner", this);
        }
    }

    public static final ModConfigSpec SERVER_SPEC, CLIENT_SPEC;

    // Server
    private static final EnumValue<Level> DIFFICULTY;
    public static final BooleanValue ARMOUR_BY_PART, OWN_TEMPERATURE, TREAT_OTHERS, GLASS_CUTS;
    private static final BooleanValue HYPOTHERMIA, HEAT_ILLNESS, COMMON_COLD, FOOD_POISONING, CONCUSSION;
    private static final Map<Field, DoubleValue> NUMBERS = new LinkedHashMap<>();

    // Client: on the screen
    public static final BooleanValue SHOW_HEARTS, CORNER_FIGURE, WARNINGS, ALL_MESSAGES, ILLNESS_ICONS;
    public static final EnumValue<Corner> CORNER;
    public static final IntValue ICON_SIZE, ICONS_LEFT, ICONS_DOWN;
    // Client: before the eyes
    public static final BooleanValue FADING, HAZE, HEAT_TINT, TREMBLING, SWEAT;
    public static final IntValue VIEW_SHIVER, DIZZINESS;
    // Client: in the ears
    public static final BooleanValue HEARTBEAT, ILLNESS_SOUNDS, MUFFLED_SOUNDS;
    public static final IntValue ILLNESS_VOLUME;

    static {
        ModConfigSpec.Builder b = new ModConfigSpec.Builder();
        DIFFICULTY = b.comment("One switch for the whole mod. EASY: wounds come less often, bleed slower and heal faster. HARD: the",
                "opposite. It works on top of the numbers below.")
                .defineEnum("difficulty", Level.NORMAL);
        ARMOUR_BY_PART = b.comment(
                "Each armour piece protects only the part of the body it covers. A full suit is as strong as in vanilla.",
                "Off: vanilla armour for the damage. Wounds still look at the piece over the hit part.")
                .define("armourByPart", true);
        OWN_TEMPERATURE = b.comment(
                "A light rule for body heat from biome, wetness and fire. It rests while another mod sets the body heat.")
                .define("ownTemperature", true);
        TREAT_OTHERS = b.comment("Players can treat each other by using an item on the other player.")
                .define("treatOthers", true);
        GLASS_CUTS = b.comment("Breaking glass with a bare hand can cut it. Never more than a light cut.")
                .define("glassCuts", true);
        HYPOTHERMIA = b.comment("A body that stays very cold shivers, then gets hypothermia. The times are in the group illness.")
                .define("hypothermia", true);
        HEAT_ILLNESS = b.comment("A body that stays very hot gets heat exhaustion, then heat stroke.")
                .define("heatIllness", true);
        COMMON_COLD = b.comment("Being wet and cold for long gives a cold. Freezing and starving with it can turn it into pneumonia.")
                .define("commonCold", true);
        FOOD_POISONING = b.comment("Several meals of the items in the tag tmoa_health:spoiled_food make ill.")
                .define("foodPoisoning", true);
        CONCUSSION = b.comment("A very hard blow to the head, a long fall or a near explosion dulls the senses for a minute.")
                .define("concussion", true);
        numbers(b);
        SERVER_SPEC = b.build();

        ModConfigSpec.Builder c = new ModConfigSpec.Builder();
        SHOW_HEARTS = c.comment("Show the hearts of the game again, with what other mods draw on them.")
                .define("showHearts", false);
        ILLNESS_ICONS = c.comment("Bleeding, infected wounds and illnesses are shown by icons beside the status effects. They are no",
                "effects, milk does not remove them. When off, a short line tells of an illness instead.")
                .define("illnessIcons", true);
        ICON_SIZE = c.comment("Size of these icons in percent. At 100 they are as large as the status effects.")
                .defineInRange("iconSize", 100, 50, 200);
        ICONS_LEFT = c.comment("Moves these icons to the left by this many pixels, away from what another mod shows there. They never",
                "leave the screen.")
                .defineInRange("iconsLeft", 0, 0, 2000);
        ICONS_DOWN = c.comment("Moves these icons down by this many pixels. They never leave the screen.")
                .defineInRange("iconsDown", 0, 0, 1000);
        CORNER_FIGURE = c.comment("Show a small body in a corner while you are hurt.")
                .define("cornerFigure", false);
        CORNER = c.comment("Corner of the small body.")
                .defineEnum("figureCorner", Corner.TOP_LEFT);
        WARNINGS = c.comment("One short line when your neck bleeds, you are about to bleed to death, or, without the icons, an illness",
                "begins or gets dangerous.")
                .define("deathWarnings", true);
        ALL_MESSAGES = c.comment("Short lines about every new wound, blood loss, infection and dressings.")
                .define("allMessages", false);

        FADING = c.comment("Colours fade when you are close to death or have lost much blood. Without the hearts this is the sign to",
                "look at your wounds.")
                .define("fadingColours", true);
        HAZE = c.comment("A light haze before the eyes from head wounds and fever.")
                .define("haze", true);
        HEAT_TINT = c.comment("A slight yellow light from above while you have had too much sun or heat.")
                .define("heatTint", true);
        TREMBLING = c.comment("Cold players tremble a little: their arms and body for everyone, your held item for yourself.")
                .define("trembling", true);
        VIEW_SHIVER = c.comment("How much your own view trembles while you shiver with cold and sways slowly while you are too hot, in",
                "percent. 0 is off, 100 is at most about one degree. Only the picture moves, never your aim. It is also",
                "off while the distortion effects or the damage tilt of the game are at 0.")
                .defineInRange("viewShiver", 100, 0, 200);
        DIZZINESS = c.comment("How strongly the picture turns before your eyes during a concussion, in percent. 0 is off, 100 is about",
                "half of the nausea effect of the game. The distortion effects of the game weaken it too.")
                .defineInRange("dizziness", 100, 0, 200);
        SWEAT = c.comment("A drop of sweat now and then on players who are too hot.")
                .define("sweat", true);

        HEARTBEAT = c.comment("Hear your heart when you are close to death from blood loss. Silent while Enhanced Visuals is installed,",
                "which has its own.")
                .define("heartbeat", true);
        ILLNESS_SOUNDS = c.comment("Quiet sounds of ill players: a shaky breath, a cough, a sneeze.")
                .define("illnessSounds", true);
        ILLNESS_VOLUME = c.comment("Volume of these sounds in percent.")
                .defineInRange("illnessVolume", 100, 0, 100);
        MUFFLED_SOUNDS = c.comment("Everything sounds quieter during a concussion.")
                .define("muffledSounds", true);
        CLIENT_SPEC = c.build();
    }

    private HealthConfig() {
    }

    /** One entry for each number of {@link Tuning}, in the groups that stand there. */
    private static void numbers(ModConfigSpec.Builder b) {
        Tuning defaults = new Tuning();
        Tuning.Group group = null;
        for (Field field : Tuning.class.getFields()) {
            Tuning.Num num = field.getAnnotation(Tuning.Num.class);
            if (num == null) {
                continue;
            }
            if (num.group() != group) {
                if (group != null) {
                    b.pop();
                }
                group = num.group();
                b.comment(group.text).push(group.key);
            }
            try {
                NUMBERS.put(field, b.comment(num.text()).defineInRange(field.getName(), field.getDouble(defaults), num.min(), num.max()));
            } catch (IllegalAccessException e) {
                throw new IllegalStateException(e);
            }
        }
        b.pop();
    }

    /** The name of a choice in the language of the player. */
    private static Component choice(String option, Enum<?> value) {
        return Component.translatable(HealthMod.ID + ".configuration." + option + "." + value.name().toLowerCase(Locale.ROOT));
    }

    static void onLoad(ModConfigEvent.Loading event) {
        read(event);
    }

    /** Also when the settings screen is closed or the file is saved while the world is open. */
    static void onReload(ModConfigEvent.Reloading event) {
        read(event);
    }

    /** The rules take their numbers from a plain object. It is replaced as a whole, so no second sees half of a change. */
    private static void read(ModConfigEvent event) {
        if (event.getConfig().getSpec() != SERVER_SPEC) {
            return;
        }
        Tuning tuning = new Tuning();
        try {
            for (Map.Entry<Field, DoubleValue> number : NUMBERS.entrySet()) {
                number.getKey().setDouble(tuning, number.getValue().get());
            }
        } catch (IllegalAccessException e) {
            throw new IllegalStateException(e);
        }
        tuning.hypothermia = HYPOTHERMIA.get();
        tuning.heatIllness = HEAT_ILLNESS.get();
        tuning.commonCold = COMMON_COLD.get();
        tuning.foodPoisoning = FOOD_POISONING.get();
        tuning.concussion = CONCUSSION.get();
        Tuning.active = tuning.with(DIFFICULTY.get().rules);
    }
}
