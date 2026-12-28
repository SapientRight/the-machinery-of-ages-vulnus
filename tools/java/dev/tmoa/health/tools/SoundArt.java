package dev.tmoa.health.tools;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * Makes the coughs of the mod out of noise, so that no recording of anybody is needed. A cough is a burst of air behind
 * the closed throat, a rush of noise shaped by the mouth, and a short voiced end. Usage: SoundArt &lt;assets folder&gt;
 */
public final class SoundArt {
    static final int RATE = 22050;

    private SoundArt() {
    }

    public static void main(String[] args) throws IOException {
        Path folder = Files.createDirectories(Path.of(args[0], "sounds"));
        // Start of each burst in seconds, then its strength. Two or three belong to one cough.
        double[][] coughs = {{0, 1, 0.33, 0.7}, {0, 0.85, 0.27, 1}, {0, 1, 0.3, 0.75, 0.56, 0.45}};
        for (int i = 0; i < coughs.length; i++) {
            Files.write(folder.resolve("cough" + (i + 1) + ".ogg"), Vorbis.encode(cough(coughs[i], 40 + i, 1 + 0.05 * (i - 1)), RATE));
        }
    }

    static double[] cough(double[] bursts, long seed, double throat) {
        Random random = new Random(seed);
        double[] out = new double[(int) ((bursts[bursts.length - 2] + 0.36) * RATE)];
        for (int b = 0; b < bursts.length; b += 2) {
            int start = (int) (bursts[b] * RATE), length = (int) (0.32 * RATE);
            double[] source = new double[length];
            double phase = 0, soft = 0;
            for (int i = 0; i < length; i++) {
                double t = (double) i / RATE;
                double burst = Math.min(1, t / 0.003) * Math.exp(-t / 0.022), rush = Math.min(1, t / 0.012) * Math.exp(-t / 0.1);
                double voice = t < 0.05 ? 0 : Math.min(1, (t - 0.05) / 0.03) * Math.exp(-(t - 0.05) / 0.07);
                phase += (165 - 220 * t) * throat * (1 + 0.06 * random.nextGaussian()) / RATE;
                double pulse = Math.pow(1 - phase % 1, 6) - 0.14;
                double air = random.nextGaussian();
                soft += 0.55 * (air - soft);
                source[i] = burst * (0.6 * air + 0.9 * soft) + 1.2 * rush * (0.25 * air + soft) + 1.3 * voice * pulse;
            }
            // An open mouth. The first formant falls a little while the throat closes.
            double[] made = new double[length];
            double[][] mouth = {{680, 150, 1}, {1240, 190, 0.95}, {2550, 300, 0.7}, {3700, 450, 0.4}};
            for (double[] formant : mouth) {
                double one = 0, two = 0, r = Math.exp(-Math.PI * formant[1] / RATE);
                for (int i = 0; i < length; i++) {
                    double f = formant[0] * throat * (1 - 0.18 * i / length),
                            now = source[i] * (1 - r) * 2 + 2 * r * Math.cos(2 * Math.PI * f / RATE) * one - r * r * two;
                    two = one;
                    one = now;
                    made[i] += formant[2] * now;
                }
            }
            for (int i = 0; i < length && start + i < out.length; i++) {
                out[start + i] += bursts[b + 1] * (made[i] + 0.05 * source[i]) * Math.min(1, (length - i) / (0.04 * RATE));
            }
        }
        double most = 0;
        for (double v : out) {
            most = Math.max(most, Math.abs(v));
        }
        for (int i = 0; i < out.length; i++) {
            out[i] *= 0.8 / most;
        }
        return out;
    }

    /**
     * The smallest encoder that writes a correct Ogg Vorbis file: one block size, a flat floor and plain numbers without
     * any squeezing. Fine for sounds shorter than a second.
     */
    static final class Vorbis {
        private static final int BLOCK = 512, HALF = BLOCK / 2, PART = 16;
        /** The smallest step of a number is 2 to the power of this. */
        private static final int STEP = -10;
        private static final int[] BITS = {0, 3, 5, 10};

        private byte[] bytes = new byte[64];
        private int bit;

        private void put(long value, int bits) {
            for (int i = 0; i < bits; i++, bit++) {
                if (bit / 8 == bytes.length) {
                    bytes = java.util.Arrays.copyOf(bytes, 2 * bytes.length);
                }
                bytes[bit / 8] |= (byte) ((value >> i & 1) << bit % 8);
            }
        }

        /** Code words go the other way round. */
        private void word(int value, int bits) {
            for (int i = bits - 1; i >= 0; i--) {
                put(value >> i & 1, 1);
            }
        }

        private void text(String text) {
            for (byte b : text.getBytes(StandardCharsets.US_ASCII)) {
                put(b, 8);
            }
        }

        private byte[] done() {
            return java.util.Arrays.copyOf(bytes, (bit + 7) / 8);
        }

        private static Vorbis header(int type) {
            Vorbis v = new Vorbis();
            v.put(type, 8);
            v.text("vorbis");
            return v;
        }

        private void book(int bits, boolean values) {
            put(0x564342, 24);
            put(1, 16);
            put(1 << bits, 24);
            put(0, 2);
            for (int i = 0; i < 1 << bits; i++) {
                put(bits - 1, 5);
            }
            put(values ? 1 : 0, 4);
            if (values) {
                put(1L << 31 | (long) (788 + STEP) << 21 | 1 << bits - 1, 32);
                put((long) (788 + STEP) << 21 | 1, 32);
                put(bits - 1, 4);
                put(0, 1);
                for (int i = 0; i < 1 << bits; i++) {
                    put(i, bits);
                }
            }
        }

        static byte[] encode(double[] sound, int rate) throws IOException {
            Vorbis id = header(1);
            id.put(0, 32);
            id.put(1, 8);
            id.put(rate, 32);
            id.put(0, 32);
            id.put(0, 32);
            id.put(0, 32);
            id.put(9, 4);
            id.put(9, 4);
            id.put(1, 1);
            Vorbis comment = header(3);
            comment.put(4, 32);
            comment.text("tmoa");
            comment.put(0, 32);
            comment.put(1, 1);
            Vorbis setup = header(5);
            setup.put(3, 8);
            setup.book(2, false);
            for (int i = 1; i < 4; i++) {
                setup.book(BITS[i], true);
            }
            setup.put(0, 6);
            setup.put(0, 16);
            // Floor: a straight line between two points.
            setup.put(0, 6);
            setup.put(1, 16);
            setup.put(0, 5);
            setup.put(0, 2);
            setup.put(8, 4);
            // Residue: parts of 16 numbers in four sizes.
            setup.put(0, 6);
            setup.put(1, 16);
            setup.put(0, 24);
            setup.put(HALF, 24);
            setup.put(PART - 1, 24);
            setup.put(3, 6);
            setup.put(0, 8);
            for (int i = 0; i < 4; i++) {
                setup.put(i == 0 ? 0 : 1, 3);
                setup.put(0, 1);
            }
            for (int i = 1; i < 4; i++) {
                setup.put(i, 8);
            }
            setup.put(0, 6);
            setup.put(0, 16);
            setup.put(0, 4);
            setup.put(0, 24);
            setup.put(0, 6);
            setup.put(0, 1);
            setup.put(0, 32);
            setup.put(0, 8);
            setup.put(1, 1);

            List<byte[]> packets = new ArrayList<>();
            int blocks = (sound.length + HALF - 1) / HALF + 1;
            for (int b = 0; b < blocks; b++) {
                packets.add(block(sound, (b - 1) * HALF));
            }
            ByteArrayOutputStream file = new ByteArrayOutputStream();
            page(file, 0, 2, 0, List.of(id.done()));
            page(file, 1, 0, 0, List.of(comment.done(), setup.done()));
            int number = 2;
            for (int from = 0; from < blocks; from += 40) {
                int to = Math.min(blocks, from + 40);
                boolean last = to == blocks;
                page(file, number++, last ? 4 : 0, last ? sound.length : (long) (to - 1) * HALF, packets.subList(from, to));
            }
            return file.toByteArray();
        }

        private static byte[] block(double[] sound, int start) {
            Vorbis v = new Vorbis();
            v.put(0, 1);
            v.put(1, 1);
            v.put(255, 8);
            v.put(255, 8);
            int[] numbers = new int[HALF];
            for (int k = 0; k < HALF; k++) {
                double sum = 0;
                for (int i = 0; i < BLOCK; i++) {
                    int at = start + i;
                    if (at >= 0 && at < sound.length) {
                        double s = Math.sin((i + 0.5) / BLOCK * Math.PI);
                        sum += sound[at] * Math.sin(Math.PI / 2 * s * s)
                                * Math.cos(2 * Math.PI / BLOCK * (i + 0.5 + BLOCK / 4.0) * (k + 0.5));
                    }
                }
                numbers[k] = (int) Math.round(sum * 4 / BLOCK / Math.pow(2, STEP));
            }
            for (int part = 0; part < HALF; part += PART) {
                int most = 0;
                for (int i = part; i < part + PART; i++) {
                    most = Math.max(most, Math.abs(numbers[i]));
                }
                int size = most == 0 ? 0 : most <= 3 ? 1 : most <= 15 ? 2 : 3;
                if (most > 511) {
                    throw new IllegalStateException("too loud for the numbers: " + most);
                }
                v.word(size, 2);
                for (int i = part; i < part + PART && size > 0; i++) {
                    v.word(numbers[i] + (1 << BITS[size] - 1), BITS[size]);
                }
            }
            return v.done();
        }

        private static void page(ByteArrayOutputStream file, int number, int kind, long position, List<byte[]> packets) throws IOException {
            ByteArrayOutputStream lengths = new ByteArrayOutputStream(), body = new ByteArrayOutputStream();
            for (byte[] packet : packets) {
                for (int left = packet.length; left >= 0; left -= 255) {
                    lengths.write(Math.min(255, left));
                }
                body.write(packet);
            }
            if (lengths.size() > 255) {
                throw new IllegalStateException("page too long");
            }
            Vorbis head = new Vorbis();
            head.text("OggS");
            head.put(0, 8);
            head.put(kind, 8);
            head.put(position, 64);
            head.put(0x746D6F61, 32);
            head.put(number, 32);
            head.put(0, 32);
            head.put(lengths.size(), 8);
            ByteArrayOutputStream all = new ByteArrayOutputStream();
            all.write(head.done());
            all.write(lengths.toByteArray());
            all.write(body.toByteArray());
            byte[] page = all.toByteArray();
            int crc = 0;
            for (byte b : page) {
                crc ^= b << 24;
                for (int i = 0; i < 8; i++) {
                    crc = crc < 0 ? crc << 1 ^ 0x04C11DB7 : crc << 1;
                }
            }
            for (int i = 0; i < 4; i++) {
                page[22 + i] = (byte) (crc >> 8 * i);
            }
            file.write(page);
        }
    }
}
