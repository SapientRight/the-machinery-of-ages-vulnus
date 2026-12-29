package dev.tmoa.health.treatment;

import dev.tmoa.health.HealthConfig;
import dev.tmoa.health.HealthMod;
import dev.tmoa.health.HealthNetwork;
import dev.tmoa.health.api.BodyHeatTreatedEvent;
import dev.tmoa.health.body.PlayerBody;
import dev.tmoa.health.item.HealthItems;
import dev.tmoa.health.rules.Body;
import dev.tmoa.health.rules.Part;
import dev.tmoa.health.rules.Treatment;
import dev.tmoa.health.rules.Tuning;
import dev.tmoa.health.rules.Wound;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;

/** Runs treatments: choose, hold still, done. Everything is checked here, whatever the client says. */
public final class Treatments {
    /** Reach to another player, squared. */
    private static final double REACH = 16;

    private Treatments() {
    }

    /** A treatment under way. It belongs to the one who gives it. */
    public static final class Action {
        private final ServerPlayer patient;
        private final Treatment treatment;
        private final Part part;
        /** Number of the wound, or 0 for treatments that need no certain one. */
        private final int wound;
        private final int total;
        private int ticks;
        /** Where both stood at the start, to see who moves. */
        private final Vec3 from, patientFrom;

        private Action(ServerPlayer giver, ServerPlayer patient, Treatment treatment, Part part, int wound, int total) {
            this.patient = patient;
            this.treatment = treatment;
            this.part = part;
            this.wound = wound;
            this.total = total;
            this.from = giver.position();
            this.patientFrom = patient.position();
        }
    }

    /** Use from the hand: the item finds the wound that needs it most. */
    public static boolean quick(ServerPlayer giver, ServerPlayer patient, Treatment treatment) {
        if (giver.isFakePlayer() || patient.isFakePlayer()) {
            return false;
        }
        Body body = patient.getData(HealthMod.BODY).body;
        Tuning t = Tuning.active;
        if (treatment == Treatment.SUTURE_KIT && !thread(giver, Treatment.SURGICAL_STITCH).isEmpty()
                && (giver.getOffhandItem().is(HealthItems.SURGICAL_THREAD.get()) || thread(giver, treatment).isEmpty())) {
            treatment = Treatment.SURGICAL_STITCH;
        }
        if (treatment == Treatment.TWEEZERS && treatment.worst(body, t) == null) {
            treatment = Treatment.REMOVE_STITCHES;
        }
        Part part = Part.CHEST;
        int wound = 0;
        if (treatment.onWound) {
            Wound worst = treatment.worst(body, t);
            // A heat pack or cooling cloth also helps without a wound. start says so when nothing helps.
            if (worst != null) {
                part = worst.part;
                wound = worst.id;
            }
        } else if (!treatment.wholeBody()) {
            double most = 0;
            for (Part limb : Part.ALL) {
                double fit = treatment.fit(body, limb, null, t);
                if (fit > most) {
                    most = fit;
                    part = limb;
                }
            }
        }
        return start(giver, patient, treatment, part, wound);
    }

    /** Chosen on the screen or by {@link #quick}. Returns false, and tells the player why, when nothing happens. */
    public static boolean start(ServerPlayer giver, ServerPlayer patient, Treatment treatment, Part part, int wound) {
        PlayerBody own = giver.getData(HealthMod.BODY);
        if (own.action != null || !giver.isAlive() || giver.isSpectator() || giver.isSleeping() || !reachable(giver, patient)) {
            return false;
        }
        Body body = patient.getData(HealthMod.BODY).body;
        if (treatment.fit(body, part, body.byId(wound), Tuning.active) <= 0) {
            giver.displayClientMessage(Component.translatable("tmoa_health.message.nothing"), true);
            return false;
        }
        if (treatment == Treatment.EMPTY_BLOOD_BAG && patient.getHealth() / patient.getMaxHealth() < Tuning.active.bagBlood + 0.2) {
            giver.displayClientMessage(Component.translatable("tmoa_health.message.too_weak"), true);
            return false;
        }
        if (treatment.needsItem() && find(giver, treatment).isEmpty()) {
            return false;
        }
        if (treatment.tool() == Treatment.SUTURE_KIT && thread(giver, treatment).isEmpty()) {
            giver.displayClientMessage(Component.translatable("tmoa_health.message.need_thread"), true);
            return false;
        }
        double slowness = own.body.ill.clumsy() ? HealthNetwork.CLUMSY : 1;
        int total = Math.max(1, (int) Math.round(treatment.seconds * 20 * Tuning.active.treatmentTime * slowness));
        own.action = new Action(giver, patient, treatment, part, wound, total);
        own.awake = true;
        if (patient != giver) {
            patient.getData(HealthMod.BODY).helper = giver;
            patient.displayClientMessage(Component.translatable("tmoa_health.message.treated_by", giver.getDisplayName()), true);
        }
        HealthNetwork.progress(giver, treatment, total);
        return true;
    }

    private static boolean reachable(ServerPlayer giver, ServerPlayer patient) {
        return giver == patient || HealthConfig.TREAT_OTHERS.get() && patient.isAlive() && !patient.isSpectator()
                && patient.level() == giver.level()
                && patient.distanceToSqr(giver) <= REACH;
    }

    /** Every tick while a treatment is under way. */
    public static void tick(ServerPlayer giver, PlayerBody state) {
        Action action = state.action;
        double drift = Tuning.active.treatmentDrift * Tuning.active.treatmentDrift;
        boolean moved = moved(giver, action.from) > drift || moved(action.patient, action.patientFrom) > drift;
        if (moved || !reachable(giver, action.patient) || action.patient.hasDisconnected()) {
            cancel(giver, state);
            return;
        }
        if (action.ticks++ % 20 == 0) {
            giver.level().playSound(null, giver.blockPosition(), SoundEvents.ARMOR_EQUIP_LEATHER.value(), SoundSource.PLAYERS, 0.4F, 1.3F);
        }
        if (action.ticks < action.total) {
            return;
        }
        state.action = null;
        finish(giver, action);
        HealthNetwork.progress(giver, null, 0);
    }

    private static double moved(ServerPlayer player, Vec3 from) {
        return player.position().distanceToSqr(from);
    }

    private static void finish(ServerPlayer giver, Action action) {
        PlayerBody state = action.patient.getData(HealthMod.BODY);
        Body body = state.body;
        Tuning t = Tuning.active;
        Wound wound = body.byId(action.wound);
        ItemStack stack = action.treatment.needsItem() ? find(giver, action.treatment) : ItemStack.EMPTY;
        // The wound may have changed and the item may be gone since the start.
        if (action.treatment.fit(body, action.part, wound, t) <= 0 || action.treatment.needsItem() && stack.isEmpty()) {
            return;
        }
        // Recheck both supplies on the server before charging either one.
        if (action.treatment.tool() == Treatment.SUTURE_KIT) {
            ItemStack spool = thread(giver, action.treatment);
            if (spool.isEmpty()) {
                return;
            }
            use(giver, spool);
        }
        use(giver, stack);
        float change = (float) (action.treatment.health(body, t) * action.patient.getMaxHealth());
        Treatment.Leftover left = action.treatment.apply(body, action.part, wound, t);
        if (change != 0) {
            action.patient.setHealth(Math.max(1, Math.min(action.patient.getMaxHealth(), action.patient.getHealth() + change)));
        }
        double heat = action.treatment.heat(body, t);
        if (heat != 0) {
            double before = body.heat;
            body.heat = before + heat;
            NeoForge.EVENT_BUS.post(new BodyHeatTreatedEvent(action.patient, giver, action.treatment.id, before, body.heat));
        }
        ItemStack back = item(left);
        if (!back.isEmpty()) {
            giver.getInventory().placeItemBackInInventory(back);
        }
        state.awake = true;
        HealthNetwork.sync(action.patient, state);
    }

    /** One use of an item with several uses, or one of the stack. */
    private static void use(ServerPlayer giver, ItemStack stack) {
        if (stack.isEmpty() || giver.hasInfiniteMaterials()) {
            return;
        }
        if (stack.isDamageableItem()) {
            stack.hurtAndBreak(1, giver, EquipmentSlot.MAINHAND);
        } else {
            stack.shrink(1);
        }
    }

    private static ItemStack item(Treatment.Leftover left) {
        return switch (left) {
            case NONE -> ItemStack.EMPTY;
            case DIRTY_RAG -> HealthItems.DIRTY_RAG.toStack();
            case DIRTY_BANDAGE -> HealthItems.DIRTY_BANDAGE.toStack();
            case TOURNIQUET -> HealthItems.of(Treatment.TOURNIQUET).toStack();
            case FILLED_BAG -> HealthItems.of(Treatment.BLOOD_BAG).toStack();
        };
    }

    private static ItemStack thread(ServerPlayer giver, Treatment choice) {
        boolean surgical = choice == Treatment.SURGICAL_STITCH;
        Inventory inventory = giver.getInventory();
        for (int i = 0; i < inventory.getContainerSize(); i++) {
            ItemStack stack = inventory.getItem(i);
            if (stack.is(surgical ? HealthItems.SURGICAL_THREAD.get() : HealthItems.SUTURE_THREAD.get())) {
                return stack;
            }
        }
        return ItemStack.EMPTY;
    }

    /** The hands first, then the inventory. */
    private static ItemStack find(ServerPlayer player, Treatment treatment) {
        if (HealthItems.is(player.getMainHandItem(), treatment)) {
            return player.getMainHandItem();
        }
        if (HealthItems.is(player.getOffhandItem(), treatment)) {
            return player.getOffhandItem();
        }
        Inventory inventory = player.getInventory();
        for (int slot = 0; slot < inventory.getContainerSize(); slot++) {
            if (HealthItems.is(inventory.getItem(slot), treatment)) {
                return inventory.getItem(slot);
            }
        }
        return ItemStack.EMPTY;
    }

    /** A hit stops what the player does and what is done to the player. */
    public static void interrupt(ServerPlayer hurt, PlayerBody state) {
        cancel(hurt, state);
        ServerPlayer helper = state.helper;
        state.helper = null;
        if (helper != null) {
            PlayerBody theirs = helper.getData(HealthMod.BODY);
            if (theirs.action != null && theirs.action.patient == hurt) {
                cancel(helper, theirs);
            }
        }
    }

    /** Ends the treatment and says so. */
    private static void cancel(ServerPlayer giver, PlayerBody state) {
        if (state.action != null) {
            stop(giver, state);
            giver.displayClientMessage(Component.translatable("tmoa_health.message.interrupted"), true);
        }
    }

    /** Ends the treatment without a word, for a player who chose to, died or left. */
    public static void stop(ServerPlayer giver, PlayerBody state) {
        if (state.action != null) {
            state.action = null;
            if (!giver.hasDisconnected()) {
                HealthNetwork.progress(giver, null, 0);
            }
        }
    }
}
