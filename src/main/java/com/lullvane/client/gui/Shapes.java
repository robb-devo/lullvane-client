package com.lullvane.client.gui;

import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.RenderType;
import org.joml.Matrix4f;

/** The few shapes {@link GuiGraphics} does not have. */
public final class Shapes {
    private Shapes() {
    }

    /** Four lines just inside the rectangle. */
    public static void outline(GuiGraphics graphics, int x, int y, int width, int height, int thickness, int color) {
        graphics.fill(x, y, x + width, y + thickness, color);
        graphics.fill(x, y + height - thickness, x + width, y + height, color);
        graphics.fill(x, y + thickness, x + thickness, y + height - thickness, color);
        graphics.fill(x + width - thickness, y + thickness, x + width, y + height - thickness, color);
    }

    /** Like {@link GuiGraphics#fillGradient}, but from left to right. */
    public static void fillGradientAcross(GuiGraphics graphics, int left, int top, int right, int bottom, int from, int to) {
        Matrix4f pose = graphics.pose().last().pose();
        VertexConsumer buffer = graphics.bufferSource().getBuffer(RenderType.gui());
        buffer.addVertex(pose, left, top, 0).setColor(from);
        buffer.addVertex(pose, left, bottom, 0).setColor(from);
        buffer.addVertex(pose, right, bottom, 0).setColor(to);
        buffer.addVertex(pose, right, top, 0).setColor(to);
        graphics.flush();
    }
}
