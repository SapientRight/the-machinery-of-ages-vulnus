package dev.tmoa.health.client;

import dev.tmoa.health.SaveTests;
import dev.tmoa.health.illness.VisibleSigns;
import dev.tmoa.health.rules.Body;
import dev.tmoa.health.rules.BodyWire;
import dev.tmoa.health.rules.Illnesses;
import dev.tmoa.health.rules.Part;
import dev.tmoa.health.rules.Treatment;
import dev.tmoa.health.rules.Tuning;
import dev.tmoa.health.rules.Wound;
import dev.tmoa.health.rules.WoundType;
import dev.tmoa.health.ui.HealthView;
import dev.tmoa.health.ui.HudView;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.sounds.JOrbisAudioStream;
import net.neoforged.neoforge.client.event.ViewportEvent;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import sun.misc.Unsafe;

import java.lang.reflect.Field;

/**
 * Runs the classes that receive and draw the news with the real classes of the game around them, but without a window, a
 * world or a running game. The game object is an empty shell. What needs OpenGL or a world still has to be tried by hand.
 */
@SuppressWarnings("deprecation")
public final class ClientTests {
    private static int passed;

    private static void check(boolean good, String promise) {
        if (!good) {
            throw new AssertionError(promise);
        }
        passed++;
    }

    private static void set(Unsafe unsafe, Object target, Class<?> owner, String name, Object value) throws Exception {
        Field field = owner.getDeclaredField(name);
        if (target == null) {
            unsafe.putObject(unsafe.staticFieldBase(field), unsafe.staticFieldOffset(field), value);
        } else {
            unsafe.putObject(target, unsafe.objectFieldOffset(field), value);
        }
    }

    public static void main(String[] args) throws Exception {
        Field access = Unsafe.class.getDeclaredField("theUnsafe");
        access.setAccessible(true);
        Unsafe unsafe = (Unsafe) access.get(null);
        Minecraft minecraft = (Minecraft) unsafe.allocateInstance(Minecraft.class);
        set(unsafe, null, Minecraft.class, "instance", minecraft);
        set(unsafe, minecraft, Minecraft.class, "font", new Font(name -> null, false) {
            @Override
            public int width(String text) {
                return text.length() * 6;
            }
        });
        Tuning t = Tuning.active;

        // The order of the real game: a healthy body at login, then a wound.
        ClientBody client = ClientBody.INSTANCE;
        client.body(1, BodyWire.encode(new Body(), t), 1);
        check(client.own.wounds.isEmpty(), "healthy at login");
        Body body = new Body();
        for (WoundType type : WoundType.ALL) {
            body.add(new Wound(type == WoundType.DEEP ? Part.NECK : Part.CHEST, type));
            client.body(1, BodyWire.encode(body, t), 0.5F);
            check(client.own.wounds.size() == body.wounds.size(), "the news of a new wound arrives: " + type.id);
        }
        check(client.hurt && client.own.bleeding(t) > 0, "the client knows of the bleeding");
        body.wounds.get(0).infection = 1;
        body.tourniquet[1] = t.tourniquetSeconds + 1;
        body.bloodLoss = 0.7;
        client.body(1, BodyWire.encode(body, t), 0.5F);
        client.body(1, new int[0], 0.5F);
        check(client.own.wounds.isEmpty(), "empty news do no harm");
        client.watch(1, 0.1, 0.01, 0, 100);
        check(client.dark > 0 && client.dark < 0.03 && client.darkBefore == 0, "the darkness begins softly");
        client.watch(0, 1, 0, 0, 101);
        check(client.dark == 0, "and goes with the danger");
        for (Treatment treatment : Treatment.ALL) {
            client.progress(treatment.ordinal(), 40);
            check(client.running == treatment, "a treatment starts: " + treatment.id);
        }
        client.progress(-1, 0);
        check(client.running == null, "and ends");

        // Someone else is hurt.
        client.receive(77, false, BodyWire.encode(body, t), 0.25F);
        check(client.patient == 77 && client.patientBody.wounds.size() == body.wounds.size() && client.own.wounds.isEmpty(),
                "the body of a patient is kept apart");

        GuiCanvas canvas = new GuiCanvas();
        HealthView view = new HealthView();
        view.body = body;
        view.draw(canvas, 427, 240, 200, 100);
        check(canvas.used > 100, "the screen is laid out for the game");
        canvas.clear();
        HudView.draw(canvas, body, 0.5, t, 4, 4);
        check(canvas.used > 0, "and so is the figure");
        for (Illnesses.Kind kind : Illnesses.Kind.ALL) {
            for (int stage = 1; stage <= kind.worst; stage++) {
                Body ill = new Body();
                ill.ill.set(kind, stage, t);
                client.body(1, BodyWire.encode(ill, t), 1);
                check(client.own.ill.stage(kind) == stage, "news of an illness arrives: " + kind.id + " " + stage);
            }
        }

        // Our slowness leaves the picture as wide as it was. The game: (speed / walking + 1) / 2.
        for (double slow : new double[]{0.04, 0.1, 0.25, 0.6}) {
            for (double plain : new double[]{0.1, 0.13}) {
                double narrow = (plain * (1 - slow) / 0.1 + 1) / 2;
                check(Math.abs(narrow * ViewMotion.widen(plain * (1 - slow), 0.1, -slow) - (plain / 0.1 + 1) / 2) < 1e-9,
                        "slow feet do not narrow the picture");
            }
        }

        // The clothes with the real model of the game: only the limbs that a piece covers have boxes.
        for (dev.tmoa.health.ui.Outfit outfit : dev.tmoa.health.ui.Outfit.ALL) {
            var worn = OutfitModels.build(outfit);
            boolean head = !worn.head.isEmpty(), trunk = !worn.body.isEmpty(), arms = !worn.rightArm.isEmpty()
                    && !worn.leftArm.isEmpty(), legs = !worn.rightLeg.isEmpty() && !worn.leftLeg.isEmpty();
            check(worn.hat.isEmpty() && head == (outfit.place == 0) && trunk == (outfit.place == 1 || outfit.place == 2)
                    && arms == (outfit.place == 1) && legs == (outfit.place >= 2), "the model of " + outfit.id);
        }

        // The arms of the real player model.
        PlayerModel<?> model = new PlayerModel<>(LayerDefinition.create(PlayerModel.createMesh(CubeDeformation.NONE, false), 64, 64)
                .bakeRoot(), false);
        client.signs(0, VisibleSigns.SWEAT);
        check(SignsInSight.of(0) == VisibleSigns.SWEAT, "signs are kept");
        client.signs(0, VisibleSigns.SWEAT | VisibleSigns.SNEEZE);
        check(SignsInSight.of(0) == VisibleSigns.SWEAT, "a sneeze is not kept");
        client.signs(0, VisibleSigns.SWEAT | VisibleSigns.COUGH);
        check(SignsInSight.of(0) == VisibleSigns.SWEAT, "nor is a cough");
        client.signs(0, 0);
        check(SignsInSight.of(0) == 0, "and signs end");
        // Every strength arrives, and the sweat beside it.
        Body chilly = new Body();
        int before = 0;
        for (int i = 0; i <= 100; i++) {
            chilly.heat = -i / 100.0;
            chilly.tick(dev.tmoa.health.rules.Surroundings.CALM, t);
            before = chilly.ill.shiver(chilly.heat, before, VisibleSigns.TREMBLE);
            client.signs(0, before);
            check(SignsInSight.trembling(0) > 0 == i >= 25
                    && Math.abs(SignsInSight.trembling(0) - chilly.ill.shiver(chilly.heat)) < 0.06,
                    "the strength of the shivering arrives: " + i);
        }
        client.signs(0, 0);
        TremblingPose.arms(model, null, 5);
        check(model.rightArm.xRot == 0, "without signs nobody is even asked");
        model.rightArm.xRot = -1.2F;
        TremblingPose.shake(model, 1);
        check(Math.abs(model.rightArm.xRot + 1.15F) < 1e-5 && model.rightSleeve.xRot == model.rightArm.xRot
                && model.leftSleeve.zRot == model.leftArm.zRot,
                "shivering adds a little to the pose, and the sleeves follow");
        // The view: the angle of the picture stays around the true one, and strength 0 leaves it alone.
        double most = 0, strongest = 0;
        for (double s = 0; s < 40; s += 0.01) {
            for (int stage = 0; stage <= 2; stage++) {
                double trembling = stage == 0 ? 0 : stage == 1 ? 0.65 : 1;
                var angles = new ViewportEvent.ComputeCameraAngles(null, 0, 90, 10, 0);
                ViewMotion.shiver(angles, s, trembling, 3, 1);
                double yaw = angles.getYaw() - 90, pitch = angles.getPitch() - 10;
                check(Math.hypot(yaw, pitch) <= (stage == 1 ? 0.47 : stage == 2 ? 0.72 : 0) + 1e-4
                        && Math.abs(angles.getRoll()) <= 0.2, "the view hardly moves");
                most = stage == 1 ? Math.max(most, Math.hypot(yaw, pitch)) : most;
                strongest = Math.max(strongest, Math.hypot(yaw, pitch));
                ViewMotion.shiver(angles = new ViewportEvent.ComputeCameraAngles(null, 0, 90, 10, 0), s, trembling, 3, 0);
                check(angles.getYaw() == 90 && angles.getPitch() == 10 && angles.getRoll() == 0, "strength 0 is off");
            }
        }
        check(most > 0.4 && strongest > 0.63, "but it is felt: " + most + " " + strongest);
        System.out.printf("strongest view shiver %.2f and %.2f degrees%n", most, strongest);

        // Too much sun sways the view slowly and only a little. Without heat nothing moves.
        double swayed = 0;
        for (double s = 0; s < 60; s += 0.01) {
            var angles = new ViewportEvent.ComputeCameraAngles(null, 0, 90, 10, 0);
            ViewMotion.sway(angles, s, 0);
            check(angles.getYaw() == 90 && angles.getPitch() == 10 && angles.getRoll() == 0, "no heat, no sway");
            ViewMotion.sway(angles, s, 1);
            double far = Math.hypot(angles.getYaw() - 90, angles.getPitch() - 10);
            check(far <= 0.95 && Math.abs(angles.getRoll()) <= 0.91, "the sway stays slight");
            swayed = Math.max(swayed, far);
        }
        check(swayed > 0.6, "but it is felt: " + swayed);
        check(OwnSenses.dizziness() == 0 && OwnSenses.heat(1) == 0, "a clear head");

        // The coughs through the decoder of the game.
        for (int i = 1; i <= 3; i++) {
            try (var stream = new JOrbisAudioStream(ClientTests.class.getResourceAsStream("/assets/tmoa_health/sounds/cough" + i
                    + ".ogg"))) {
                var data = stream.readAll().order(java.nio.ByteOrder.LITTLE_ENDIAN).asShortBuffer();
                int size = data.remaining();
                double loud = 0, peak = 0;
                for (int j = 0; j < size; j++) {
                    loud += Math.pow(data.get(j) / 32768.0, 2);
                    peak = Math.max(peak, Math.abs(data.get(j) / 32768.0));
                }
                check(stream.getFormat().getChannels() == 1 && size > 12_000 && size < 24_000 && peak > 0.7 && peak < 0.9
                        && loud / size > 0.002, "a cough is a clear sound: " + size + " " + peak + " " + loud / size);
            }
        }
        passed += SaveTests.run();
        client.forget();
        check(!client.hurt && client.patient < 0, "a new life forgets");
        System.out.println(passed + " client tests passed");
        // Classes of the game may have started threads.
        System.exit(0);
    }
}
