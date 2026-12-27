package com.lullvane.client.gui.screen;

import com.lullvane.client.config.LullvaneConfig;
import com.lullvane.client.graphics.GraphicsCard;
import com.lullvane.client.graphics.GraphicsProfile;
import com.lullvane.client.gui.HubPanorama;
import com.lullvane.client.gui.Palette;
import com.lullvane.client.gui.TextStyle;
import com.lullvane.client.gui.WindowPixels;
import com.lullvane.client.gui.widget.ButtonStyle;
import com.lullvane.client.gui.widget.ChoiceRow;
import com.lullvane.client.gui.widget.Paragraph;
import com.lullvane.client.gui.widget.ScrollPanel;
import com.lullvane.client.gui.widget.SegmentedChoice;
import com.lullvane.client.gui.widget.StyledButton;
import com.lullvane.client.gui.widget.SwitchRow;
import com.lullvane.client.gui.widget.TabButton;
import com.lullvane.client.gui.widget.ValueSlider;
import com.lullvane.client.integration.OptionalMods;
import net.minecraft.client.CloudStatus;
import net.minecraft.client.GraphicsStatus;
import net.minecraft.client.OptionInstance;
import net.minecraft.client.Options;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.options.OptionsScreen;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.Locale;
import java.util.function.BooleanSupplier;
import java.util.stream.IntStream;

/** The settings most players look for, in one place. Everything applies at once; Minecraft's options have the rest. */
public final class LullvaneSettingsScreen extends PixelScreen {
    private static final int MARGIN = 40;
    private static final int PANEL_WIDTH = 1140;
    private static final int PANEL_HEIGHT = 780;
    private static final int HEADER_HEIGHT = 84;
    private static final int FOOTER_HEIGHT = 76;
    private static final int SIDE_WIDTH = 290;
    private static final int PADDING = 32;
    private static final int TAB_HEIGHT = 50;
    private static final int BUTTON_HEIGHT = 44;
    private static final int DONE_WIDTH = 170;

    private static final int GAP = 28;
    private static final int COLUMN_GAP = 36;
    private static final int MIN_COLUMN = 300;
    private static final int LANGUAGE_WIDTH = 460;

    private static final int MAX_GUI_SCALE_SHOWN = 6;
    private static final ValueSlider.Range PERCENT = new ValueSlider.Range(0, 100, 1);

    /** The page that opens next time. */
    private static Page page = Page.GRAPHICS;

    private final LullvaneConfig config = LullvaneConfig.get();
    private int panelX;
    private int panelY;
    private int panelWidth;
    private int panelHeight;

    public LullvaneSettingsScreen(@Nullable Screen parent) {
        super(Component.translatable("lullvane.settings.title"), parent);
    }

    public void open(Page page) {
        LullvaneSettingsScreen.page = page;
        rebuildWidgets();
    }

    @Override
    protected void addWidgets() {
        int margin = WindowPixels.px(MARGIN);
        panelWidth = Math.min(width - 2 * margin, WindowPixels.px(PANEL_WIDTH));
        panelHeight = Math.min(height - 2 * margin, WindowPixels.px(PANEL_HEIGHT));
        panelX = (width - panelWidth) / 2;
        panelY = (height - panelHeight) / 2;

        int padding = WindowPixels.px(PADDING);
        int contentX = panelX + WindowPixels.px(SIDE_WIDTH) + padding;
        int right = panelX + panelWidth - padding;
        int top = panelY + WindowPixels.px(HEADER_HEIGHT);
        int bottom = panelY + panelHeight - WindowPixels.px(FOOTER_HEIGHT);

        int tabHeight = WindowPixels.px(TAB_HEIGHT);
        int tabY = top + padding / 2;
        for (Page tab : Page.values()) {
            addRenderableWidget(new TabButton(panelX + padding / 2, tabY, WindowPixels.px(SIDE_WIDTH) - padding, tabHeight,
                tab.displayName(), () -> page == tab, () -> open(tab)));
            tabY += tabHeight;
        }

        int contentWidth = right - contentX;
        ScrollPanel content = new ScrollPanel(contentX - padding / 2, top, contentWidth + padding, bottom - top);
        int y = top + padding;
        switch (page) {
            case GRAPHICS -> addProfiles(content, contentX, y, contentWidth);
            case SHADERS -> addShaders(content, contentX, y, contentWidth);
            case DISPLAY -> addDisplay(content, contentX, y, contentWidth);
            case MENU -> addMenu(content, contentX, y, contentWidth);
        }
        addRenderableWidget(content);

        int buttonHeight = WindowPixels.px(BUTTON_HEIGHT);
        int buttonY = bottom + (WindowPixels.px(FOOTER_HEIGHT) - buttonHeight) / 2;
        Component options = Component.translatable("lullvane.settings.minecraft_options");
        addRenderableWidget(new StyledButton(ButtonStyle.OUTLINED, contentX, buttonY, ButtonStyle.OUTLINED.widthFor(options), buttonHeight,
            options, () -> minecraft.setScreen(new OptionsScreen(this, minecraft.options))));
        int doneWidth = WindowPixels.px(DONE_WIDTH);
        addRenderableWidget(new StyledButton(ButtonStyle.FILLED, right - doneWidth, buttonY, doneWidth, buttonHeight,
            CommonComponents.GUI_DONE, this::onClose));
    }

    private static Paragraph paragraph(int x, int y, int width, String key) {
        return new Paragraph(x, y, width, Component.translatable(key), TextStyle.BODY, Palette.TEXT_DIM);
    }

    private void addProfiles(ScrollPanel content, int x, int y, int width) {
        Paragraph note = paragraph(x, y, width, "lullvane.settings.graphics.note");
        content.add(note);
        y = note.getBottom() + WindowPixels.px(GAP) / 2;

        GraphicsProfile recommended = GraphicsCard.recommendedProfile();
        for (GraphicsProfile profile : GraphicsProfile.values()) {
            Component remark = profile == recommended ? Component.translatable("lullvane.profile.recommended") : null;
            ChoiceRow row = new ChoiceRow(x, y, width, profile.displayName(), remark,
                () -> profile.matches(minecraft.options), () -> profile.apply(minecraft))
                .with(profile.description(), Palette.TEXT_DIM)
                .with(profile.details(), Palette.TEXT_FAINT);
            content.add(row);
            y = row.getBottom();
        }
    }

    private void addShaders(ScrollPanel content, int x, int y, int width) {
        if (!OptionalMods.IRIS) {
            content.add(paragraph(x, y, width, "lullvane.settings.shaders.missing"));
            return;
        }
        Paragraph note = paragraph(x, y, width, "lullvane.settings.shaders.note");
        content.add(note);
        Component label = Component.translatable("lullvane.settings.shaders.open");
        StyledButton button = new StyledButton(ButtonStyle.OUTLINED, x, note.getBottom() + WindowPixels.px(GAP) / 2,
            ButtonStyle.OUTLINED.widthFor(label), WindowPixels.px(BUTTON_HEIGHT), label,
            () -> minecraft.setScreen(OptionalMods.irisScreen(this)));
        content.add(button);
        content.add(paragraph(x, button.getBottom() + WindowPixels.px(GAP), width, "lullvane.settings.shaders.keys"));
    }

    private void addDisplay(ScrollPanel content, int x, int y, int width) {
        Options options = minecraft.options;
        int gap = WindowPixels.px(GAP);
        int columnGap = WindowPixels.px(COLUMN_GAP);
        boolean twoColumns = width >= 2 * WindowPixels.px(MIN_COLUMN) + columnGap;
        int column = twoColumns ? (width - columnGap) / 2 : width;
        int secondX = twoColumns ? x + column + columnGap : x;

        int sliderStep = ValueSlider.rowHeight() + gap / 2;
        int secondY = twoColumns ? y : y + 2 * sliderStep;
        content.add(new ValueSlider(x, y, column, Component.translatable("options.renderDistance"), renderDistanceRange(options),
            value -> Component.translatable("options.chunks", value), options.renderDistance()::get, options.renderDistance()::set));
        content.add(new ValueSlider(x, y + sliderStep, column, Component.translatable("options.gamma"), PERCENT,
            LullvaneSettingsScreen::brightnessName, () -> (int) Math.round(options.gamma().get() * 100),
            value -> options.gamma().set(value / 100.0)));
        content.add(new ValueSlider(secondX, secondY, column, Component.translatable("options.fov"), new ValueSlider.Range(30, 110, 1),
            LullvaneSettingsScreen::number, options.fov()::get, options.fov()::set));
        content.add(new ValueSlider(secondX, secondY + sliderStep, column, Component.translatable("options.framerateLimit"),
            new ValueSlider.Range(10, Options.UNLIMITED_FRAMERATE_CUTOFF, 10), LullvaneSettingsScreen::framerateName,
            options.framerateLimit()::get, options.framerateLimit()::set));
        y = secondY + 2 * sliderStep + gap / 2;

        int choiceStep = SegmentedChoice.rowHeight() + gap;
        secondY = twoColumns ? y : y + choiceStep;
        content.add(new SegmentedChoice<>(x, y, column, Component.translatable("options.graphics"),
            List.of(GraphicsStatus.FAST, GraphicsStatus.FANCY), GraphicsStatus::getCaption, options.graphicsMode()::get, value -> {
                options.graphicsMode().set(value);
                minecraft.levelRenderer.allChanged();
            }));
        content.add(new SegmentedChoice<>(secondX, secondY, column, Component.translatable("options.renderClouds"),
            List.of(CloudStatus.values()), CloudStatus::getCaption, options.cloudStatus()::get, options.cloudStatus()::set));
        y = secondY + choiceStep;

        secondY = twoColumns ? y : y + choiceStep;
        int largestScale = Math.min(MAX_GUI_SCALE_SHOWN, minecraft.getWindow().calculateScale(0, minecraft.isEnforceUnicode()));
        content.add(new SegmentedChoice<>(x, y, column, Component.translatable("options.guiScale"),
            IntStream.rangeClosed(0, largestScale).boxed().toList(),
            scale -> scale == 0 ? Component.translatable("options.guiScale.auto") : number(scale),
            options.guiScale()::get, options.guiScale()::set));
        SwitchRow fullscreen = toggle(secondX, secondY, column, "options.fullscreen", options.fullscreen());
        content.add(fullscreen);
        content.add(toggle(secondX, fullscreen.getBottom(), column, "options.vsync", options.enableVsync()));
    }

    private static ValueSlider.Range renderDistanceRange(Options options) {
        // 32-bit Java has a lower limit.
        int max = options.renderDistance().values() instanceof OptionInstance.IntRange range ? range.maxInclusive() : 32;
        return new ValueSlider.Range(2, max, 1);
    }

    private static Component number(int value) {
        return Component.literal(Integer.toString(value));
    }

    private static Component brightnessName(int percent) {
        return switch (percent) {
            case 0 -> Component.translatable("options.gamma.min");
            case 50 -> Component.translatable("options.gamma.default");
            case 100 -> Component.translatable("options.gamma.max");
            default -> Component.literal(percent + "%");
        };
    }

    private static Component framerateName(int limit) {
        return limit == Options.UNLIMITED_FRAMERATE_CUTOFF ? Component.translatable("options.framerateLimit.max")
            : Component.translatable("options.framerate", limit);
    }

    private static SwitchRow toggle(int x, int y, int width, String key, OptionInstance<Boolean> option) {
        return new SwitchRow(x, y, width, Component.translatable(key), CommonComponents.EMPTY, option::get, option::set);
    }

    private void addMenu(ScrollPanel content, int x, int y, int width) {
        int gap = WindowPixels.px(GAP);
        SegmentedChoice<String> language = Languages.choice(x, y, Math.min(width, WindowPixels.px(LANGUAGE_WIDTH)), this::rebuildWidgets);
        content.add(language);
        StyledButton more = Languages.moreButton(language, x + width, this);
        content.add(more);
        y = Math.max(language.getBottom(), more.getBottom()) + gap;

        y = addSwitch(content, x, y, width, "title_screen", () -> config.titleScreen, value -> config.titleScreen = value);
        y = addSwitch(content, x, y, width, "player_count", () -> config.playerCount, value -> config.playerCount = value);
        y = addSwitch(content, x, y, width, "key_names", () -> config.keyNames, value -> config.keyNames = value);
        y = addSwitch(content, x, y, width, "mount_sprint", () -> config.mountSprint, value -> config.mountSprint = value);
        y = addSwitch(content, x, y, width, "mount_roll_view", () -> config.mountRollView, value -> config.mountRollView = value);
        y = addSwitch(content, x, y, width, "camera_shake", () -> config.cameraShake, value -> config.cameraShake = value);
        y = addSwitch(content, x, y, width, "idle_camera", () -> config.idleCamera, value -> config.idleCamera = value);
        y = addSwitch(content, x, y, width, "cave_echo", () -> config.caveEcho, value -> config.caveEcho = value);
        y = addSwitch(content, x, y, width, "deep_snow", () -> config.deepSnow, value -> config.deepSnow = value);
        y = addSwitch(content, x, y, width, "aim_mouse", () -> config.aimMouse, value -> config.aimMouse = value);
        y = addSwitch(content, x, y, width, "mod_version", () -> config.modVersion, value -> config.modVersion = value);
        y = addSwitch(content, x, y, width, "preload_pack", () -> config.preloadPack, value -> config.preloadPack = value);
        y = addSwitch(content, x, y, width, "hub_panorama", () -> config.hubPanorama, value -> {
            config.hubPanorama = value;
            if (!value) {
                HubPanorama.release();
            }
        });
        y = addSwitch(content, x, y, width, "loading_screen", () -> config.loadingScreen, value -> config.loadingScreen = value);
        y = addSwitch(content, x, y, width, "loading_tips", () -> config.loadingTips, value -> config.loadingTips = value);

        content.add(new ValueSlider(x, y + gap / 2, language.getWidth(),
            Component.translatable("options.accessibility.panorama_speed"), PERCENT, percent -> Component.literal(percent + "%"),
            () -> (int) Math.round(minecraft.options.panoramaSpeed().get() * 100),
            percent -> minecraft.options.panoramaSpeed().set(percent / 100.0)));
    }

    /** Returns where the next row goes. */
    private static int addSwitch(ScrollPanel content, int x, int y, int width, String name,
                                 BooleanSupplier getter, SwitchRow.Setter setter) {
        String key = "lullvane.settings.menu." + name;
        SwitchRow row = new SwitchRow(x, y, width,
            Component.translatable(key), Component.translatable(key + ".description"), getter, setter);
        content.add(row);
        return row.getBottom();
    }

    @Override
    public void renderBackground(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        renderPanel(graphics, panelX, panelY, panelWidth, panelHeight, partialTick);
        int line = WindowPixels.hairline();
        int headerBottom = panelY + WindowPixels.px(HEADER_HEIGHT);
        int footerTop = panelY + panelHeight - WindowPixels.px(FOOTER_HEIGHT);
        int sideRight = panelX + WindowPixels.px(SIDE_WIDTH);
        graphics.fill(panelX, headerBottom - line, panelX + panelWidth, headerBottom, Palette.LINE);
        graphics.fill(panelX, footerTop, panelX + panelWidth, footerTop + line, Palette.LINE);
        graphics.fill(sideRight, headerBottom, sideRight + line, footerTop, Palette.LINE);
        TextStyle.HEADING.draw(graphics, title, panelX + WindowPixels.px(PADDING),
            panelY + (WindowPixels.px(HEADER_HEIGHT) - TextStyle.HEADING.capitalHeight()) / 2, Palette.TEXT);
    }

    @Override
    public void removed() {
        minecraft.options.save();
        config.save();
    }

    public enum Page {
        GRAPHICS,
        SHADERS,
        DISPLAY,
        MENU;

        private Component displayName() {
            return Component.translatable("lullvane.settings." + name().toLowerCase(Locale.ROOT));
        }
    }
}
