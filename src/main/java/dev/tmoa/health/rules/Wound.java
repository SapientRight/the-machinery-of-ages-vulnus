package dev.tmoa.health.rules;

/** One wound. Shares run from 0 to 1 and times are in seconds. */
public final class Wound {
    public int id;
    public Part part;
    public WoundType type;
    /** 1 is healed. */
    public double heal;
    /** Dirt feeds the infection. */
    public double dirt;
    public double infection;
    public Dressing dressing = Dressing.NONE;
    /** 1 is filthy. From one half on it should be changed. */
    public double dressingDirt;
    /** Antiseptic keeps new dirt out for this long. */
    public double cleanSeconds;
    public boolean stitched, manualStitches, lodged, splinted, cooled, salved;
    /** The wound is gone and only a dressing or thread remains. Such an entry is in {@link Body#healed}, never among the wounds. */
    public boolean over;

    public Wound(Part part, WoundType type) {
        this.part = part;
        this.type = type;
        this.dirt = type.dirt;
        this.lodged = type == WoundType.EMBEDDED;
    }

    /** What is left of a healed wound: where it was, what it was, and any dressing or thread. */
    void finish() {
        over = true;
        heal = 1;
        dirt = infection = dressingDirt = cleanSeconds = 0;
        stitched = manualStitches;
        lodged = splinted = cooled = salved = false;
    }

    /** Fresh stitches are more vulnerable without a bandage. */
    public boolean exposed() {
        return stitched && heal < 0.4 && (dressing == Dressing.NONE || dressing == Dressing.RAG);
    }

    public boolean dressed() {
        return dressing != Dressing.NONE;
    }

    public boolean needsNewDressing() {
        return dressed() && dressingDirt >= 0.5;
    }

    /** 0 clean, 1 red, 2 swollen, 3 fever, 4 blood poisoning. */
    public int infectionStage() {
        return infection >= 1 ? 4 : infection >= 0.75 ? 3 : infection >= 0.5 ? 2 : infection >= 0.25 ? 1 : 0;
    }
}
