package com.lullvane.client.integration;

import com.lullvane.client.gui.screen.LullvaneSettingsScreen;
import com.terraformersmc.modmenu.api.ConfigScreenFactory;
import com.terraformersmc.modmenu.api.ModMenuApi;

/** Puts the settings button next to Lullvane in Mod Menu's list. */
public final class ModMenuIntegration implements ModMenuApi {
    @Override
    public ConfigScreenFactory<?> getModConfigScreenFactory() {
        return LullvaneSettingsScreen::new;
    }
}
