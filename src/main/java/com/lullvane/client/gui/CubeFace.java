package com.lullvane.client.gui;

import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.gui.render.TextureSetup;
import net.minecraft.client.renderer.state.gui.GuiElementRenderState;
import org.joml.Matrix3x2f;
import org.joml.Matrix4f;
import org.joml.Vector4f;
import org.jspecify.annotations.Nullable;

/**
 * One side of a panorama's cube, seen from its middle. Minecraft draws its own panorama below everything else; this one is part of
 * the menu, so that it can fade in over whatever is there.
 *
 * @param pose  from window units to those of the screen
 * @param view  from the cube to the window: clip space
 * @param width of the window, in the units of {@code pose}
 */
record CubeFace(int face, TextureSetup textureSetup, Matrix3x2f pose, Matrix4f view, int width, int height, int color)
    implements GuiElementRenderState {
    static final int COUNT = 6;
    /** A menu knows no perspective, so a side is made of pieces small enough not to show it. */
    private static final int PIECES = 32;
    private static final float NEAR = 0.05F;
    private static final float FAR = 10;
    private static final float FIELD_OF_VIEW = (float) Math.toRadians(85);

    /** The corners of each side as Minecraft lays its pictures on them: top left, bottom left, bottom right. */
    private static final float[][] CORNERS = {
        {-1, -1, 1, -1, 1, 1, 1, 1, 1},
        {1, -1, 1, 1, 1, 1, 1, 1, -1},
        {1, -1, -1, 1, 1, -1, -1, 1, -1},
        {-1, -1, -1, -1, 1, -1, -1, 1, 1},
        {-1, -1, -1, -1, -1, 1, 1, -1, 1},
        {-1, 1, 1, -1, 1, -1, 1, 1, -1},
    };

    /** The view from the middle, in degrees. */
    static Matrix4f view(float pitch, float yaw, int width, int height) {
        return new Matrix4f().setPerspective(FIELD_OF_VIEW, width / (float) height, NEAR, FAR)
            .rotateX((float) Math.PI)
            .rotateX((float) Math.toRadians(pitch))
            .rotateY((float) Math.toRadians(yaw));
    }

    @Override
    public void buildVertices(VertexConsumer vertices) {
        Vector4f[] points = new Vector4f[(PIECES + 1) * (PIECES + 1)];
        for (int down = 0; down <= PIECES; down++) {
            for (int across = 0; across <= PIECES; across++) {
                points[down * (PIECES + 1) + across] = project(across / (float) PIECES, down / (float) PIECES);
            }
        }
        for (int down = 0; down < PIECES; down++) {
            for (int across = 0; across < PIECES; across++) {
                piece(vertices, points, across, down);
            }
        }
    }

    /** Where a point of the picture is in the window; {@code w} is how far away it is, and below 0 behind us. */
    private Vector4f project(float across, float down) {
        float[] corner = CORNERS[face];
        Vector4f point = new Vector4f(0, 0, 0, 1);
        for (int axis = 0; axis < 3; axis++) {
            float value = corner[axis] + (corner[3 + axis] - corner[axis]) * down + (corner[6 + axis] - corner[3 + axis]) * across;
            point.setComponent(axis, value);
        }
        view.transform(point);
        return point.set((point.x / point.w + 1) / 2 * width, (1 - point.y / point.w) / 2 * height, 0, point.w);
    }

    private void piece(VertexConsumer vertices, Vector4f[] points, int across, int down) {
        int[] corners = {down * (PIECES + 1) + across, (down + 1) * (PIECES + 1) + across,
            (down + 1) * (PIECES + 1) + across + 1, down * (PIECES + 1) + across + 1};
        float left = Float.MAX_VALUE;
        float right = -Float.MAX_VALUE;
        float top = Float.MAX_VALUE;
        float bottom = -Float.MAX_VALUE;
        for (int corner : corners) {
            Vector4f point = points[corner];
            if (point.w <= NEAR) {
                return;
            }
            left = Math.min(left, point.x);
            right = Math.max(right, point.x);
            top = Math.min(top, point.y);
            bottom = Math.max(bottom, point.y);
        }
        if (right < 0 || left > width || bottom < 0 || top > height) {
            return;
        }
        for (int i = 0; i < corners.length; i++) {
            Vector4f point = points[corners[i]];
            int u = i < 2 ? across : across + 1;
            int v = i == 0 || i == 3 ? down : down + 1;
            vertices.addVertexWith2DPose(pose, point.x, point.y).setUv(u / (float) PIECES, v / (float) PIECES).setColor(color);
        }
    }

    @Override
    public GuiPipeline pipeline() {
        return GuiPipeline.TEXTURED;
    }

    @Override
    @Nullable
    public ScreenRectangle scissorArea() {
        return null;
    }

    @Override
    public ScreenRectangle bounds() {
        return new ScreenRectangle(0, 0, width, height).transformMaxBounds(pose);
    }
}
