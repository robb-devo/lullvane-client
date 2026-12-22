package com.lullvane.client.gui.screen;

import com.lullvane.client.LullvaneClient;
import com.lullvane.client.config.LullvaneConfig;
import com.lullvane.client.gui.Glide;
import com.lullvane.client.gui.MenuColumn;
import com.lullvane.client.gui.Palette;
import com.lullvane.client.gui.TextStyle;
import com.lullvane.client.gui.WindowPixels;
import com.lullvane.client.gui.Wordmark;
import com.lullvane.client.gui.widget.ButtonStyle;
import com.lullvane.client.gui.widget.JoinButton;
import com.lullvane.client.gui.widget.StyledButton;
import com.lullvane.client.integration.OptionalMods;
import com.lullvane.client.server.LullvaneServer;
import com.lullvane.client.server.ServerStatusMonitor;
import com.mojang.authlib.minecraft.BanDetails;
import net.minecraft.SharedConstants;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.CreditsAndAttributionScreen;
import net.minecraft.client.gui.screens.multiplayer.JoinMultiplayerScreen;
import net.minecraft.client.gui.screens.multiplayer.SafetyScreen;
import net.minecraft.client.gui.screens.options.LanguageSelectScreen;
import net.minecraft.client.gui.screens.options.OptionsScreen;
import net.minecraft.client.gui.screens.worldselection.SelectWorldScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/** The main menu: the hub, the wordmark, one large button to join and Minecraft's own menu below it as plain words. */
public final class LullvaneTitleScreen extends PixelScreen {
    private static final int JOIN_HEIGHT = 76;
    private static final int JOIN_GAP = 20;
    private static final int ENTRY_HEIGHT = 46;
    private static final int EDGE = 28;
    private static final int LINK_HEIGHT = 34;

    /** At the very start the menu appears one line after the other. */
    private static final int INTRO_STEP_MILLIS = 55;
    private static final int INTRO_FADE_MILLIS = 550;

    private static final ServerStatusMonitor SERVER = new ServerStatusMonitor();

    private final List<AbstractWidget> introOrder = new ArrayList<>();
    private boolean intro = Minecraft.getInstance().getOverlay() != null;
    private long introStart = -1;
    private MenuColumn column = MenuColumn.ofWindow();
    private int columnTop;

    public LullvaneTitleScreen() {
        super(Component.translatable("narrator.screen.title"), null);
    }

    /** Where the wordmark stands, for the loading screen that hands it over. */
    public Wordmark wordmark() {
        return column.wordmark(columnTop);
    }

    @Override
    protected void addWidgets() {
        introOrder.clear();
        column = MenuColumn.ofWindow();
        int entries = OptionalMods.MOD_MENU ? 6 : 5;
        int joinHeight = WindowPixels.px(JOIN_HEIGHT);
        int belowJoin = WindowPixels.px(JOIN_GAP);
        int total = column.headHeight() + joinHeight + belowJoin + entries * WindowPixels.px(ENTRY_HEIGHT);
        columnTop = Math.max(Math.round(height * 0.06F), Math.round((height - total) * 0.45F));
        int y = columnTop + column.headHeight();

        Component disabledReason = multiplayerDisabledReason();
        LullvaneConfig config = LullvaneConfig.get();
        addMenuButton(new JoinButton(column.left(), y, column.width(), joinHeight,
            () -> config.playerCount ? SERVER.status() : null, () -> LullvaneServer.join(this)), disabledReason);
        y += joinHeight + belowJoin;

        y = addEntry(y, Component.translatable("menu.singleplayer"), null, () -> minecraft.setScreen(new SelectWorldScreen(this)));
        y = addEntry(y, Component.translatable("menu.multiplayer"), disabledReason, this::openServerList);
        y = addEntry(y, Component.translatable("lullvane.settings.title"), null,
            () -> minecraft.setScreen(new LullvaneSettingsScreen(this)));
        if (OptionalMods.MOD_MENU) {
            y = addEntry(y, Component.translatable("lullvane.title.mods"), null,
                () -> minecraft.setScreen(OptionalMods.modMenuScreen(this)));
        }
        y = addEntry(y, Component.translatable("options.title"), null,
            () -> minecraft.setScreen(new OptionsScreen(this, minecraft.options)));
        addEntry(y, Component.translatable("menu.quit"), null, minecraft::stop);

        int edge = WindowPixels.px(EDGE);
        int right = width - edge / 2;
        right = addLink(right, edge / 2, Component.translatable("options.language.title"),
            () -> minecraft.setScreen(new LanguageSelectScreen(this, minecraft.options, minecraft.getLanguageManager())));
        right = addLink(right, edge / 2, Component.literal("lullvane.com"), () -> Util.getPlatform().openUri(LullvaneServer.WEBSITE));
        addLink(right, edge / 2, Component.literal("Discord"), () -> Util.getPlatform().openUri(LullvaneServer.DISCORD));
        addLink(width - edge / 2, height - edge / 2 - WindowPixels.px(LINK_HEIGHT), Component.translatable("title.credits"),
            () -> minecraft.setScreen(new CreditsAndAttributionScreen(this)));

        applyIntro();
    }

    private void addMenuButton(StyledButton button, @Nullable Component disabledReason) {
        if (disabledReason != null) {
            button.active = false;
            button.setTooltip(Tooltip.create(disabledReason));
        }
        introOrder.add(addRenderableWidget(button));
    }

    /** Returns where the next entry goes. */
    private int addEntry(int y, Component label, @Nullable Component disabledReason, Runnable action) {
        int entryHeight = WindowPixels.px(ENTRY_HEIGHT);
        addMenuButton(new StyledButton(ButtonStyle.ENTRY, column.left(), y, column.width(), entryHeight, label, action), disabledReason);
        return y + entryHeight;
    }

    /** Returns the right edge of the next link. */
    private int addLink(int right, int y, Component label, Runnable action) {
        int linkWidth = ButtonStyle.LINK.widthFor(label);
        introOrder.add(addRenderableWidget(
            new StyledButton(ButtonStyle.LINK, right - linkWidth, y, linkWidth, WindowPixels.px(LINK_HEIGHT), label, action)));
        return right - linkWidth;
    }

    private void openServerList() {
        minecraft.setScreen(minecraft.options.skipMultiplayerWarning ? new JoinMultiplayerScreen(this) : new SafetyScreen(this));
    }

    /** The same reasons Minecraft's title screen gives. */
    @Nullable
    private Component multiplayerDisabledReason() {
        if (minecraft.allowsMultiplayer()) {
            return null;
        }
        if (minecraft.isNameBanned()) {
            return Component.translatable("title.multiplayer.disabled.banned.name");
        }
        BanDetails ban = minecraft.multiplayerBan();
        if (ban == null) {
            return Component.translatable("title.multiplayer.disabled");
        }
        return Component.translatable("title.multiplayer.disabled.banned." + (ban.expires() == null ? "permanent" : "temporary"));
    }

    @Override
    public void tick() {
        if (LullvaneConfig.get().playerCount) {
            SERVER.tick();
        }
    }

    @Override
    public void removed() {
        SERVER.stop();
    }

    @Override
    public boolean shouldCloseOnEsc() {
        return false;
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    private float introProgress(int step) {
        if (!intro) {
            return 1;
        }
        long elapsed = introStart == -1 ? 0 : Util.getMillis() - introStart;
        return Glide.easeOut(Mth.clamp((elapsed - step * INTRO_STEP_MILLIS) / (float) INTRO_FADE_MILLIS, 0, 1));
    }

    private void applyIntro() {
        for (int i = 0; i < introOrder.size(); i++) {
            introOrder.get(i).setAlpha(introProgress(i + 1));
        }
        intro = introProgress(introOrder.size()) < 1;
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        if (intro) {
            if (introStart == -1) {
                introStart = Util.getMillis();
            }
            applyIntro();
        }
        super.render(graphics, mouseX, mouseY, partialTick);
    }

    @Override
    public void renderBackground(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        renderPanorama(graphics, partialTick);
        int clear = Palette.fade(Palette.INK, 0);
        column.renderShade(graphics, 1);
        graphics.fillGradient(0, height - WindowPixels.px(200), width, height, clear, Palette.fade(Palette.INK, 0.56F));
        graphics.fillGradient(0, 0, width, WindowPixels.px(150), Palette.fade(Palette.INK, 0.38F), clear);

        float opacity = introProgress(0);
        // As long as the Lullvane loading screen is on top, it brings the wordmark here itself.
        if (minecraft.getOverlay() == null || !LullvaneConfig.get().loadingScreen) {
            wordmark().render(graphics, 1);
        }
        int ruleTop = column.ruleTop(columnTop);
        int ruleRight = column.left() + Math.round(column.width() * opacity);
        graphics.fill(column.left(), ruleTop, ruleRight, ruleTop + WindowPixels.hairline(), Palette.LINE);

        Component version = Component.translatable("lullvane.title.version",
            LullvaneClient.version(), SharedConstants.getCurrentVersion().getName());
        int versionY = height - WindowPixels.px(EDGE) / 2 - (WindowPixels.px(LINK_HEIGHT) + TextStyle.BODY.capitalHeight()) / 2;
        TextStyle.BODY.draw(graphics, version, column.left(), versionY, Palette.fade(Palette.TEXT_FAINT, opacity));
    }
}
