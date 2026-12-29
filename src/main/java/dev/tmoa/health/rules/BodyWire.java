package dev.tmoa.health.rules;

import java.util.Arrays;

/**
 * A body as whole numbers for the network. Shares are rounded to twentieths, so a slow change sends few packets, and the
 * client can ask the same rules as the server.
 */
public final class BodyWire {
    private static final int HEAD = 13, PER_WOUND = 9, OVER = 64, MANUAL = 128;

    private BodyWire() {
    }

    public static int[] encode(Body b, Tuning t) {
        int[] out = new int[HEAD + PER_WOUND * (b.wounds.size() + b.healed.size())];
        out[0] = up(b.bloodLoss);
        out[1] = up(b.ache);
        out[2] = (int) Math.round(b.heat * 10);
        out[3] = b.painkillerSeconds >= 60 ? 1 : b.painkillerSeconds > 0 ? 2 : 0;
        out[4] = b.antibioticSeconds >= 60 ? 1 : b.antibioticSeconds > 0 ? 2 : 0;
        out[5] = b.breath < 0.05 ? 0 : b.breath < 1 ? 1 : 2;
        for (int i = 0; i < 4; i++) {
            double seconds = b.tourniquet[i];
            out[6 + i] = seconds < 0 ? 0 : seconds > t.tourniquetSeconds ? 3 : seconds > t.tourniquetSeconds * 0.7 ? 2 : 1;
        }
        for (Illnesses.Kind kind : Illnesses.Kind.ALL) {
            out[10] |= b.ill.stage(kind) << 2 * kind.ordinal();
        }
        // How far the cold and the heat have gone in, rounded down so that nothing begins too early.
        out[11] = b.ill.chillStage > 0 ? (int) (b.ill.chill * 20 + 1e-9) : 0;
        out[12] = b.ill.heatStage > 0 ? (int) (b.ill.overheat * 20 + 1e-9) : 0;
        int at = HEAD;
        for (Wound w : b.wounds) {
            out[at] = w.id;
            out[at + 1] = w.part.ordinal();
            out[at + 2] = w.type.ordinal();
            out[at + 3] = (int) (w.heal * 20);
            out[at + 4] = up(w.dirt);
            out[at + 5] = (int) (w.infection * 20);
            out[at + 6] = w.dressing.ordinal();
            out[at + 7] = (int) (w.dressingDirt * 10);
            out[at + 8] = (w.stitched ? 1 : 0) | (w.lodged ? 2 : 0) | (w.splinted ? 4 : 0) | (w.cooled ? 8 : 0) | (w.salved ? 16 : 0)
                    | (w.cleanSeconds >= 60 ? 32 : 0) | (w.manualStitches ? MANUAL : 0);
            at += PER_WOUND;
        }
        for (Wound w : b.healed) {
            out[at] = w.id;
            out[at + 1] = w.part.ordinal();
            out[at + 2] = w.type.ordinal();
            out[at + 3] = 20;
            out[at + 6] = w.dressing.ordinal();
            out[at + 8] = OVER | (w.manualStitches ? MANUAL : 0);
            at += PER_WOUND;
        }
        return out;
    }

    public static Body decode(int[] in, Tuning t) {
        Body b = new Body();
        if (in.length < HEAD) {
            return b;
        }
        b.bloodLoss = in[0] / 20.0;
        b.ache = in[1] / 20.0;
        b.heat = in[2] / 10.0;
        b.painkillerSeconds = in[3] == 1 ? 60 : in[3] == 2 ? 1 : 0;
        b.antibioticSeconds = in[4] == 1 ? 60 : in[4] == 2 ? 1 : 0;
        b.breath = in[5] / 2.0;
        for (int i = 0; i < 4; i++) {
            b.tourniquet[i] = in[6 + i] == 0 ? -1 : in[6 + i] == 1 ? 1 : 
                    in[6 + i] == 2 ? t.tourniquetSeconds * 0.8 : t.tourniquetSeconds + 1;
        }
        for (Illnesses.Kind kind : Illnesses.Kind.ALL) {
            b.ill.set(kind, in[10] >> 2 * kind.ordinal() & 3, t);
        }
        b.ill.chill = in[11] / 20.0;
        b.ill.overheat = in[12] / 20.0;
        for (int at = HEAD; at + PER_WOUND <= in.length; at += PER_WOUND) {
            Wound w = new Wound(pick(Part.ALL, in[at + 1]), pick(WoundType.ALL, in[at + 2]));
            w.id = in[at];
            w.heal = in[at + 3] / 20.0;
            w.dirt = in[at + 4] / 20.0;
            w.infection = in[at + 5] / 20.0;
            w.dressing = pick(Dressing.ALL, in[at + 6]);
            w.dressingDirt = in[at + 7] / 10.0;
            int flags = in[at + 8];
            w.manualStitches = (flags & MANUAL) != 0;
            w.stitched = w.manualStitches || (flags & 1) != 0;
            w.lodged = (flags & 2) != 0;
            w.splinted = (flags & 4) != 0;
            w.cooled = (flags & 8) != 0;
            w.salved = (flags & 16) != 0;
            w.cleanSeconds = (flags & 32) != 0 ? 60 : 0;
            if ((flags & OVER) != 0) {
                b.leave(w);
            } else {
                b.restore(w);
            }
        }
        return b;
    }

    public static boolean same(int[] a, int[] b) {
        return Arrays.equals(a, b);
    }

    private static int up(double share) {
        return (int) Math.ceil(share * 20 - 1e-9);
    }

    private static <E> E pick(E[] all, int index) {
        return all[Math.max(0, Math.min(all.length - 1, index))];
    }
}
