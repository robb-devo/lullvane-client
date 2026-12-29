package com.lullvane.client.gui.screen;

import com.lullvane.client.config.LullvaneConfig;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;
import org.jspecify.annotations.Nullable;

/** Decides which title screen the player gets to see. */
public final class MenuScreens {
    private MenuScreens() {
    }

    /**
     * Replaces the title screen, whoever asked for it: Minecraft opens one when there is neither a screen nor a world,
     * and the Lullvane screens lead back to theirs even after it has been switched off.
     */
    @Nullable
    public static Screen replaceTitleScreen(Minecraft minecraft, @Nullable Screen screen) {
        boolean title = screen instanceof TitleScreen || screen instanceof LullvaneTitleScreen
            || screen == null && minecraft.level == null;
        if (!title || minecraft.isDemo()) {
            return screen;
        }
        LullvaneConfig config = LullvaneConfig.get();
        if (!config.setupDone) {
            return new WelcomeScreen();
        }
        if (config.titleScreen) {
            return screen instanceof LullvaneTitleScreen ? screen : new LullvaneTitleScreen();
        }
        return screen instanceof LullvaneTitleScreen ? new TitleScreen() : screen;
    }

    /** Lullvane's own screens move, so they may be as smooth as the display allows, within the player's limit. */
    public static int framerateLimit(Minecraft minecraft, int limit) {
        return minecraft.gui.screen() instanceof PixelScreen ? Math.max(limit, minecraft.getWindow().getFramerateLimit()) : limit;
    }
}
