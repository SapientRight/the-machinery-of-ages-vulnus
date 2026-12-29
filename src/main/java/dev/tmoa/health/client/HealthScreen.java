package dev.tmoa.health.client;

import dev.tmoa.health.HealthNetwork;
import dev.tmoa.health.item.HealthItems;
import dev.tmoa.health.rules.Body;
import dev.tmoa.health.rules.Treatment;
import dev.tmoa.health.rules.Tuning;
import dev.tmoa.health.ui.HealthView;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.Arrays;
import java.util.List;

/** The window around {@link HealthView}. The game goes on behind it. */
final class HealthScreen extends Screen {
    /** Until the first news of the patient. */
    private static final Body NOBODY = new Body();
    /** Square of the distance in blocks at which the screen of another player closes. */
    private static final double REACH = 36;

    /** Entity id of another player, or -1 for the own body. */
    private final int patient;
    private final HealthView view = new HealthView();
    private final GuiCanvas canvas = new GuiCanvas();
    private final int[] counts = new int[Treatment.ALL.length];
    private int age;

    // What the sketch on the canvas shows. It is drawn again only when one of these changed.
    /** False when it must be drawn again, whatever else stayed the same. */
    private boolean fresh;
    private int lastX, lastY, lastWidth, lastHeight;
    private long lastNumbers;
    private List<FormattedCharSequence> hint;

    HealthScreen(int patient, String name) {
        super(Component.translatable("tmoa_health.screen.title"));
        this.patient = patient;
        view.patient = name;
        view.virus = ModList.get().isLoaded("tmoa_outbreak");
        countStock();
    }

    @Override
    protected void init() {
        countStock();
    }

    @Override
    public void tick() {
        if (minecraft == null || minecraft.player == null || !minecraft.player.isAlive()) {
            onClose();
            return;
        }
        if (++age % 4 == 0) {
            countStock();
        }
        if (patient >= 0 && age % 20 == 0) {
            Entity other = minecraft.player.level().getEntity(patient);
            if (other == null || !other.isAlive() || other.distanceToSqr(minecraft.player) > REACH) {
                onClose();
                return;
            }
            PacketDistributor.sendToServer(new HealthNetwork.Look(patient));
        }
    }

    private void countStock() {
        if (minecraft == null || minecraft.player == null) {
            return;
        }
        int thread = 0, surgical = 0;
        Arrays.fill(counts, 0);
        Inventory inventory = minecraft.player.getInventory();
        for (int slot = 0; slot < inventory.getContainerSize(); slot++) {
            ItemStack stack = inventory.getItem(slot);
            if (stack.is(HealthItems.SUTURE_THREAD.get())) {
                thread += stack.getCount();
            } else if (stack.is(HealthItems.SURGICAL_THREAD.get())) {
                surgical += stack.getCount();
            }
            Treatment treatment = HealthItems.treatment(stack);
            if (treatment != null) {
                // For items with several uses, the uses count.
                counts[treatment.ordinal()] += stack.isDamageableItem() ? stack.getMaxDamage() - stack.getDamageValue() : stack.getCount();
            }
        }
        if (view.threadCount != thread || view.surgicalCount != surgical) {
            view.surgicalCount = surgical;
            view.threadCount = thread;
            fresh = false;
        }
        for (Treatment treatment : Treatment.ALL) {
            int count = counts[treatment.ordinal()];
            if (view.stock.getOrDefault(treatment, 0) != count) {
                view.stock.put(treatment, count);
                fresh = false;
            }
        }
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.render(graphics, mouseX, mouseY, partialTick);
        ClientBody known = ClientBody.INSTANCE;
        if (minecraft == null || minecraft.player == null) {
            return;
        }
        Body body = patient < 0 ? known.own : known.patient == patient ? known.patientBody : NOBODY;
        double condition = patient < 0 ? ClientBody.condition(minecraft.player) : known.patientCondition;
        double progress = known.progress(partialTick);
        // Condition in percent and progress in half percents, the finest steps that can be seen.
        long numbers = Math.round(condition * 100) + 128L * Math.round(progress * 200);
        boolean same = fresh && body == view.body && known.running == view.running && numbers == lastNumbers
                && mouseX == lastX && mouseY == lastY && width == lastWidth && height == lastHeight;
        if (!same) {
            fresh = true;
            lastX = mouseX;
            lastY = mouseY;
            lastNumbers = numbers;
            lastWidth = width;
            lastHeight = height;
            view.body = body;
            view.condition = condition;
            view.tuning = Tuning.active;
            view.slowness = known.own.ill.clumsy() ? HealthNetwork.CLUMSY : 1;
            view.running = known.running;
            view.progress = progress;
            canvas.clear();
            String text = view.draw(canvas, width, height, mouseX, mouseY);
            hint = text == null ? null : font.split(Component.literal(text), 200);
        }
        canvas.show(graphics);
        if (hint != null) {
            setTooltipForNextRenderPass(hint);
        }
    }

    /** No blur, so that a zombie at the door is seen. */
    @Override
    public void renderBackground(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        renderTransparentBackground(graphics);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button == 0 && minecraft != null && minecraft.player != null) {
            HealthView.Request request = view.click(mouseX, mouseY);
            fresh = false;
            if (request != null) {
                int entity = patient < 0 ? minecraft.player.getId() : patient;
                PacketDistributor.sendToServer(new HealthNetwork.Treat(entity, request.treatment().ordinal(),
                        request.part().ordinal(), request.wound()));
                return true;
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        view.scroll(mouseY, scrollY);
        fresh = false;
        return true;
    }

    @Override
    public boolean keyPressed(int key, int scanCode, int modifiers) {
        if (HealthClient.OPEN.matches(key, scanCode) && !hasAltDown()) {
            onClose();
            return true;
        }
        return super.keyPressed(key, scanCode, modifiers);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
