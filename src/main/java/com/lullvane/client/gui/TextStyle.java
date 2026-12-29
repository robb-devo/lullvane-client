package com.lullvane.client.gui;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.locale.Language;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FormattedText;
import net.minecraft.network.chat.Style;
import net.minecraft.util.ARGB;
import net.minecraft.util.FormattedCharSequence;

import java.util.List;

/**
 * Text in Minecraft's font, in window pixels. A letter's pixels are always a whole number of window pixels wide, so the
 * font stays as sharp as in the game.
 */
public enum TextStyle {
    BODY(2, false),
    LABEL(2, true),
    HEADING(3, true),
    TITLE(4, true);

    /** Font units from the top of a capital letter to its foot, and from one line to the next. */
    private static final int CAPITAL = 7;
    private static final int LINE = 11;
    private static final String ELLIPSIS = "…";
    /** Minecraft's font takes anything fainter for a colour without opacity and draws it solid. */
    private static final int MIN_ALPHA = 4;

    private final int designScale;
    private final Style style;

    TextStyle(int designScale, boolean bold) {
        this.designScale = designScale;
        this.style = Style.EMPTY.withBold(bold);
    }

    private int scale() {
        return Math.max(1, WindowPixels.px(designScale));
    }

    public int capitalHeight() {
        return CAPITAL * scale();
    }

    public int lineHeight() {
        return LINE * scale();
    }

    public int width(Component text) {
        return StartupFont.current().width(styled(text)) * scale();
    }

    public int width(FormattedCharSequence line) {
        return StartupFont.current().width(line) * scale();
    }

    public List<FormattedCharSequence> wrap(Component text, int width) {
        return StartupFont.current().split(styled(text), Math.max(1, width / scale()));
    }

    /** Wraps into as few lines as {@link #wrap}, but of about the same length, which looks better when they are centred. */
    public List<FormattedCharSequence> wrapEvenly(Component text, int width) {
        List<FormattedCharSequence> lines = wrap(text, width);
        if (lines.size() < 2) {
            return lines;
        }
        for (int narrower = width(text) / lines.size(); narrower < width; narrower += capitalHeight()) {
            List<FormattedCharSequence> even = wrap(text, narrower);
            if (even.size() == lines.size()) {
                return even;
            }
        }
        return lines;
    }

    /** The text on one line, shortened where it is too long. */
    public FormattedCharSequence fit(Component text, int width) {
        Font font = StartupFont.current();
        Component styled = styled(text);
        int units = width / scale();
        if (font.width(styled) <= units) {
            return styled.getVisualOrderText();
        }
        FormattedText shortened = font.substrByWidth(styled, units - font.width(FormattedText.of(ELLIPSIS, style)));
        return Language.getInstance().getVisualOrder(FormattedText.composite(shortened, FormattedText.of(ELLIPSIS, style)));
    }

    /** Draws with the top of the capital letters at {@code y}. */
    public void draw(GuiGraphicsExtractor graphics, FormattedCharSequence text, int x, int y, int color) {
        if (ARGB.alpha(color) < MIN_ALPHA) {
            return;
        }
        graphics.pose().pushMatrix();
        graphics.pose().translate(x, y);
        graphics.pose().scale(scale(), scale());
        graphics.text(StartupFont.current(), text, 0, 0, color, false);
        graphics.pose().popMatrix();
    }

    public void draw(GuiGraphicsExtractor graphics, Component text, int x, int y, int color) {
        draw(graphics, styled(text).getVisualOrderText(), x, y, color);
    }

    private Component styled(Component text) {
        return text.copy().withStyle(style);
    }
}
