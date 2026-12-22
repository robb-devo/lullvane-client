package com.lullvane.client.gui.widget;

import com.lullvane.client.gui.Glide;
import com.lullvane.client.gui.Palette;
import com.lullvane.client.gui.WindowPixels;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractContainerWidget;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.util.Mth;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/** Widgets below each other that scroll when they need more room than there is. */
public final class ScrollPanel extends AbstractContainerWidget {
    private static final int WHEEL_STEP = 70;
    private static final int FOCUS_MARGIN = 12;
    private static final int END_MARGIN = 24;
    private static final int BAR_WIDTH = 3;
    private static final int MIN_BAR_HEIGHT = 30;
    private static final float SPEED = 18;
    private static final int OUTSIDE = -1;

    private final List<Item> items = new ArrayList<>();
    private final Glide scroll = new Glide(SPEED);
    private int target;
    private int contentHeight;

    public ScrollPanel(int x, int y, int width, int height) {
        super(x, y, width, height, CommonComponents.EMPTY);
    }

    /** @param widget placed as if nothing was scrolled */
    public void add(AbstractWidget widget) {
        items.add(new Item(widget, widget.getY() - getY()));
        contentHeight = Math.max(contentHeight, widget.getBottom() - getY());
    }

    @Override
    public List<? extends GuiEventListener> children() {
        return widgets();
    }

    private List<AbstractWidget> widgets() {
        return items.stream().map(Item::widget).toList();
    }

    private int maxScroll() {
        return contentHeight > height ? contentHeight + WindowPixels.px(END_MARGIN) - height : 0;
    }

    private void scrollTo(int position) {
        target = Mth.clamp(position, 0, maxScroll());
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        scrollTo(target - (int) Math.round(scrollY * WindowPixels.px(WHEEL_STEP)));
        return maxScroll() > 0;
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        return isMouseOver(mouseX, mouseY) && super.mouseClicked(mouseX, mouseY, button);
    }

    /** Whatever the keyboard reaches comes into view. */
    @Override
    public void setFocused(@Nullable GuiEventListener listener) {
        super.setFocused(listener);
        for (Item item : items) {
            if (item.widget == listener) {
                int margin = WindowPixels.px(FOCUS_MARGIN);
                int top = item.offset - margin;
                int bottom = item.offset + item.widget.getHeight() + margin;
                scrollTo(Mth.clamp(target, bottom - height, Math.max(top, bottom - height)));
            }
        }
    }

    @Override
    protected void renderWidget(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        int scrolled = Math.round(scroll.to(target, partialTick));
        int visibleMouseX = isMouseOver(mouseX, mouseY) ? mouseX : OUTSIDE;
        RenderSystem.enableScissor(getX(), WindowPixels.windowHeight() - getBottom(), width, height);
        for (Item item : items) {
            item.widget.setY(getY() + item.offset - scrolled);
            if (item.widget.getBottom() > getY() && item.widget.getY() < getBottom()) {
                item.widget.render(graphics, visibleMouseX, mouseY, partialTick);
            }
        }
        RenderSystem.disableScissor();
        if (maxScroll() > 0) {
            int barHeight = Math.max(WindowPixels.px(MIN_BAR_HEIGHT), height * height / (height + maxScroll()));
            int barTop = getY() + (height - barHeight) * scrolled / maxScroll();
            graphics.fill(getRight() - WindowPixels.px(BAR_WIDTH), barTop, getRight(), barTop + barHeight, Palette.TRACK);
        }
    }

    @Override
    protected void updateWidgetNarration(NarrationElementOutput output) {
        Screen.NarratableSearchResult found = Screen.findNarratableWidget(widgets(), null);
        if (found != null) {
            found.entry.updateNarration(output.nest());
        }
    }

    private record Item(AbstractWidget widget, int offset) {
    }
}
