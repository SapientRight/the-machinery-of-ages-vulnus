package dev.tmoa.health.rules;

/** Everything that can be done to a body. The names are also the names of the medical items, where there is one. */
public enum Treatment {
    RAG("rag", 4, true),
    BANDAGE("bandage", 4, true),
    STERILE_BANDAGE("sterile_bandage", 4, true),
    FIRST_AID_KIT("first_aid_kit", 6, true),
    TOURNIQUET("tourniquet", 3, false),
    TWEEZERS("tweezers", 6, true),
    SUTURE_KIT("suture_kit", 8, true),
    ANTISEPTIC("antiseptic", 3, true),
    ALCOHOL_WIPE("alcohol_wipe", 2, true),
    COOLING_CLOTH("cooling_cloth", 4, true),
    BURN_SALVE("burn_salve", 3, true),
    SPLINT("splint", 6, true),
    HEAT_PACK("heat_pack", 4, true),
    PAINKILLERS("painkillers", 2, false),
    ANTIBIOTICS("antibiotics", 2, false),
    SALINE("saline", 8, false),
    BLOOD_BAG("blood_bag", 10, false),
    EMPTY_BLOOD_BAG("empty_blood_bag", 10, false),
    REMOVE_DRESSING("remove_dressing", 2, true),
    REMOVE_TOURNIQUET("remove_tourniquet", 2, false),
    SURGICAL_STITCH("surgical_stitch", 8, true),
    REMOVE_STITCHES("remove_stitches", 6, true);

    public static final Treatment[] ALL = values();

    /** What is left over and goes back to the person who gave the treatment. */
    public enum Leftover { NONE, DIRTY_RAG, DIRTY_BANDAGE, TOURNIQUET, FILLED_BAG }

    public final String id;
    public final int seconds;
    /** Needs one certain wound. The others work on the limb or the whole body. */
    public final boolean onWound;

    Treatment(String id, int seconds, boolean onWound) {
        this.id = id;
        this.seconds = seconds;
        this.onWound = onWound;
    }

    public static Treatment byId(String id) {
        for (Treatment treatment : ALL) {
            if (treatment.id.equals(id)) {
                return treatment;
            }
        }
        return null;
    }

    public Treatment tool() {
        return this == SURGICAL_STITCH ? SUTURE_KIT : this == REMOVE_STITCHES ? TWEEZERS : this;
    }

    public boolean needsItem() {
        return this != REMOVE_DRESSING && this != REMOVE_TOURNIQUET;
    }

    public boolean wholeBody() {
        return this == PAINKILLERS || this == ANTIBIOTICS || this == SALINE || this == BLOOD_BAG || this == EMPTY_BLOOD_BAG;
    }

    private Dressing dressing() {
        return this == RAG ? Dressing.RAG : this == BANDAGE ? Dressing.BANDAGE : Dressing.STERILE;
    }

    /** 0 when it does not help, else how urgent it is. Quick use takes the most urgent wound. */
    public double fit(Body body, Part part, Wound w, Tuning t) {
        if (w != null && w.over) {
            if (this == REMOVE_STITCHES) {
                return w.part == part && w.manualStitches ? 0.01 : 0;
            }
            if (this == REMOVE_DRESSING) {
                return w.part == part && w.dressed() ? 0.01 : 0;
            }
            w = null;
        }
        switch (this) {
            case PAINKILLERS -> {
                return body.painkillerSeconds < 60 && body.pain(t) > 0.05 ? 1 : 0;
            }
            case ANTIBIOTICS -> {
                double wounds = body.worstInfection() >= 0.1 ? body.worstInfection() : 0;
                return body.antibioticSeconds < 60 ? Math.max(wounds, body.ill.lungs > 0 ? 0.8 : 0) : 0;
            }
            case SALINE -> {
                double thirst = body.ill.heatStage > 0 ? 0.6 : body.ill.stomach > 0 ? 0.5 : 0;
                return Math.max(thirst, body.bloodLoss >= 0.05 ? body.bloodLoss : 0);
            }
            case HEAT_PACK, COOLING_CLOTH -> {
                // They help a wound, and the whole body against cold and heat.
                boolean warms = this == HEAT_PACK;
                double whole = warms ? body.ill.chillStage > 0 || body.heat <= -0.45 ? 0.3 : 0
                        : body.ill.heatStage > 0 || body.heat >= 0.45 ? 0.3 : 0;
                boolean fits = w != null && w.part == part && !w.cooled && w.type == (warms ? WoundType.FROSTBITE : WoundType.BURN);
                return fits ? Math.max(whole, w.type.pain * (1 - w.heal) + w.infection) : whole;
            }
            case BLOOD_BAG -> {
                return body.bloodLoss >= 0.05 ? body.bloodLoss : 0;
            }
            case EMPTY_BLOOD_BAG -> {
                // Only a healthy person gives blood.
                return body.wounds.isEmpty() && body.bloodLoss < 0.05 && body.ill.none() ? 1 : 0;
            }
            case TOURNIQUET -> {
                if (part.limb() < 0 || body.hasTourniquet(part)) {
                    return 0;
                }
                double sum = 0;
                for (Wound wound : body.wounds) {
                    if (wound.part.limb() == part.limb()) {
                        sum += body.bleeding(wound, t);
                    }
                }
                return sum;
            }
            case REMOVE_TOURNIQUET -> {
                return body.hasTourniquet(part) ? 1 : 0;
            }
            default -> {
            }
        }
        if (w == null || w.part != part) {
            return 0;
        }
        // Reserve space in the bounded body packet without silently discarding old sutures.
        if (this == SUTURE_KIT && body.healed.size() + body.wounds.size() >= 40
                && java.util.stream.Stream.concat(body.healed.stream(), body.wounds.stream())
                        .filter(old -> old.manualStitches).count() >= 40) {
            return 0;
        }
        double bleeding = 1000 * body.bleeding(w, t);
        double worst = w.type.pain * (1 - w.heal) + w.infection;
        return switch (this) {
            case RAG -> dressable(w) && !w.exposed() && (!w.dressed() || w.needsNewDressing()) ? bleeding + worst + 0.01 : 0;
            case BANDAGE, STERILE_BANDAGE -> dressable(w) && canWrap(w) ? bleeding + worst + 0.01 : 0;
            case FIRST_AID_KIT -> dressable(w) && w.type.open() && canWrap(w) ? bleeding + worst + 0.01 : 0;
            case REMOVE_STITCHES -> w.stitched && w.heal < 1 ? 0.01 : 0;
            case TWEEZERS -> w.lodged ? bleeding + worst : 0;
            case SUTURE_KIT, SURGICAL_STITCH -> w.type.bleeding == WoundType.Bleeding.HEAVY && !w.stitched && !w.lodged && w.heal < 0.4
                    ? bleeding + worst : 0;
            case ANTISEPTIC -> w.type.open() && w.cleanSeconds < 60 && (w.dirt > 0.02 || w.infection > 0) ? w.dirt + 2 * w.infection : 0;
            case ALCOHOL_WIPE -> w.type.open() && w.cleanSeconds < 60 && w.dirt > 0.02 ? w.dirt + w.infection : 0;
            case BURN_SALVE -> w.type == WoundType.BURN && !w.salved ? worst : 0;
            case SPLINT -> w.type == WoundType.FRACTURE && !w.splinted && part.limb() >= 0 ? worst : 0;
            case REMOVE_DRESSING -> w.dressed() ? 0.01 : 0;
            default -> 0;
        };
    }

    private static boolean canWrap(Wound w) {
        return !w.dressed() || w.needsNewDressing() || w.exposed();
    }

    private static boolean dressable(Wound w) {
        return w.type != WoundType.BRUISE && w.type != WoundType.FRACTURE;
    }

    /** The wound of the whole body that needs this most, or null. */
    public Wound worst(Body body, Tuning t) {
        Wound worst = null;
        double most = 0;
        // Quick use never reopens a wound. Early removal requires an explicit selection.
        for (Wound wound : this == REMOVE_STITCHES ? body.healed : body.wounds) {
            double fit = fit(body, wound.part, wound, t);
            if (fit > most) {
                most = fit;
                worst = wound;
            }
        }
        return worst;
    }

    public Leftover apply(Body body, Part part, Wound w, Tuning t) {
        switch (this) {
            case RAG, BANDAGE, STERILE_BANDAGE -> {
                Leftover old = undress(w);
                w.dressing = dressing();
                if (w.stitched && this != RAG) {
                    if (this == STERILE_BANDAGE) {
                        // Prevent surface contamination without curing an established infection.
                        w.dirt = Math.min(w.dirt, t.harmlessDirt);
                    }
                }
                if (this == RAG && w.cleanSeconds <= 0 && w.type.open()) {
                    w.dirt = Math.min(1, w.dirt + t.ragDirt);
                }
                return old;
            }
            case FIRST_AID_KIT -> {
                Leftover old = undress(w);
                clean(w, t);
                w.dressing = Dressing.STERILE;
                return old;
            }
            case REMOVE_DRESSING -> {
                if (!w.manualStitches) {
                    body.healed.remove(w);
                }
                return undress(w);
            }
            case TOURNIQUET -> body.tourniquet[part.limb()] = 0;
            case REMOVE_TOURNIQUET -> {
                body.tourniquet[part.limb()] = -1;
                return Leftover.TOURNIQUET;
            }
            case TWEEZERS -> {
                Leftover old = undress(w);
                w.lodged = false;
                if (w.type == WoundType.EMBEDDED) {
                    w.type = WoundType.LACERATION;
                }
                hurt(body, 0.2);
                return old;
            }
            case REMOVE_STITCHES -> {
                if (w.over) {
                    body.healed.remove(w);
                } else {
                    w.heal = 0;
                }
                w.manualStitches = w.stitched = false;
                return undress(w);
            }
            case SUTURE_KIT, SURGICAL_STITCH -> {
                w.manualStitches = this == SUTURE_KIT;
                Leftover old = undress(w);
                w.stitched = true;
                // The normal pain calculation applies any active painkiller.
                body.ache = Math.min(0.5, body.ache + 0.4);
                return old;
            }
            case ANTISEPTIC -> {
                clean(w, t);
                hurt(body, 0.06);
            }
            case ALCOHOL_WIPE -> {
                // It takes only so much dirt, and protects only a wound that is clean then. An infection stays.
                w.dirt = Math.max(0, w.dirt - t.wipeDirt);
                if (w.dirt <= 0.1) {
                    w.cleanSeconds = Math.max(w.cleanSeconds, t.wipeSeconds);
                }
                hurt(body, 0.04);
            }
            case COOLING_CLOTH, HEAT_PACK -> {
                if (w != null && !w.over && w.type == (this == HEAT_PACK ? WoundType.FROSTBITE : WoundType.BURN)) {
                    w.cooled = true;
                }
                if (this == HEAT_PACK) {
                    body.ill.warm(0.25);
                } else {
                    body.ill.cool(0.25);
                }
            }
            case BURN_SALVE -> w.salved = true;
            case SPLINT -> w.splinted = true;
            case PAINKILLERS -> body.painkillerSeconds = t.painkillerSeconds;
            case ANTIBIOTICS -> body.antibioticSeconds = t.antibioticSeconds;
            case SALINE -> {
                body.bloodLoss = Math.max(0, body.bloodLoss - t.salineBlood);
                body.ill.cool(0.35);
                body.ill.stomach /= 2;
            }
            case BLOOD_BAG -> body.bloodLoss = Math.max(0, body.bloodLoss - t.bagBlood);
            case EMPTY_BLOOD_BAG -> {
                body.bloodLoss = Math.min(1, body.bloodLoss + t.bagBlood);
                return Leftover.FILLED_BAG;
            }
        }
        return Leftover.NONE;
    }

    /** Share of full health a treatment gives back at once. Negative for giving blood. */
    public double health(Body body, Tuning t) {
        return switch (this) {
            case SALINE -> Math.min(body.bloodLoss, t.salineBlood);
            case BLOOD_BAG -> Math.min(body.bloodLoss, t.bagBlood);
            case EMPTY_BLOOD_BAG -> -t.bagBlood;
            default -> 0;
        };
    }

    /** Change of the body heat. It never goes past comfortable. */
    public double heat(Body body, Tuning t) {
        return switch (this) {
            case HEAT_PACK -> Math.max(0, Math.min(t.treatmentHeat, -body.heat));
            case COOLING_CLOTH -> -Math.max(0, Math.min(t.treatmentHeat, body.heat));
            default -> 0;
        };
    }

    private static void hurt(Body body, double pain) {
        if (body.painkillerSeconds <= 0) {
            body.ache = Math.min(0.5, body.ache + pain);
        }
    }

    private static void clean(Wound w, Tuning t) {
        w.dirt = 0;
        w.cleanSeconds = t.antisepticSeconds;
        w.infection = Math.max(0, w.infection - 0.1);
    }

    private static Leftover undress(Wound w) {
        Dressing old = w.dressing;
        w.dressing = Dressing.NONE;
        w.dressingDirt = 0;
        return old == Dressing.NONE ? Leftover.NONE : old == Dressing.RAG ? Leftover.DIRTY_RAG : Leftover.DIRTY_BANDAGE;
    }
}
