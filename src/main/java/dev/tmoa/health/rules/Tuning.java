package dev.tmoa.health.rules;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Every number of the mod with its default. The server config is built from these fields, and the simulator uses them
 * directly, so there is only one place to change a value.
 * <p>
 * The name of a field is its key in the config of every existing world, so it must not change. The text is the comment in
 * the file and the English tooltip on the settings screen; check.py compares them. Times are in seconds and shares are from
 * 0 to 1 unless the text says something else.
 */
public final class Tuning {
    /** The sections of the config. The text is the comment above them. */
    public enum Group {
        HITS("hits", "How a hit becomes a wound."),
        BLEEDING("bleeding", "How fast wounds bleed, and what stops the blood or gives it back."),
        HEALING("healing", "How long treated wounds take to heal. A day has 1200 seconds."),
        INFECTION("infection", "How wounds get dirty and infected, and what helps against it."),
        EFFECTS("effects", "What wounds and pain do to walking, fighting and mining."),
        TEMPERATURE("temperature", "What cold does to a body, apart from hypothermia."),
        ILLNESS("illness", "How illnesses come, how long they last and when they kill."),
        TREATMENT("treatment", "How long a treatment takes and what interrupts it.");

        public final String key, text;

        Group(String key, String text) {
            this.key = key;
            this.text = text;
        }
    }

    /** A number that a player can set, with its limits. */
    @Retention(RetentionPolicy.RUNTIME)
    @Target(ElementType.FIELD)
    public @interface Num {
        Group group();

        String text();

        double min() default 0;

        double max() default 1;
    }

    public enum Difficulty { EASY, NORMAL, HARD }

    /** The longest time in seconds, about eleven days. */
    private static final double LONG = 1_000_000;

    /** What the current world uses. Replaced as a whole, never changed, so a tick on another thread sees one or the other. */
    public static volatile Tuning active = new Tuning();

    // Illnesses that can be switched off. They stand at the top of the config and not in a group.
    public boolean hypothermia = true, heatIllness = true, commonCold = true, foodPoisoning = true, concussion = true;

    // How a hit becomes a wound.
    @Num(group = Group.HITS, max = 100,
            text = "Damage in half hearts below which a hit gives a scratch or bruise at worst.")
    public double smallHit = 2;
    @Num(group = Group.HITS,
            text = "While more than this share of health is left after the hit, a laceration is the worst wound.")
    public double heavyCondition = 0.65;
    @Num(group = Group.HITS, max = 100,
            text = "This many hits in a row never give a bite, deep wound, gunshot wound, fracture or lodged object.")
    public double hitsBeforeHeavy = 2;
    @Num(group = Group.HITS, max = 1000,
            text = "A single hit of this damage ignores hitsBeforeHeavy. heavyCondition still counts.")
    public double bigHit = 7;
    @Num(group = Group.HITS, max = LONG,
            text = "Seconds without a hit until the hits in a row are forgotten.")
    public double hitMemorySeconds = 45;
    @Num(group = Group.HITS, max = LONG,
            text = "Seconds after a heavy wound in which no second one can come.")
    public double heavyCooldownSeconds = 120;
    @Num(group = Group.HITS,
            text = "Chance that a hit leaves a wound at all, before its damage counts.")
    public double woundChance = 0.3;
    @Num(group = Group.HITS,
            text = "Added to the chance of a wound per point of damage.")
    public double woundChancePerDamage = 0.13;
    @Num(group = Group.HITS,
            text = "Chance per armour point of the piece over the hit part to stop the wound.")
    public double armourBlockPerPoint = 0.08;
    @Num(group = Group.HITS,
            text = "Highest chance of armour to stop a wound.")
    public double armourBlockMax = 0.8;
    @Num(group = Group.HITS, min = 1, max = 10,
            text = "Most wounds one body part can have.")
    public double woundsPerPart = 4;
    @Num(group = Group.HITS, max = 1000,
            text = "Fire or frost damage a part of the body must take, close together, before it is burned or "
                    + "frostbitten.")
    public double burnDose = 3;

    // How fast wounds bleed, and what stops the blood or gives it back.
    @Num(group = Group.BLEEDING, min = 1, max = LONG,
            text = "Seconds until an untreated laceration kills a player with full health.")
    public double lacerationSeconds = 600;
    @Num(group = Group.BLEEDING, min = 1, max = LONG,
            text = "Seconds until an untreated bite kills a player with full health.")
    public double biteSeconds = 420;
    @Num(group = Group.BLEEDING, min = 1, max = LONG,
            text = "Seconds until an untreated wound with a lodged object kills a player with full health.")
    public double embeddedSeconds = 480;
    @Num(group = Group.BLEEDING, min = 1, max = LONG,
            text = "Seconds until an untreated deep wound or gunshot wound kills a player with full health.")
    public double heavySeconds = 240;
    @Num(group = Group.BLEEDING, min = 1, max = LONG,
            text = "Several wounds together never kill faster than this many seconds.")
    public double fastestSeconds = 60;
    @Num(group = Group.BLEEDING, min = 1, max = 100,
            text = "Heavy wounds of the neck bleed this many times faster. Light ones by the square root of it.")
    public double neckFactor = 4;
    @Num(group = Group.BLEEDING, min = 1, max = 100,
            text = "Heavy wounds of the groin bleed this many times faster. Light ones by the square root of it.")
    public double groinFactor = 2;
    @Num(group = Group.BLEEDING,
            text = "Share of the bleeding of a heavy wound that passes a rag.")
    public double ragLeak = 0.4;
    @Num(group = Group.BLEEDING,
            text = "Share of the bleeding of a heavy wound that passes a bandage.")
    public double bandageLeak = 0.3;
    @Num(group = Group.BLEEDING,
            text = "Share of the bleeding of a heavy wound that passes a sterile bandage.")
    public double sterileLeak = 0.25;
    @Num(group = Group.BLEEDING,
            text = "Share of the bleeding that passes a tourniquet.")
    public double tourniquetLeak = 0.08;
    @Num(group = Group.BLEEDING,
            text = "Share of the bleeding of the worst wound left while the player crouches still with an empty main "
                    + "hand.")
    public double pressureLeak = 0.5;
    @Num(group = Group.BLEEDING, max = 10,
            text = "Added share of bleeding at the highest body heat.")
    public double heatBleeding = 0.4;
    @Num(group = Group.BLEEDING, min = 1, max = LONG,
            text = "Seconds of good food in which the body replaces all of its blood.")
    public double bloodSeconds = 1800;
    @Num(group = Group.BLEEDING,
            text = "Share of all blood that saline gives back.")
    public double salineBlood = 0.25;
    @Num(group = Group.BLEEDING,
            text = "Share of all blood in a blood bag, given or taken.")
    public double bagBlood = 0.4;
    @Num(group = Group.BLEEDING, max = LONG,
            text = "Seconds a tourniquet may stay on before it harms the limb.")
    public double tourniquetSeconds = 300;

    // How long treated wounds take to heal. A day has 1200 seconds.
    @Num(group = Group.HEALING, min = 1, max = LONG,
            text = "Seconds until a scratch is healed when it is well treated.")
    public double scratchHeal = 300;
    @Num(group = Group.HEALING, min = 1, max = LONG,
            text = "Seconds until a bruise is healed when it is well treated.")
    public double bruiseHeal = 480;
    @Num(group = Group.HEALING, min = 1, max = LONG,
            text = "Seconds until a laceration is healed when it is well treated.")
    public double lacerationHeal = 1200;
    @Num(group = Group.HEALING, min = 1, max = LONG,
            text = "Seconds until a bite is healed when it is well treated.")
    public double biteHeal = 1800;
    @Num(group = Group.HEALING, min = 1, max = LONG,
            text = "Seconds until a deep wound is healed when it is well treated.")
    public double deepHeal = 3000;
    @Num(group = Group.HEALING, min = 1, max = LONG,
            text = "Seconds until a gunshot wound is healed when it is well treated.")
    public double gunshotHeal = 3600;
    @Num(group = Group.HEALING, min = 1, max = LONG,
            text = "Seconds until a burn is healed when it is well treated.")
    public double burnHeal = 2400;
    @Num(group = Group.HEALING, min = 1, max = LONG,
            text = "Seconds until a sprain is healed when it is well treated.")
    public double sprainHeal = 1200;
    @Num(group = Group.HEALING, min = 1, max = LONG,
            text = "Seconds until a fracture is healed when it is well treated.")
    public double fractureHeal = 6000;
    @Num(group = Group.HEALING, min = 1, max = LONG,
            text = "Seconds until frostbite is healed when it is well treated.")
    public double frostbiteHeal = 1800;
    @Num(group = Group.HEALING, max = 10,
            text = "Healing speed with at least 8 full drumsticks.")
    public double fedHealing = 1.25;
    @Num(group = Group.HEALING, max = 10,
            text = "Healing speed with less than 3 full drumsticks.")
    public double hungryHealing = 0.5;
    @Num(group = Group.HEALING, max = LONG,
            text = "Seconds of healing that a night of sleep adds.")
    public double sleepSeconds = 600;

    // How wounds get dirty and infected, and what helps against it.
    @Num(group = Group.INFECTION, min = 1, max = LONG,
            text = "Seconds from a clean start to blood poisoning in the dirtiest wound.")
    public double infectionSeconds = 4000;
    @Num(group = Group.INFECTION,
            text = "Wounds with less dirt than this do not become infected.")
    public double harmlessDirt = 0.3;
    @Num(group = Group.INFECTION, min = 1, max = LONG,
            text = "Seconds in which an open wound without a dressing becomes filthy.")
    public double openDirtSeconds = 1800;
    @Num(group = Group.INFECTION,
            text = "Dirt that a rag brings into the wound.")
    public double ragDirt = 0.15;
    @Num(group = Group.INFECTION, min = 1, max = LONG,
            text = "Seconds until a rag is filthy. It should be changed after half of that.")
    public double ragSeconds = 900;
    @Num(group = Group.INFECTION, min = 1, max = LONG,
            text = "Seconds until a bandage is filthy. It should be changed after half of that.")
    public double bandageSeconds = 1800;
    @Num(group = Group.INFECTION, min = 1, max = LONG,
            text = "Seconds until a sterile bandage is filthy. It should be changed after half of that.")
    public double sterileSeconds = 3600;
    @Num(group = Group.INFECTION, min = 1, max = 100,
            text = "Water makes wounds and dressings dirty this many times faster.")
    public double waterFactor = 5;
    @Num(group = Group.INFECTION, max = LONG,
            text = "Seconds that antiseptic keeps new dirt out.")
    public double antisepticSeconds = 1200;
    @Num(group = Group.INFECTION,
            text = "Dirt that one alcohol wipe takes out of a wound. A fresh laceration has 0.35, a deep wound 0.5, a "
                    + "bite 0.7.")
    public double wipeDirt = 0.35;
    @Num(group = Group.INFECTION, max = LONG,
            text = "Seconds that an alcohol wipe keeps new dirt out of a wound that is clean after it.")
    public double wipeSeconds = 300;
    @Num(group = Group.INFECTION, min = 1, max = LONG,
            text = "Seconds that one dose of antibiotics works.")
    public double antibioticSeconds = 1200;
    @Num(group = Group.INFECTION,
            text = "Infection that one dose of antibiotics removes from every wound. 1 is blood poisoning.")
    public double antibioticPower = 0.7;
    @Num(group = Group.INFECTION, min = 1, max = LONG,
            text = "Seconds until blood poisoning kills a player with full health.")
    public double poisoningSeconds = 3600;
    @Num(group = Group.INFECTION,
            text = "Worst infection of a laceration, burn or frostbite. 0.75 is fever and 1 blood poisoning, which "
                    + "kills. A starving player, with less than 3 full drumsticks, has no such limit. Always 1 on HARD.")
    public double lightInfectionMax = 0.95;
    @Num(group = Group.INFECTION, max = 0.9,
            text = "Speed, damage and mining lost to a fever that nobody treats, from an infection of 0.9 on. Always 0 "
                    + "on HARD.")
    public double longFeverLoss = 0.15;

    // What wounds and pain do to walking, fighting and mining.
    @Num(group = Group.EFFECTS, max = 0.9,
            text = "Most movement speed lost to leg and foot wounds.")
    public double legSlow = 0.4;
    @Num(group = Group.EFFECTS, max = 0.9,
            text = "Most melee damage lost to arm and hand wounds.")
    public double armWeak = 0.4;
    @Num(group = Group.EFFECTS, max = 0.9,
            text = "Most mining speed lost to arm and hand wounds.")
    public double armMining = 0.5;
    @Num(group = Group.EFFECTS, max = 0.9,
            text = "Share of speed, damage and mining lost to the worst pain.")
    public double painLoss = 0.12;
    @Num(group = Group.EFFECTS, min = 1, max = 3600,
            text = "Seconds of sprinting with the worst chest wound.")
    public double chestSprintSeconds = 6;
    @Num(group = Group.EFFECTS, min = 1, max = 3600,
            text = "Seconds of sprinting with a light chest wound.")
    public double chestSprintLightSeconds = 40;
    @Num(group = Group.EFFECTS, max = 0.9,
            text = "Movement speed lost while out of breath.")
    public double breathlessSlow = 0.25;
    @Num(group = Group.EFFECTS,
            text = "Share of the pain left while painkillers work.")
    public double painkillerLeft = 0.3;
    @Num(group = Group.EFFECTS, max = LONG,
            text = "Seconds that painkillers work.")
    public double painkillerSeconds = 600;

    // What cold does to a body, apart from hypothermia.
    @Num(group = Group.TEMPERATURE,
            text = "Body cold, 0 to 1, from which bare hands and feet can get frostbite.")
    public double frostbiteCold = 0.65;
    @Num(group = Group.TEMPERATURE,
            text = "Chance per minute of frostbite at the greatest cold.")
    public double frostbiteChance = 0.25;
    @Num(group = Group.TEMPERATURE,
            text = "Healing speed lost at the greatest cold.")
    public double coldHealing = 0.6;
    @Num(group = Group.TEMPERATURE,
            text = "Most body heat that a heat pack gives or a cooling cloth takes. The whole way from comfortable to "
                    + "freezing is 1.")
    public double treatmentHeat = 0.3;

    // How illnesses come, how long they last and when they kill.
    @Num(group = Group.ILLNESS, max = 0.99,
            text = "Body cold, 0 to 1, from which hypothermia comes closer. Below it goes back.")
    public double coldFrom = 0.55;
    @Num(group = Group.ILLNESS, min = 1, max = LONG,
            text = "Seconds of the greatest cold until hypothermia is at its worst. Shivering begins after a fifth of "
                    + "it, clumsy hands after half, and life is in danger after four fifths. Wet clothes shorten it.")
    public double hypothermiaSeconds = 600;
    @Num(group = Group.ILLNESS, min = 1, max = LONG,
            text = "Seconds until severe hypothermia kills a player with full health who stays in the cold.")
    public double hypothermiaDeathSeconds = 600;
    @Num(group = Group.ILLNESS, max = 0.99,
            text = "Body heat, 0 to 1, from which heat exhaustion comes closer. Below it goes back.")
    public double heatFrom = 0.55;
    @Num(group = Group.ILLNESS, min = 1, max = LONG,
            text = "Seconds of the greatest heat until heat stroke is at its worst. Exhaustion begins after a third of "
                    + "it, stroke after four fifths.")
    public double heatSeconds = 600;
    @Num(group = Group.ILLNESS, min = 1, max = LONG,
            text = "Seconds until heat stroke kills a player with full health who stays in the heat.")
    public double heatDeathSeconds = 600;
    @Num(group = Group.ILLNESS, min = 1, max = LONG,
            text = "Seconds in which a warm place ends the worst hypothermia, or a cool place the worst heat stroke.")
    public double recoverySeconds = 400;
    @Num(group = Group.ILLNESS, min = 1, max = LONG,
            text = "Seconds of being wet and cold at the same time that give a cold.")
    public double catchColdSeconds = 480;
    @Num(group = Group.ILLNESS, min = 1, max = LONG,
            text = "Seconds a cold lasts. Warm and fed it is a third shorter, cold or hungry twice as long. A day has "
                    + "1200 seconds.")
    public double coldSeconds = 3000;
    @Num(group = Group.ILLNESS, min = 1, max = LONG,
            text = "Seconds with a cold, freezing and starving at the same time, that turn it into pneumonia.")
    public double pneumoniaSeconds = 1200;
    @Num(group = Group.ILLNESS, min = 1, max = LONG,
            text = "Seconds until pneumonia kills a starving player with full health. It never kills a fed one.")
    public double pneumoniaDeathSeconds = 3600;
    @Num(group = Group.ILLNESS, max = 64,
            text = "Blocks from which monsters hear a cough and come to look. A sneeze reaches two thirds as far, and a "
                    + "wall halves it. 0: they never hear it.")
    public double coughRange = 12;
    @Num(group = Group.ILLNESS, max = LONG,
            text = "Seconds a food poisoning lasts. Rest or good food make it a third shorter.")
    public double foodPoisoningSeconds = 480;
    @Num(group = Group.ILLNESS, min = 1, max = LONG,
            text = "Seconds until spoiled food is forgotten. Three meals of it close together make ill.")
    public double foodMemorySeconds = 1200;
    @Num(group = Group.ILLNESS, max = LONG,
            text = "Seconds a concussion lasts, a little more after a very hard blow.")
    public double concussionSeconds = 75;

    // How long a treatment takes and what interrupts it.
    @Num(group = Group.TREATMENT, min = 0.1, max = 10,
            text = "All treatment times are multiplied by this.")
    public double treatmentTime = 1;
    @Num(group = Group.TREATMENT, max = 100,
            text = "Blocks a player may drift during a treatment before it is interrupted.")
    public double treatmentDrift = 0.6;

    /** One switch for the whole mod. Normal leaves the numbers as they are. Changes and returns this object. */
    public Tuning with(Difficulty difficulty) {
        DifficultyRules.apply(this, difficulty);
        return this;
    }

    double healSeconds(WoundType type) {
        return switch (type) {
            case SCRATCH -> scratchHeal;
            case BRUISE -> bruiseHeal;
            case LACERATION, EMBEDDED -> lacerationHeal;
            case BITE -> biteHeal;
            case DEEP -> deepHeal;
            case GUNSHOT -> gunshotHeal;
            case BURN -> burnHeal;
            case SPRAIN -> sprainHeal;
            case FRACTURE -> fractureHeal;
            case FROSTBITE -> frostbiteHeal;
        };
    }

    double bleedSeconds(WoundType type) {
        return switch (type) {
            case LACERATION -> lacerationSeconds;
            case BITE -> biteSeconds;
            case EMBEDDED -> embeddedSeconds;
            case DEEP, GUNSHOT -> heavySeconds;
            default -> Double.POSITIVE_INFINITY;
        };
    }

    double dressingSeconds(Dressing dressing) {
        return dressing == Dressing.RAG ? ragSeconds : dressing == Dressing.BANDAGE ? bandageSeconds : sterileSeconds;
    }

    double leak(Dressing dressing) {
        return dressing == Dressing.RAG ? ragLeak : dressing == Dressing.BANDAGE ? bandageLeak : sterileLeak;
    }
}
