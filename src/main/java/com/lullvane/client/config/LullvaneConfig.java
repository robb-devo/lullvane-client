package com.lullvane.client.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonParseException;
import com.lullvane.client.LullvaneClient;
import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.io.Reader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;

/** The player's choices, stored in {@code config/lullvane.json}. */
public final class LullvaneConfig {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("lullvane.json");
    private static final LullvaneConfig INSTANCE = load();

    /** The welcome screen has been finished once. */
    public boolean setupDone = false;
    public boolean titleScreen = true;
    public boolean hubPanorama = true;
    public boolean loadingScreen = true;
    public boolean loadingTips = true;
    /** Ask play.lullvane.com for the player count while the title screen is open. */
    public boolean playerCount = true;
    /** Tell a Lullvane server which keys the player uses, so that its hints name them. */
    public boolean keyNames = true;
    /** Tell a Lullvane server when the player presses the sprint key on a mount. */
    public boolean mountSprint = true;
    /** Turn the view from the saddle with a mount that rolls over. */
    public boolean mountRollView = true;
    /** Tell a Lullvane server the version of this mod. */
    public boolean modVersion = true;
    /** Let the camera tremble when the server says that something heavy came down. */
    public boolean cameraShake = true;
    /** Let the camera go round the player while they stand still and the server says that nothing is happening. */
    public boolean idleCamera = true;
    /** Let caves and halls answer to the sounds in them. */
    public boolean caveEcho = true;
    /** Let snow fly up and keep the tracks of whoever walks through it. */
    public boolean deepSnow = true;
    /** Slow the mouse down while looking through sights. */
    public boolean aimMouse = true;
    /** Load the network's resource pack while the title screen is open. */
    public boolean preloadPack = true;

    private LullvaneConfig() {
    }

    public static LullvaneConfig get() {
        return INSTANCE;
    }

    private static LullvaneConfig load() {
        if (Files.exists(FILE)) {
            try (Reader reader = Files.newBufferedReader(FILE)) {
                LullvaneConfig config = GSON.fromJson(reader, LullvaneConfig.class);
                if (config != null) {
                    return config;
                }
            } catch (IOException | JsonParseException e) {
                LullvaneClient.LOGGER.warn("Could not read {}, starting with the defaults", FILE, e);
            }
        }
        return new LullvaneConfig();
    }

    /** Writes to a second file first, so a crash halfway never leaves a broken config behind. */
    public void save() {
        Path temporary = FILE.resolveSibling("lullvane.tmp");
        try {
            Files.writeString(temporary, GSON.toJson(this));
            Files.move(temporary, FILE, StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException e) {
            LullvaneClient.LOGGER.warn("Could not save {}", FILE, e);
        }
    }
}
