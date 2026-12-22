package com.lullvane.client.gametest;

import com.lullvane.client.config.LullvaneConfig;
import com.lullvane.client.graphics.GraphicsProfile;
import com.lullvane.client.gui.loading.JoinScreens;
import com.lullvane.client.gui.screen.LullvaneSettingsScreen;
import com.lullvane.client.gui.screen.LullvaneTitleScreen;
import com.lullvane.client.gui.screen.WelcomeScreen;
import com.lullvane.client.network.HotspotsPayload;
import com.lullvane.client.network.KeyBindingsPayload;
import com.lullvane.client.network.SprintPayload;
import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.gui.screens.AccessibilityOnboardingScreen;
import net.minecraft.client.gui.screens.ConnectScreen;
import net.minecraft.client.gui.screens.DisconnectedScreen;
import net.minecraft.client.gui.screens.ReceivingLevelScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.gui.screens.inventory.ContainerScreen;
import net.minecraft.client.gui.screens.multiplayer.JoinMultiplayerScreen;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.client.multiplayer.resolver.ServerAddress;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Difficulty;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.animal.horse.Horse;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.LevelSettings;
import net.minecraft.world.level.WorldDataConfiguration;
import net.minecraft.world.level.levelgen.WorldOptions;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import org.lwjgl.glfw.GLFW;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TreeMap;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * Starts as a new player would, clicks through every screen of the mod and takes a picture of each. It ends the game by
 * itself, and with a crash if anything was not as it should be.
 */
public final class ScreenTour implements ClientModInitializer {
    static final Logger LOGGER = LoggerFactory.getLogger("Screen tour");

    private static final int BOOKMARK_SLOT = 9;

    private volatile KeyBindingsPayload receivedKeys;
    private volatile SprintPayload receivedSprint;
    private volatile AssertionError failure;

    @Override
    public void onInitializeClient() {
        ClientTickEvents.END_CLIENT_TICK.register(minecraft -> {
            if (failure != null) {
                throw failure;
            }
        });
        // Not right away: the mod registers the message, and Fabric starts the two in any order.
        ClientLifecycleEvents.CLIENT_STARTED.register(minecraft -> {
            ServerPlayNetworking.registerGlobalReceiver(KeyBindingsPayload.TYPE, (payload, context) -> receivedKeys = payload);
            ServerPlayNetworking.registerGlobalReceiver(SprintPayload.TYPE, (payload, context) -> receivedSprint = payload);
        });
        Thread.ofPlatform().name("Screen tour").daemon().start(() -> {
            try {
                FakeServer.start();
                TestClient client = new TestClient();
                tour(client);
                LOGGER.info("Tour finished: {} pictures", client.pictures());
                client.run(Minecraft::stop);
            } catch (Throwable e) {
                LOGGER.error("Tour failed", e);
                failure = new AssertionError("Tour failed", e);
            }
        });
    }

    private void tour(TestClient client) throws InterruptedException {
        firstStart(client);
        settings(client);
        german(client);
        joining(client);
        windowSizes(client);
        reloading(client);
        world(client);
    }

    private static void firstStart(TestClient client) throws InterruptedException {
        client.waitUntil("the loading screen", minecraft -> minecraft.getOverlay() != null);
        client.sleep(2500);
        client.picture("start");
        // A modpack can have answered this one for the player
        if (client.ask(minecraft -> minecraft.options.onboardAccessibility)) {
            client.waitForScreen(AccessibilityOnboardingScreen.class);
            client.settle();
            client.picture("accessibility");
            client.click("gui.continue");
        }
        client.waitForScreen(WelcomeScreen.class);
        client.settle();
        client.picture("welcome");
        client.click("lullvane.profile.balanced");
        client.settle();
        client.picture("welcome_balanced");
        client.click("lullvane.welcome.start");
        client.waitForScreen(LullvaneTitleScreen.class);
        check(client.ask(minecraft -> GraphicsProfile.BALANCED.matches(minecraft.options)), "The welcome screen did not apply the profile");
        client.moveMouseAway();
        client.settle();
        client.picture("title");
        client.hover("lullvane.title.join");
        client.settle();
        client.picture("title_join");
        client.hover("menu.multiplayer");
        client.settle();
        client.picture("title_entry");
    }

    private static void settings(TestClient client) throws InterruptedException {
        client.click("lullvane.settings.title");
        client.waitForScreen(LullvaneSettingsScreen.class);
        client.moveMouseAway();
        client.settle();
        client.picture("settings_graphics");
        client.click("lullvane.settings.shaders");
        client.settle();
        client.picture("settings_shaders");
        client.click("lullvane.settings.display");
        client.settle();
        client.picture("settings_display");
        client.click("lullvane.settings.menu");
        client.settle();
        client.picture("settings_menu");

        client.click("lullvane.settings.menu.title_screen");
        client.click("gui.done");
        client.waitForScreen(TitleScreen.class);
        client.settle();
        client.picture("minecraft_title");
        client.run(minecraft -> LullvaneConfig.get().titleScreen = true);
    }

    private static void german(TestClient client) throws InterruptedException {
        client.show(minecraft -> new LullvaneSettingsScreen(new TitleScreen()));
        client.run(minecraft -> {
            minecraft.getLanguageManager().setSelected("de_de");
            minecraft.options.languageCode = "de_de";
            minecraft.getLanguageManager().onResourceManagerReload(minecraft.getResourceManager());
        });
        for (LullvaneSettingsScreen.Page page : LullvaneSettingsScreen.Page.values()) {
            client.run(minecraft -> ((LullvaneSettingsScreen) minecraft.screen).open(page));
            client.settle();
            client.picture("german_" + page.name().toLowerCase(Locale.ROOT));
        }
        client.show(minecraft -> new WelcomeScreen());
        client.picture("german_welcome");
        client.show(minecraft -> new TitleScreen());
        client.picture("german_title");
        client.run(minecraft -> {
            minecraft.getLanguageManager().setSelected("en_us");
            minecraft.options.languageCode = "en_us";
            minecraft.getLanguageManager().onResourceManagerReload(minecraft.getResourceManager());
        });
    }

    private static void windowSizes(TestClient client) throws InterruptedException {
        client.show(minecraft -> new TitleScreen());
        for (int scale : new int[]{1, 4}) {
            client.run(minecraft -> minecraft.options.guiScale().set(scale));
            client.settle();
            client.picture("gui_scale_" + scale);
        }
        client.run(minecraft -> minecraft.options.guiScale().set(0));
        for (int[] size : new int[][]{{1280, 720}, {1900, 800}, {854, 480}}) {
            String name = "_" + size[0] + "x" + size[1];
            client.resize(size[0], size[1]);
            client.show(minecraft -> new TitleScreen());
            client.picture("title" + name);
            client.show(minecraft -> new WelcomeScreen());
            client.picture("welcome" + name);
            client.show(minecraft -> new LullvaneSettingsScreen(new TitleScreen()));
            client.picture("settings" + name);
            client.show(minecraft -> lost("disconnect.timeout"));
            client.picture("lost" + name);
        }
        client.resize(1920, 1080);
    }

    private static DisconnectedScreen lost(String reason) {
        return new DisconnectedScreen(new TitleScreen(), Component.translatable("disconnect.lost"), Component.translatable(reason));
    }

    /** As from an entry in the server list. */
    private static void connect(TestClient client, String address) throws InterruptedException {
        client.run(minecraft -> ConnectScreen.startConnecting(new TitleScreen(), minecraft, ServerAddress.parseString(address),
            new ServerData(address, address, ServerData.Type.OTHER), false, null));
        client.waitForScreen(ConnectScreen.class);
        client.settle();
    }

    private static void joining(TestClient client) throws InterruptedException {
        client.show(minecraft -> new TitleScreen());
        client.click("lullvane.title.join");
        client.waitForScreen(ConnectScreen.class);
        client.moveMouseAway();
        client.settle();
        client.picture("connecting");

        client.run(Minecraft::reloadResourcePacks);
        client.sleep(1500);
        client.picture("connecting_resource_pack");
        client.waitForScreen(ConnectScreen.class);
        client.hover("gui.cancel");
        client.picture("connecting_cancel");
        client.clickHere();
        client.waitForScreen(LullvaneTitleScreen.class);

        connect(client, "play.lullvane.com.example.org");
        check(client.ask(minecraft -> JoinScreens.layerOf(minecraft.screen) == null), "Our photo on the way to another server");
        client.picture("connecting_elsewhere");
        client.click("gui.cancel");
        client.waitForScreen(LullvaneTitleScreen.class);
        connect(client, "lullvane.com");
        check(client.ask(minecraft -> JoinScreens.layerOf(minecraft.screen) != null), "No photo on the way to lullvane.com");
        client.picture("connecting_short_address");
        client.click("gui.cancel");
        client.waitForScreen(LullvaneTitleScreen.class);

        client.show(minecraft -> new ReceivingLevelScreen(() -> false, ReceivingLevelScreen.Reason.OTHER));
        client.picture("terrain");
        client.show(minecraft -> lost("multiplayer.disconnect.server_shutdown"));
        client.picture("lost");
        client.click("gui.toTitle");
        client.waitForScreen(LullvaneTitleScreen.class);
        for (int i = 1; i <= 6; i++) {
            // Long enough for a new trip, and with it a new photo
            client.sleep(5500);
            client.show(minecraft -> new ReceivingLevelScreen(() -> false, ReceivingLevelScreen.Reason.OTHER));
            client.picture("place_" + i);
            client.show(minecraft -> new TitleScreen());
        }
        client.show(minecraft -> new JoinMultiplayerScreen(new TitleScreen()));
        client.picture("server_list");
    }

    private static void reloading(TestClient client) throws InterruptedException {
        client.show(minecraft -> new TitleScreen());
        client.run(Minecraft::reloadResourcePacks);
        for (int i = 1; i <= 4; i++) {
            client.sleep(150);
            client.picture("reload_" + i);
        }
        client.waitForScreen(LullvaneTitleScreen.class);
    }

    /** The parts that need a world: the profiles, the reported keys, the sprint key on a horse and the hotspots. */
    private void world(TestClient client) throws InterruptedException {
        Map<String, String> shaders = shaderSettings();
        client.run(ScreenTour::createWorld);
        client.waitUntil("the world", minecraft -> minecraft.player != null && minecraft.screen == null && minecraft.getOverlay() == null);
        client.run(minecraft -> minecraft.options.hideGui = true);
        client.sleep(8000);
        client.picture("world");
        for (GraphicsProfile profile : GraphicsProfile.values()) {
            client.run(profile::apply);
            client.settle();
            check(client.ask(minecraft -> profile.matches(minecraft.options)), profile + " does not match its own settings");
        }
        check(shaders.equals(shaderSettings()), "The shader settings have changed");

        check(receivedKeys != null, "The server did not get the keys");
        check(receivedKeys.keys().stream().anyMatch(key -> key.binding().equals("key.inventory") && key.key().equals("key.keyboard.e")),
            "The server got the wrong keys: " + receivedKeys);
        sprintKey(client);
        hotspot(client);
    }

    /** The sprint key on another key than usual: the server hears nothing of it on foot, and every press on a horse. */
    private void sprintKey(TestClient client) throws InterruptedException {
        client.run(minecraft -> {
            minecraft.options.keyShift.setKey(InputConstants.Type.KEYSYM.getOrCreate(GLFW.GLFW_KEY_C));
            minecraft.options.keySprint.setKey(InputConstants.Type.KEYSYM.getOrCreate(GLFW.GLFW_KEY_LEFT_SHIFT));
            KeyMapping.resetMapping();
        });
        client.key(GLFW.GLFW_KEY_LEFT_SHIFT, true);
        client.sleep(1000);
        check(new SprintPayload(false).equals(receivedSprint), "On foot the server heard " + receivedSprint);
        client.key(GLFW.GLFW_KEY_LEFT_SHIFT, false);

        client.run(minecraft -> minecraft.getSingleplayerServer().execute(() -> {
            ServerPlayer player = minecraft.getSingleplayerServer().getPlayerList().getPlayers().getFirst();
            Horse horse = EntityType.HORSE.spawn(player.serverLevel(), player.blockPosition(), MobSpawnType.COMMAND);
            horse.setTamed(true);
            player.startRiding(horse, true);
        }));
        client.waitUntil("the horse", minecraft -> minecraft.player.isPassenger());
        for (boolean pressed : new boolean[] {true, false, true}) {
            client.key(GLFW.GLFW_KEY_LEFT_SHIFT, pressed);
            client.sleep(1000);
            check(new SprintPayload(pressed).equals(receivedSprint), "In the saddle the server heard " + receivedSprint);
        }
        client.run(minecraft -> minecraft.getSingleplayerServer().execute(() ->
            minecraft.getSingleplayerServer().getPlayerList().getPlayers().getFirst().stopRiding()));
        client.waitUntil("the ground", minecraft -> !minecraft.player.isPassenger());
        client.sleep(1000);
        check(new SprintPayload(false).equals(receivedSprint), "After getting off the server heard " + receivedSprint);
        client.key(GLFW.GLFW_KEY_LEFT_SHIFT, false);
    }

    /** A bookmark beside a chest: it lights up under the mouse, and a click on it takes the item out of its slot. */
    private static void hotspot(TestClient client) throws InterruptedException {
        client.run(minecraft -> minecraft.getSingleplayerServer().execute(() -> {
            ServerPlayer player = minecraft.getSingleplayerServer().getPlayerList().getPlayers().getFirst();
            SimpleContainer container = new SimpleContainer(27);
            container.setItem(BOOKMARK_SLOT, new ItemStack(Items.BELL));
            player.openMenu(new SimpleMenuProvider((id, inventory, owner) -> ChestMenu.threeRows(id, inventory, container),
                Component.literal("Journal")));
            ServerPlayNetworking.send(player, new HotspotsPayload(List.of(new HotspotsPayload.Hotspot(BOOKMARK_SLOT,
                new ScreenRectangle(-80, 35, 70, 18), new ScreenRectangle(-80, 35, 70, 18)))));
        }));
        client.waitForScreen(ContainerScreen.class);
        client.run(minecraft -> {
            double scale = minecraft.getWindow().getGuiScale();
            ContainerScreen screen = (ContainerScreen) minecraft.screen;
            TestClient.moveMouse(minecraft, ((screen.width - 176) / 2 - 45) * scale, ((screen.height - 166) / 2 + 44) * scale);
        });
        client.settle();
        client.picture("hotspot");
        client.clickHere();
        client.sleep(500);
        check(client.ask(minecraft -> minecraft.player.containerMenu.getCarried().is(Items.BELL)), "The click did not reach the slot");
    }

    private static void createWorld(Minecraft minecraft) {
        LevelSettings settings = new LevelSettings("Screen tour", GameType.CREATIVE, false, Difficulty.PEACEFUL, true, new GameRules(),
            WorldDataConfiguration.DEFAULT);
        Screen parent = minecraft.screen;
        minecraft.createWorldOpenFlows().createFreshLevel("screen-tour", settings, new WorldOptions(1, false, false),
            WorldPresets::createNormalWorldDimensions, parent);
    }

    /** Everything Iris remembers, without the date in its files. */
    private static Map<String, String> shaderSettings() {
        Path game = FabricLoader.getInstance().getGameDir();
        Map<String, String> settings = new TreeMap<>();
        for (Path folder : List.of(game.resolve("config"), game.resolve("shaderpacks"))) {
            if (Files.isDirectory(folder)) {
                try (Stream<Path> files = Files.list(folder)) {
                    for (Path file : files.filter(ScreenTour::isShaderSetting).toList()) {
                        settings.put(file.toString(), Files.readAllLines(file, StandardCharsets.ISO_8859_1).stream()
                            .filter(line -> !line.startsWith("#")).collect(Collectors.joining("\n")));
                    }
                } catch (IOException e) {
                    throw new UncheckedIOException(e);
                }
            }
        }
        return settings;
    }

    private static boolean isShaderSetting(Path file) {
        String name = file.getFileName().toString();
        return name.equals("iris.properties") || name.endsWith(".txt");
    }

    private static void check(boolean condition, String message) {
        if (!condition) {
            throw new AssertionError(message);
        }
    }
}
