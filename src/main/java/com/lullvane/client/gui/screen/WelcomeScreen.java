package com.lullvane.client.gui.screen;

import com.lullvane.client.config.LullvaneConfig;
import com.lullvane.client.graphics.GraphicsCard;
import com.lullvane.client.graphics.GraphicsProfile;
import com.lullvane.client.gui.Palette;
import com.lullvane.client.gui.TextStyle;
import com.lullvane.client.gui.WindowPixels;
import com.lullvane.client.gui.widget.ButtonStyle;
import com.lullvane.client.gui.widget.ChoiceRow;
import com.lullvane.client.gui.widget.Paragraph;
import com.lullvane.client.gui.widget.ScrollPanel;
import com.lullvane.client.gui.widget.SegmentedChoice;
import com.lullvane.client.gui.widget.StyledButton;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.network.chat.Component;

import java.util.Locale;

/** Shown once, before the first title screen: the language and a graphics profile, both already filled in. */
public final class WelcomeScreen extends PixelScreen {
    private static final int MARGIN = 40;
    private static final int PANEL_WIDTH = 820;
    private static final int PADDING = 40;
    private static final int GAP = 28;
    private static final int LANGUAGE_WIDTH = 440;
    private static final int START_WIDTH = 220;
    private static final int START_HEIGHT = 52;

    private final GraphicsProfile recommended = GraphicsCard.recommendedProfile();
    private GraphicsProfile profile = recommended;
    private ScrollPanel panel;

    public WelcomeScreen() {
        super(Component.translatable("lullvane.welcome.title"), null);
        boolean germanSystem = Locale.getDefault().getLanguage().equals(Locale.GERMAN.getLanguage());
        if (germanSystem && Languages.current().equals(Languages.ENGLISH)) {
            Languages.select(Languages.GERMAN);
        }
    }

    @Override
    protected void addWidgets() {
        int margin = WindowPixels.px(MARGIN);
        int padding = WindowPixels.px(PADDING);
        int gap = WindowPixels.px(GAP);
        int panelWidth = Math.min(width - 2 * margin, WindowPixels.px(PANEL_WIDTH));
        int contentWidth = panelWidth - 2 * padding;
        int x = (width - contentWidth) / 2;
        int y = padding;
        panel = new ScrollPanel(x - padding, 0, panelWidth, 0);

        y = add(new Paragraph(x, y, contentWidth, title, TextStyle.TITLE, Palette.TEXT));
        y = add(new Paragraph(x, y, contentWidth, Component.translatable("lullvane.welcome.text"), TextStyle.BODY, Palette.TEXT_DIM)) + gap;

        int languageWidth = Math.min(contentWidth, WindowPixels.px(LANGUAGE_WIDTH));
        SegmentedChoice<String> language = Languages.choice(x, y, languageWidth, this::rebuildWidgets);
        y = Math.max(add(language), add(Languages.moreButton(language, x + contentWidth, this))) + gap;

        y = add(new Paragraph(x, y, contentWidth, Component.translatable("options.graphics"), TextStyle.LABEL, Palette.TEXT));
        for (GraphicsProfile choice : GraphicsProfile.values()) {
            Component remark = choice == recommended ? Component.translatable("lullvane.profile.recommended") : null;
            y = add(new ChoiceRow(x, y, contentWidth, choice.displayName(), remark, () -> profile == choice, () -> profile = choice)
                .with(choice.description(), Palette.TEXT_DIM));
        }

        int startWidth = WindowPixels.px(START_WIDTH);
        y = add(new StyledButton(ButtonStyle.FILLED, x + contentWidth - startWidth, y + gap, startWidth, WindowPixels.px(START_HEIGHT),
            Component.translatable("lullvane.welcome.start"), this::finish));

        panel.setHeight(Math.min(y + padding, height - 2 * margin));
        panel.setY((height - panel.getHeight()) / 2);
        addRenderableWidget(panel);
    }

    /** Returns the lower edge of the widget. */
    private int add(AbstractWidget widget) {
        panel.add(widget);
        return widget.getBottom();
    }

    private void finish() {
        profile.apply(minecraft);
        LullvaneConfig config = LullvaneConfig.get();
        config.setupDone = true;
        config.save();
        minecraft.setScreen(null);
    }

    @Override
    public void renderBackground(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        renderPanel(graphics, panel.getX(), panel.getY(), panel.getWidth(), panel.getHeight(), partialTick);
    }

    @Override
    public boolean shouldCloseOnEsc() {
        return false;
    }
}
