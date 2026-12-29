package com.lullvane.client.gui.loading;

import com.lullvane.client.gui.Glide;
import com.lullvane.client.gui.MenuColumn;
import com.lullvane.client.gui.Palette;
import com.lullvane.client.gui.PlacePhoto;
import com.lullvane.client.gui.TextStyle;
import com.lullvane.client.gui.WindowPixels;
import com.lullvane.client.gui.widget.ButtonStyle;
import com.lullvane.client.gui.widget.StyledButton;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractButton;
import net.minecraft.client.gui.components.AbstractContainerWidget;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.MultiLineTextWidget;
import net.minecraft.client.gui.components.StringWidget;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.input.MouseButtonInfo;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Util;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/**
 * Covers one of Minecraft's joining screens with a photo of the network and shows what the screen has to say in our menu
 * column: a status, a reason or a tip, and its buttons, which still do what Minecraft gave them to do.
 */
public final class JoinLayer extends AbstractContainerWidget {
    private static final int BOTTOM = 72;
    private static final int BUTTON_WIDTH = 300;
    private static final int BUTTON_HEIGHT = 44;
    private static final int BUTTON_GAP = 10;
    private static final int TEXT_GAP = 26;
    private static final int TEXT_WIDTH = 540;
    /** So that the column does not jump from one tip to the next. */
    private static final int TEXT_LINES = 2;
    private static final float LOWER_SHADE = 0.75F;

    /** How long the brass part of the line takes from one end to the other, and how much of the line it is. */
    private static final int SWEEP_MILLIS = 1700;
    private static final float SWEEP_LENGTH = 0.3F;
    private static final float NO_PROGRESS = -1;

    private final List<AbstractButton> originals = new ArrayList<>();
    private final List<StyledButton> buttons = new ArrayList<>();
    private Component status = CommonComponents.EMPTY;
    /** Why the connection was lost. Without one, the player is still on the way. */
    @Nullable
    private Component reason;
    private float progress = NO_PROGRESS;

    /** @param widgets what Minecraft had put on the screen */
    JoinLayer(List<AbstractWidget> widgets) {
        super(0, 0, 0, 0, CommonComponents.EMPTY);
        for (AbstractWidget widget : widgets) {
            switch (widget) {
                case StringWidget text -> status = text.getMessage();
                case MultiLineTextWidget text -> reason = text.getMessage();
                case AbstractButton button -> originals.add(button);
                default -> { }
            }
        }
    }

    void fitTo(Screen screen) {
        setRectangle(screen.width, screen.height, 0, 0);
        MenuColumn column = MenuColumn.ofWindow();
        buttons.clear();
        int y = buttonsTop();
        for (AbstractButton original : originals) {
            buttons.add(new StyledButton(ButtonStyle.OUTLINED, column.left(), y, WindowPixels.px(BUTTON_WIDTH),
                WindowPixels.px(BUTTON_HEIGHT), original.getMessage(),
                () -> original.onPress(new MouseButtonInfo(InputConstants.MOUSE_BUTTON_LEFT, 0))));
            y += WindowPixels.px(BUTTON_HEIGHT + BUTTON_GAP);
        }
    }

    /** There is always room for one button, so that nothing moves between screens with and without. */
    private int buttonsTop() {
        int rows = Math.max(1, originals.size());
        return WindowPixels.windowHeight() - WindowPixels.px(BOTTOM + rows * BUTTON_HEIGHT + (rows - 1) * BUTTON_GAP);
    }

    public void setStatus(Component status) {
        this.status = status;
    }

    /** Shows how far the server's resource pack has loaded, in the next frame only. */
    void setProgress(float progress) {
        this.progress = progress;
    }

    @Override
    public List<? extends GuiEventListener> children() {
        return buttons;
    }

    @Override
    protected void extractWidgetRenderState(GuiGraphicsExtractor screen) {
        GuiGraphicsExtractor graphics = WindowPixels.of(screen);
        int width = WindowPixels.windowWidth();
        int height = WindowPixels.windowHeight();
        MenuColumn column = MenuColumn.ofWindow();
        PlacePhoto.render(graphics, width, height);
        column.renderShade(graphics, 1);
        graphics.fillGradient(0, height / 2, width, height, Palette.fade(Palette.INK, 0), Palette.fade(Palette.INK, LOWER_SHADE));

        renderColumn(graphics, column, width);
        for (int i = 0; i < buttons.size(); i++) {
            buttons.get(i).active = originals.get(i).active;
            buttons.get(i).extractRenderState(graphics);
        }

        Component place = PlacePhoto.caption();
        TextStyle.BODY.draw(graphics, place, width - column.left() - TextStyle.BODY.width(place),
            height - WindowPixels.px(BOTTOM) - TextStyle.BODY.capitalHeight(), Palette.fade(Palette.TEXT, PlacePhoto.opacity()));
        progress = NO_PROGRESS;
    }

    /** Built from the buttons upwards. */
    private void renderColumn(GuiGraphicsExtractor graphics, MenuColumn column, int windowWidth) {
        List<FormattedCharSequence> lines = TextStyle.BODY.wrap(reason == null ? Tips.current() : reason,
            Math.min(windowWidth - 2 * column.left(), WindowPixels.px(TEXT_WIDTH)));
        int gap = WindowPixels.px(TEXT_GAP);
        int bottom = buttonsTop() - gap;
        int headHeight = TextStyle.HEADING.capitalHeight() + gap;
        int room = (bottom - headHeight - gap) / TextStyle.BODY.lineHeight();
        int shownLines = Math.min(lines.size(), room);
        int textTop = bottom - Math.max(TEXT_LINES, shownLines) * TextStyle.BODY.lineHeight();
        float opacity = reason == null ? Tips.opacity() : 1;
        for (int i = 0; i < shownLines; i++) {
            TextStyle.BODY.draw(graphics, lines.get(i), column.left(), textTop + i * TextStyle.BODY.lineHeight(),
                Palette.fade(Palette.TEXT, opacity));
        }

        int statusTop = textTop - headHeight;
        TextStyle.HEADING.draw(graphics, status, column.left(), statusTop, Palette.TEXT);

        int top = statusTop - column.headHeight();
        if (top >= gap) {
            column.wordmark(top).render(graphics, 1);
        }
        renderRule(graphics, column, column.ruleTop(top));
    }

    /** The line under the wordmark: it shows the progress where it is known, and otherwise that something happens. */
    private void renderRule(GuiGraphicsExtractor graphics, MenuColumn column, int y) {
        int thickness = WindowPixels.px(2);
        graphics.fill(column.left(), y, column.left() + column.width(), y + thickness, Palette.LINE);
        if (reason != null) {
            return;
        }
        float start = 0;
        float end = progress;
        if (progress == NO_PROGRESS) {
            float time = Util.getMillis() % SWEEP_MILLIS / (float) SWEEP_MILLIS;
            end = Glide.ease(time) * (1 + SWEEP_LENGTH);
            start = Math.max(0, end - SWEEP_LENGTH);
        }
        graphics.fill(column.left() + Math.round(column.width() * start), y,
            column.left() + Math.round(column.width() * Math.min(1, end)), y + thickness, Palette.BRASS);
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        return super.mouseClicked(WindowPixels.fromGui(event), doubleClick);
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent event) {
        return super.mouseReleased(WindowPixels.fromGui(event));
    }

    /** There is nothing to scroll. */
    @Override
    protected int contentHeight() {
        return height;
    }

    @Override
    protected void updateWidgetNarration(NarrationElementOutput output) {
        Screen.NarratableSearchResult found = Screen.findNarratableWidget(buttons, null, output.narrationTrigger());
        if (found != null) {
            found.entry().updateNarration(output.nest());
        }
    }
}
