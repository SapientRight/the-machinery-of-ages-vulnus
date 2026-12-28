package dev.tmoa.health.rules;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;

import java.util.ArrayList;
import java.util.List;
import java.util.function.DoubleSupplier;

/**
 * Which wounds a kind of damage makes. Read from data/&lt;namespace&gt;/tmoa_health/profile/*.json, so any mod or data pack can
 * add its own damage types. Names of things that are not installed never match and do no harm.
 *
 * @param damageTypes damage types or #tags; empty matches all
 * @param attackers   entity types or #tags of the entity that touched the player; empty matches all
 * @param weapons     items or #tags the attacker used; empty matches all
 * @param weights     how often each wound comes, by {@link WoundType#ordinal()}
 * @param lodged      chance that a gunshot leaves the bullet inside
 * @param chance      multiplies the chance of a wound
 * @param dose        BURN or FROSTBITE for damage that must add up before it leaves a wound, else null
 * @param ignore      this damage never makes a wound
 * @param interrupts  this damage stops a treatment. Without a word in the file: only damage that can wound, and no frost
 */
public record Profile(String id, int priority, List<String> damageTypes, List<String> attackers, List<String> weapons, Aim aim,
                      double[] weights, double lodged, double chance, WoundType dose, boolean ignore, boolean interrupts) {
    /** Where the hit lands. PROJECTILE uses the height of the thing that hit. */
    public enum Aim { ATTACK, PROJECTILE, FALL, FEET, HANDS, BODY, ABOVE }

    public static Profile read(String id, JsonObject json) {
        boolean ignore = json.has("ignore") && json.get("ignore").getAsBoolean();
        double[] weights = new double[WoundType.ALL.length];
        double sum = 0;
        if (json.has("wounds")) {
            for (var entry : json.getAsJsonObject("wounds").entrySet()) {
                WoundType type = WoundType.byId(entry.getKey());
                if (type == null) {
                    throw new JsonParseException("Unknown wound " + entry.getKey());
                }
                double weight = entry.getValue().getAsDouble();
                if (!(weight >= 0)) {
                    throw new JsonParseException("Negative weight for " + entry.getKey());
                }
                sum += weights[type.ordinal()] = weight;
            }
        }
        if (sum <= 0 && !ignore) {
            throw new JsonParseException("A profile needs wounds or \"ignore\": true");
        }
        WoundType dose = json.has("dose") ? WoundType.byId(json.get("dose").getAsString()) : null;
        if (json.has("dose") && dose != WoundType.BURN && dose != WoundType.FROSTBITE) {
            throw new JsonParseException("dose must be burn or frostbite");
        }
        Aim aim = json.has("aim") ? Aim.valueOf(json.get("aim").getAsString().toUpperCase(java.util.Locale.ROOT)) : Aim.ATTACK;
        return new Profile(id, json.has("priority") ? json.get("priority").getAsInt() : 0, names(json, "damage_types"),
                names(json, "attackers"), names(json, "weapons"), aim, weights, json.has("lodged") ? json.get("lodged").getAsDouble() : 0,
                json.has("chance") ? json.get("chance").getAsDouble() : 1, dose, ignore,
                json.has("interrupts") ? json.get("interrupts").getAsBoolean() : !ignore && dose != WoundType.FROSTBITE);
    }

    private static List<String> names(JsonObject json, String key) {
        List<String> names = new ArrayList<>();
        if (json.has(key)) {
            for (JsonElement name : (JsonArray) json.get(key)) {
                names.add(name.getAsString());
            }
        }
        return List.copyOf(names);
    }

    WoundType roll(DoubleSupplier random) {
        double sum = 0;
        for (double weight : weights) {
            sum += weight;
        }
        double at = random.getAsDouble() * sum;
        for (WoundType type : WoundType.ALL) {
            at -= weights[type.ordinal()];
            if (at < 0) {
                return type;
            }
        }
        return WoundType.BRUISE;
    }

    /** @param height where a projectile hit, from 0 at the feet to 1 at the top of the head */
    public Part part(DoubleSupplier random, double height) {
        boolean left = random.getAsDouble() < 0.5;
        double roll = random.getAsDouble();
        switch (aim) {
            case FALL -> {
                return roll < 0.5 ? left ? Part.LEFT_LEG : Part.RIGHT_LEG : roll < 0.88 ? left ? Part.LEFT_FOOT : Part.RIGHT_FOOT
                        : left ? Part.LEFT_ARM : Part.RIGHT_ARM;
            }
            case FEET -> {
                return roll < 0.75 ? left ? Part.LEFT_FOOT : Part.RIGHT_FOOT : left ? Part.LEFT_LEG : Part.RIGHT_LEG;
            }
            case HANDS -> {
                return roll < 0.8 ? left ? Part.LEFT_HAND : Part.RIGHT_HAND : left ? Part.LEFT_ARM : Part.RIGHT_ARM;
            }
            case ABOVE -> {
                return roll < 0.45 ? Part.HEAD : roll < 0.75 ? left ? Part.LEFT_ARM : Part.RIGHT_ARM : Part.CHEST;
            }
            case BODY -> {
                return roll < 0.3 ? left ? Part.LEFT_LEG : Part.RIGHT_LEG : roll < 0.6 ? left ? Part.LEFT_ARM : Part.RIGHT_ARM
                        : roll < 0.8 ? Part.CHEST : Part.ABDOMEN;
            }
            case PROJECTILE -> {
                if (height >= 0) {
                    if (height > 0.78) {
                        return roll < 0.95 ? Part.HEAD : Part.NECK;
                    }
                    if (height > 0.42) {
                        return roll < 0.3 ? left ? Part.LEFT_ARM : Part.RIGHT_ARM : roll < 0.36 ? left ? Part.LEFT_HAND : Part.RIGHT_HAND
                                : height > 0.6 ? Part.CHEST : Part.ABDOMEN;
                    }
                    if (height > 0.12) {
                        return height > 0.36 && roll < 0.12 ? Part.GROIN : left ? Part.LEFT_LEG : Part.RIGHT_LEG;
                    }
                    return left ? Part.LEFT_FOOT : Part.RIGHT_FOOT;
                }
            }
            default -> {
            }
        }
        double sum = 0;
        for (Part part : Part.ALL) {
            sum += part.attackWeight;
        }
        double at = roll * sum;
        for (Part part : Part.ALL) {
            at -= part.attackWeight;
            if (at < 0) {
                return part;
            }
        }
        return Part.CHEST;
    }
}
