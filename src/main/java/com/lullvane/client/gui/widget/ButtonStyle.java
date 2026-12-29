package com.lullvane.client.gui.widget;

import com.lullvane.client.gui.Palette;
import com.lullvane.client.gui.Shapes;
import com.lullvane.client.gui.TextStyle;
import com.lullvane.client.gui.WindowPixels;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;

/** The looks of a button. {@code highlight} goes from 0 to 1 while the mouse or the keyboard is on it. */
public enum ButtonStyle {
    /** The one button of a screen that most people came for. */
    FILLED(TextStyle.LABEL, true) {
        @Override
        void renderPlate(GuiGraphicsExtractor graphics, int x, int y, int width, int height, float highlight, float opacity) {
            graphics.fill(x, y, x + width, y + height, Palette.fade(Palette.mix(highlight, Palette.BRASS, Palette.BRASS_LIGHT), opacity));
        }

        @Override
        int textColor(float highlight) {
            return Palette.INK;
        }
    },
    OUTLINED(TextStyle.LABEL, true) {
        @Override
        void renderPlate(GuiGraphicsExtractor graphics, int x, int y, int width, int height, float highlight, float opacity) {
            graphics.fill(x, y, x + width, y + height, Palette.fade(Palette.mix(highlight, Palette.GLASS, Palette.GLASS_LIGHT), opacity));
            Shapes.outline(graphics, x, y, width, height, WindowPixels.hairline(),
                Palette.fade(Palette.mix(highlight, Palette.LINE, Palette.BRASS), opacity));
        }

        @Override
        int textColor(float highlight) {
            return Palette.mix(highlight, Palette.TEXT, Palette.WHITE);
        }
    },
    /** A line of a menu: only words, until a brass mark shows where you are. */
    ENTRY(TextStyle.LABEL, false) {
        @Override
        void renderPlate(GuiGraphicsExtractor graphics, int x, int y, int width, int height, float highlight, float opacity) {
            int mark = Math.round(height * highlight / 2);
            int top = y + (height - mark) / 2;
            graphics.fill(x, y, x + width, y + height, Palette.fade(Palette.HIGHLIGHT, highlight * opacity));
            graphics.fill(x, top, x + WindowPixels.px(3), top + mark, Palette.fade(Palette.BRASS, opacity));
        }

        @Override
        int textColor(float highlight) {
            return Palette.mix(highlight, Palette.TEXT, Palette.WHITE);
        }
    },
    LINK(TextStyle.BODY, true) {
        @Override
        void renderPlate(GuiGraphicsExtractor graphics, int x, int y, int width, int height, float highlight, float opacity) {
        }

        @Override
        int textColor(float highlight) {
            return Palette.mix(highlight, Palette.TEXT_DIM, Palette.WHITE);
        }
    };

    private static final int PADDING = 22;

    private final TextStyle text;
    private final boolean centered;

    ButtonStyle(TextStyle text, boolean centered) {
        this.text = text;
        this.centered = centered;
    }

    abstract void renderPlate(GuiGraphicsExtractor graphics, int x, int y, int width, int height, float highlight, float opacity);

    abstract int textColor(float highlight);

    /** The width a button needs for its label. */
    public int widthFor(Component label) {
        return text.width(label) + 2 * WindowPixels.px(this == LINK ? PADDING / 2F : PADDING);
    }

    /** Draws in window pixels. */
    public void render(GuiGraphicsExtractor graphics, Component label, int x, int y, int width, int height, float highlight,
                       float opacity) {
        renderPlate(graphics, x, y, width, height, highlight, opacity);
        int padding = WindowPixels.px(PADDING);
        FormattedCharSequence line = text.fit(label, centered ? width : width - 2 * padding);
        int textX = centered ? x + (width - text.width(line)) / 2 : x + padding;
        text.draw(graphics, line, textX, y + (height - text.capitalHeight()) / 2,
            Palette.fade(textColor(highlight), opacity));
    }
}
