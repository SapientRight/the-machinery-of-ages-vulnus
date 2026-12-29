package dev.tmoa.health.client;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import dev.tmoa.health.item.HealthItems;
import dev.tmoa.health.rules.Treatment;
import dev.tmoa.health.ui.Sketch;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.item.ItemStack;
import org.joml.Matrix4f;

import java.util.ArrayList;
import java.util.List;

/** Shows a sketch with the tools of the game: one draw call for all rectangles, then the items, then one batch of text. */
final class GuiCanvas extends Sketch {
    private record Text(FormattedCharSequence text, int x, int y, int colour) {
    }

    private record Item(ItemStack stack, int x, int y) {
    }

    private final Font font = Minecraft.getInstance().font;
    private final List<Text> texts = new ArrayList<>();
    private final List<Item> items = new ArrayList<>();

    @Override
    public void clear() {
        super.clear();
        texts.clear();
        items.clear();
    }

    @Override
    public void text(String text, int x, int y, int colour) {
        if (!text.isEmpty()) {
            texts.add(new Text(Component.literal(text).getVisualOrderText(), x, y, colour));
        }
    }

    @Override
    public int width(String text) {
        return font.width(text);
    }

    @Override
    public void item(String id, int x, int y) {
        if ("surgical_stitch".equals(id)) {
            items.add(new Item(HealthItems.SURGICAL_THREAD.toStack(), x, y));
            return;
        }
        if ("suture_thread".equals(id)) {
            items.add(new Item(HealthItems.SUTURE_THREAD.toStack(), x, y));
            return;
        }
        Treatment treatment = Treatment.byId(id);
        if (treatment != null && treatment.needsItem()) {
            items.add(new Item(HealthItems.of(treatment).toStack(), x, y));
        }
    }

    @Override
    public String tr(String key, Object... values) {
        return I18n.get(key, values);
    }

    void show(GuiGraphics graphics) {
        if (used > 0) {
            // Mods that collect draw calls may still hold something that belongs below.
            graphics.flush();
            RenderSystem.setShader(GameRenderer::getPositionColorShader);
            RenderSystem.enableBlend();
            RenderSystem.defaultBlendFunc();
            Matrix4f pose = graphics.pose().last().pose();
            BufferBuilder buffer = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
            int[] q = quads;
            for (int at = 0; at < used; at += STRIDE) {
                int x0 = q[at], y0 = q[at + 1], x1 = q[at + 2], y1 = q[at + 3], colour = q[at + 4];
                buffer.addVertex(pose, x0, y0, 0).setColor(colour);
                buffer.addVertex(pose, x0, y1, 0).setColor(colour);
                buffer.addVertex(pose, x1, y1, 0).setColor(colour);
                buffer.addVertex(pose, x1, y0, 0).setColor(colour);
            }
            BufferUploader.drawWithShader(buffer.buildOrThrow());
            RenderSystem.disableBlend();
        }
        for (Item item : items) {
            graphics.renderItem(item.stack, item.x, item.y);
        }
        if (!texts.isEmpty()) {
            Matrix4f pose = graphics.pose().last().pose();
            for (Text text : texts) {
                font.drawInBatch(text.text, text.x, text.y, text.colour, false, pose, graphics.bufferSource(), Font.DisplayMode.NORMAL,
                        0, LightTexture.FULL_BRIGHT);
            }
            graphics.flush();
        }
    }
}
