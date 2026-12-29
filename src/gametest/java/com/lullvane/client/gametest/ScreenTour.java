package com.lullvane.client.gametest;

import com.lullvane.client.config.LullvaneConfig;
import com.lullvane.client.graphics.GraphicsProfile;
import com.lullvane.client.gui.loading.JoinScreens;
import com.lullvane.client.gui.screen.LullvaneSettingsScreen;
import com.lullvane.client.gui.screen.LullvaneTitleScreen;
import com.lullvane.client.gui.screen.WelcomeScreen;
import com.lullvane.client.network.AreaClickPayload;
import com.lullvane.client.network.AreasPayload;
import com.lullvane.client.network.EffectPayload;
import com.lullvane.client.network.HotspotsPayload;
import com.lullvane.client.network.IdleCameraPayload;
import com.lullvane.client.network.KeyBindingsPayload;
import com.lullvane.client.network.ModVersionPayload;
import com.lullvane.client.network.SprintPayload;
import com.lullvane.client.render.AimedWeapon;
import com.lullvane.client.render.IdleCamera;
import com.lullvane.client.snow.DeepSnow;
import com.lullvane.client.sound.CaveEcho;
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
import net.minecraft.client.gui.screens.LevelLoadingScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.gui.screens.inventory.ContainerScreen;
import net.minecraft.client.gui.screens.multiplayer.JoinMultiplayerScreen;
import net.minecraft.client.multiplayer.LevelLoadTracker;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.client.multiplayer.resolver.ServerAddress;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Difficulty;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.animal.equine.Horse;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.LevelSettings;
import net.minecraft.world.level.WorldDataConfiguration;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ButtonBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.AttachFace;
import net.minecraft.world.level.levelgen.WorldOptions;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import org.joml.Quaternionf;
import org.joml.Vector3f;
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
import java.util.Set;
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
    private volatile ModVersionPayload receivedVersion;
    private volatile AreaClickPayload receivedClick;
    private volatile IdleCameraPayload receivedIdle;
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
            ServerPlayNetworking.registerGlobalReceiver(ModVersionPayload.TYPE, (payload, context) -> receivedVersion = payload);
            ServerPlayNetworking.registerGlobalReceiver(AreaClickPayload.TYPE, (payload, context) -> receivedClick = payload);
            ServerPlayNetworking.registerGlobalReceiver(IdleCameraPayload.TYPE, (payload, context) -> receivedIdle = payload);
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
        preloadedPacks();
        world(client);
    }

    private static void firstStart(TestClient client) throws InterruptedException {
        client.waitUntil("the loading screen", minecraft -> minecraft.gui.overlay() != null);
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
        client.scroll(-4);
        client.settle();
        client.picture("settings_menu_below");
        client.scroll(20);
        client.settle();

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
            client.run(minecraft -> ((LullvaneSettingsScreen) minecraft.gui.screen()).open(page));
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
        check(client.ask(minecraft -> JoinScreens.layerOf(minecraft.gui.screen()) == null), "Our photo on the way to another server");
        client.picture("connecting_elsewhere");
        client.click("gui.cancel");
        client.waitForScreen(LullvaneTitleScreen.class);
        connect(client, "lullvane.com");
        check(client.ask(minecraft -> JoinScreens.layerOf(minecraft.gui.screen()) != null), "No photo on the way to lullvane.com");
        client.picture("connecting_short_address");
        client.click("gui.cancel");
        client.waitForScreen(LullvaneTitleScreen.class);

        client.show(minecraft -> new LevelLoadingScreen(new LevelLoadTracker(), LevelLoadingScreen.Reason.OTHER));
        client.picture("terrain");
        client.show(minecraft -> lost("multiplayer.disconnect.server_shutdown"));
        client.picture("lost");
        client.click("gui.toTitle");
        client.waitForScreen(LullvaneTitleScreen.class);
        for (int i = 1; i <= 6; i++) {
            // Long enough for a new trip, and with it a new photo
            client.sleep(5500);
            client.show(minecraft -> new LevelLoadingScreen(new LevelLoadTracker(), LevelLoadingScreen.Reason.OTHER));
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

    /** The parts that need a world: the profiles, what the server hears, and what it can show. */
    private void world(TestClient client) throws InterruptedException {
        Map<String, String> shaders = shaderSettings();
        client.run(ScreenTour::createWorld);
        client.waitUntil("the world", minecraft -> minecraft.player != null && minecraft.gui.screen() == null && minecraft.gui.overlay() == null);
        client.run(minecraft -> hideHud(minecraft, true));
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
        check(receivedVersion != null && !receivedVersion.version().isEmpty(), "The server did not hear the mod's version");
        cameraShake(client);
        idleCamera(client);
        caveEcho(client);
        deepSnow(client);
        aiming(client);
        sprintKey(client);
        hotspot(client);
        area(client);
    }

    private static void hideHud(Minecraft minecraft, boolean hidden) {
        if (minecraft.gui.hud.isHidden() != hidden) {
            minecraft.gui.hud.toggle();
        }
    }

    private static void send(Minecraft minecraft, CustomPacketPayload payload) {
        minecraft.getSingleplayerServer().execute(() ->
            ServerPlayNetworking.send(minecraft.getSingleplayerServer().getPlayerList().getPlayers().getFirst(), payload));
    }

    /** The camera rolls while it trembles, and is level again afterwards. An effect from the future does nothing. */
    private static void cameraShake(TestClient client) throws InterruptedException {
        client.run(minecraft -> send(minecraft, new EffectPayload("from_the_future", 1, 20)));
        client.sleep(300);
        check(client.ask(ScreenTour::cameraRoll) < 1.0E-4, "The camera trembles without a reason");
        client.run(minecraft -> send(minecraft, new EffectPayload(EffectPayload.SHAKE, 1, 30)));
        client.waitUntil("the camera to tremble", minecraft -> cameraRoll(minecraft) > 1.0E-3);
        client.sleep(2500);
        check(client.ask(ScreenTour::cameraRoll) < 1.0E-4, "The camera did not come to rest");
    }

    private static double cameraRoll(Minecraft minecraft) {
        Quaternionf rotation = minecraft.gameRenderer.mainCamera().rotation();
        return Math.abs(rotation.transformUnit(new Vector3f(1, 0, 0)).y);
    }

    /** Out of the eyes, round the player, and back at the first key, or at once when the player is hurt or the server says so. */
    private void idleCamera(TestClient client) throws InterruptedException {
        client.run(minecraft -> {
            hideHud(minecraft, false);
            minecraft.player.setXRot(10);
        });
        client.settle();
        client.picture("idle_before");
        beginIdleCamera(client);
        for (int i = 1; i <= 8; i++) {
            client.sleep(500);
            client.picture("idle_out_" + i);
        }
        client.sleep(8000);
        client.picture("idle_round");
        check(client.ask(ScreenTour::cameraDistance) > 1.5, "The camera is still near the eyes");
        check(client.ask(minecraft -> minecraft.gameRenderer.mainCamera().isDetached()), "The player is not drawn");
        client.key(InputConstants.KEY_F2, true);
        client.key(InputConstants.KEY_F2, false);
        check(client.ask(minecraft -> IdleCamera.isOn()), "A screenshot has ended it");

        client.key(InputConstants.KEY_X, true);
        client.key(InputConstants.KEY_X, false);
        client.sleep(1500);
        checkOwnView(client, "a key");
        check(new IdleCameraPayload(false).equals(receivedIdle), "The server does not know that the player is back");
        client.picture("idle_after");

        beginIdleCamera(client);
        client.sleep(3000);
        client.run(minecraft -> minecraft.player.hurtTime = 10);
        client.sleep(300);
        checkOwnView(client, "a blow");
        client.run(minecraft -> minecraft.player.hurtTime = 0);

        beginIdleCamera(client);
        client.sleep(3000);
        client.run(minecraft -> send(minecraft, new IdleCameraPayload(false)));
        client.waitUntil("the server's word", minecraft -> !IdleCamera.isOn());
        client.sleep(100);
        checkOwnView(client, "the server");

        client.run(minecraft -> LullvaneConfig.get().idleCamera = false);
        client.run(minecraft -> send(minecraft, new IdleCameraPayload(true)));
        client.sleep(1000);
        checkOwnView(client, "the switch");
        client.run(minecraft -> LullvaneConfig.get().idleCamera = true);
    }

    private static void beginIdleCamera(TestClient client) throws InterruptedException {
        client.run(minecraft -> send(minecraft, new IdleCameraPayload(true)));
        client.waitUntil("the idle camera", minecraft -> IdleCamera.isOn());
    }

    private static double cameraDistance(Minecraft minecraft) {
        return minecraft.gameRenderer.mainCamera().position().distanceTo(minecraft.player.getEyePosition());
    }

    private static void checkOwnView(TestClient client, String reason) {
        check(client.ask(minecraft -> !IdleCamera.hidesHand() && cameraDistance(minecraft) < 0.05
            && !minecraft.gameRenderer.mainCamera().isDetached()), "The player does not have their own view back after " + reason);
    }

    /** Silence in the open, an answer in a hall of stone, and silence again when the hall is gone or the switch is off. */
    private static void caveEcho(TestClient client) throws InterruptedException {
        if (!client.ask(minecraft -> CaveEcho.isAvailable())) {
            LOGGER.warn("No sound device with effects here: the echo was not tested");
            return;
        }
        check(client.ask(minecraft -> CaveEcho.level()) == 0, "An echo in the open");
        client.run(minecraft -> {
            minecraft.options.getSoundSourceOptionInstance(SoundSource.MASTER).set(0.05);
            hall(minecraft, Blocks.STONE.defaultBlockState());
        });
        client.waitUntil("the echo of the hall", minecraft -> CaveEcho.level() > 0.5F);
        client.run(minecraft -> minecraft.level.playLocalSound(minecraft.player.blockPosition(), SoundEvents.ANVIL_LAND, SoundSource.BLOCKS, 1, 1, false));
        client.sleep(1500);
        client.run(minecraft -> LullvaneConfig.get().caveEcho = false);
        client.waitUntil("the switch", minecraft -> CaveEcho.level() == 0);
        client.run(minecraft -> LullvaneConfig.get().caveEcho = true);
        client.waitUntil("the switch back", minecraft -> CaveEcho.level() > 0.5F);
        client.run(minecraft -> hall(minecraft, Blocks.AIR.defaultBlockState()));
        client.waitUntil("the open", minecraft -> CaveEcho.level() == 0);
        client.run(minecraft -> minecraft.options.getSoundSourceOptionInstance(SoundSource.MASTER).set(0.0));
    }

    /** Walls and a roof round the player, 21 blocks wide. */
    private static void hall(Minecraft minecraft, BlockState wall) {
        minecraft.getSingleplayerServer().execute(() -> {
            ServerPlayer player = minecraft.getSingleplayerServer().getPlayerList().getPlayers().getFirst();
            BlockPos middle = player.blockPosition();
            for (BlockPos block : BlockPos.betweenClosed(middle.offset(-10, 0, -10), middle.offset(10, 10, 10))) {
                if (Math.abs(block.getX() - middle.getX()) == 10 || Math.abs(block.getZ() - middle.getZ()) == 10
                    || block.getY() - middle.getY() == 10) {
                    player.level().setBlockAndUpdate(block, wall);
                }
            }
        });
    }

    /** A field of snow as a server lays it, with looks of this tour's own: walking through it leaves tracks, and the switch takes them away. */
    private static void deepSnow(TestClient client) throws InterruptedException {
        client.run(minecraft -> minecraft.getSingleplayerServer().execute(() -> snowField(minecraft)));
        client.sleep(3000);
        check(client.ask(minecraft -> DeepSnow.trackedBlocks()) == 0, "Tracks before anybody has walked");
        client.run(minecraft -> hideHud(minecraft, true));
        client.picture("snow_untouched");
        walk(client, -90, 1200, false);
        walk(client, 180, 700, true);
        client.picture("snow_running");
        walk(client, 90, 1500, true);
        client.run(minecraft -> minecraft.getSingleplayerServer().execute(() -> {
            ServerPlayer player = minecraft.getSingleplayerServer().getPlayerList().getPlayers().getFirst();
            player.teleportTo(player.level(), player.getX(), player.getY() + 6, player.getZ(), Set.of(), 0, 40, true);
        }));
        client.waitUntil("the ground", minecraft -> !minecraft.player.onGround());
        client.waitUntil("the landing", minecraft -> minecraft.player.onGround());
        client.sleep(100);
        client.picture("snow_landing");
        client.sleep(2000);
        int tracked = client.ask(minecraft -> DeepSnow.trackedBlocks());
        LOGGER.info("{} blocks of snow with tracks, {} frames a second", tracked, client.ask(Minecraft::getFps));
        check(tracked > 10, "Only " + tracked + " blocks with tracks");
        client.picture("snow_crater");
        client.run(minecraft -> {
            minecraft.player.getAbilities().flying = true;
            minecraft.player.setPos(minecraft.player.position().add(-1, 2.2, -1.5));
            minecraft.player.setDeltaMovement(0, 0, 0);
            minecraft.player.setYRot(-35);
            minecraft.player.setXRot(42);
        });
        client.sleep(3000);
        client.picture("snow_tracks");
        client.run(minecraft -> LullvaneConfig.get().deepSnow = false);
        client.sleep(3000);
        check(client.ask(minecraft -> DeepSnow.trackedBlocks()) == 0, "Tracks without the switch");
        client.picture("snow_switched_off");
        client.run(minecraft -> {
            LullvaneConfig.get().deepSnow = true;
            minecraft.player.getAbilities().flying = false;
            hideHud(minecraft, false);
        });
        client.settle();
    }

    private static void walk(TestClient client, float yaw, int millis, boolean sprinting) throws InterruptedException {
        client.run(minecraft -> {
            minecraft.player.setYRot(yaw);
            minecraft.player.setXRot(35);
            minecraft.options.keyUp.setDown(true);
            minecraft.options.keySprint.setDown(sprinting);
        });
        client.sleep(millis);
        client.run(minecraft -> {
            minecraft.options.keyUp.setDown(false);
            minecraft.options.keySprint.setDown(false);
        });
    }

    /** Level ground with deep snow, and a trodden way through it like the server's. */
    private static void snowField(Minecraft minecraft) {
        ServerPlayer player = minecraft.getSingleplayerServer().getPlayerList().getPlayers().getFirst();
        BlockPos middle = player.blockPosition();
        for (BlockPos block : BlockPos.betweenClosed(middle.offset(-14, -1, -14), middle.offset(14, 8, 14))) {
            BlockState state = Blocks.AIR.defaultBlockState();
            if (block.getY() < middle.getY()) {
                state = Blocks.SNOW_BLOCK.defaultBlockState();
            } else if (block.getY() == middle.getY()) {
                Block snow = block.getZ() == middle.getZ() + 4 ? Blocks.ACACIA_BUTTON : Blocks.BIRCH_BUTTON;
                state = snow.defaultBlockState().setValue(ButtonBlock.FACE, AttachFace.FLOOR).setValue(ButtonBlock.POWERED, true);
            }
            player.level().setBlock(block, state, Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
        }
        player.teleportTo(middle.getX() + 0.5, middle.getY(), middle.getZ() + 0.5);
    }

    /** With sights at the eye the mouse is slower, and only then. */
    private static void aiming(TestClient client) throws InterruptedException {
        ItemStack weapon = new ItemStack(Items.STICK);
        CompoundTag tags = new CompoundTag();
        tags.putFloat("lullvane:zoom", 3);
        CompoundTag data = new CompoundTag();
        data.put("PublicBukkitValues", tags);
        weapon.set(DataComponents.CUSTOM_DATA, CustomData.of(data));
        check(client.ask(AimedWeapon::mouseSpeed) == 1, "The mouse is slow without a weapon");
        client.run(minecraft -> minecraft.player.setItemInHand(InteractionHand.MAIN_HAND, weapon));
        check(client.ask(AimedWeapon::mouseSpeed) < 0.5, "The mouse is as fast as ever while aiming");
        client.run(minecraft -> minecraft.player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY));
        check(client.ask(AimedWeapon::mouseSpeed) == 1, "The mouse stays slow after aiming");
    }

    /** The sprint key on another key than usual: the server hears nothing of it on foot, and every press on a horse. */
    private void sprintKey(TestClient client) throws InterruptedException {
        client.run(minecraft -> {
            minecraft.options.keyShift.setKey(InputConstants.Type.KEYBOARD.getOrCreate(InputConstants.KEY_C));
            minecraft.options.keySprint.setKey(InputConstants.Type.KEYBOARD.getOrCreate(InputConstants.KEY_LSHIFT));
            KeyMapping.resetMapping();
        });
        client.key(InputConstants.KEY_LSHIFT, true);
        client.sleep(1000);
        check(new SprintPayload(false).equals(receivedSprint), "On foot the server heard " + receivedSprint);
        client.key(InputConstants.KEY_LSHIFT, false);

        client.run(minecraft -> minecraft.getSingleplayerServer().execute(() -> {
            ServerPlayer player = minecraft.getSingleplayerServer().getPlayerList().getPlayers().getFirst();
            Horse horse = EntityTypes.HORSE.spawn(player.level(), player.blockPosition(), EntitySpawnReason.COMMAND);
            horse.setTamed(true);
            player.startRiding(horse, true, true);
        }));
        client.waitUntil("the horse", minecraft -> minecraft.player.isPassenger());
        for (boolean pressed : new boolean[] {true, false, true}) {
            client.key(InputConstants.KEY_LSHIFT, pressed);
            client.sleep(1000);
            check(new SprintPayload(pressed).equals(receivedSprint), "In the saddle the server heard " + receivedSprint);
        }
        client.run(minecraft -> minecraft.getSingleplayerServer().execute(() ->
            minecraft.getSingleplayerServer().getPlayerList().getPlayers().getFirst().stopRiding()));
        client.waitUntil("the ground", minecraft -> !minecraft.player.isPassenger());
        client.sleep(1000);
        check(new SprintPayload(false).equals(receivedSprint), "After getting off the server heard " + receivedSprint);
        client.key(InputConstants.KEY_LSHIFT, false);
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
            ContainerScreen screen = (ContainerScreen) minecraft.gui.screen();
            TestClient.moveMouse(minecraft, ((screen.width - 176) / 2 - 45) * scale, ((screen.height - 166) / 2 + 44) * scale);
        });
        client.settle();
        client.picture("hotspot");
        client.clickHere();
        client.sleep(500);
        check(client.ask(minecraft -> minecraft.player.containerMenu.getCarried().is(Items.BELL)), "The click did not reach the slot");
    }

    /** An area without a slot: it lights up, says what it is, and the server hears of the click. */
    private void area(TestClient client) throws InterruptedException {
        client.run(minecraft -> minecraft.player.closeContainer());
        client.sleep(500);
        client.run(minecraft -> minecraft.getSingleplayerServer().execute(() -> {
            ServerPlayer player = minecraft.getSingleplayerServer().getPlayerList().getPlayers().getFirst();
            player.openMenu(new SimpleMenuProvider((id, inventory, owner) -> ChestMenu.threeRows(id, inventory, new SimpleContainer(27)),
                Component.literal("Journal")));
            ScreenRectangle place = new ScreenRectangle(-80, 35, 70, 18);
            ServerPlayNetworking.send(player, new AreasPayload(player.containerMenu.containerId,
                List.of(new AreasPayload.Area(7, place, place, 0x4CFFF4DC, 0xB4D9AE52, "\"Skills\""))));
        }));
        client.waitForScreen(ContainerScreen.class);
        client.run(minecraft -> {
            double scale = minecraft.getWindow().getGuiScale();
            ContainerScreen screen = (ContainerScreen) minecraft.gui.screen();
            TestClient.moveMouse(minecraft, ((screen.width - 176) / 2 - 45) * scale, ((screen.height - 166) / 2 + 44) * scale);
        });
        client.settle();
        client.picture("area");
        client.clickHere();
        client.sleep(500);
        int menu = client.ask(minecraft -> minecraft.player.containerMenu.containerId);
        check(new AreaClickPayload(menu, 7, 0, false).equals(receivedClick), "The server heard " + receivedClick);
    }

    /** What the title screen has loaded from the real network. Only a note in the log: it may be offline. */
    private static void preloadedPacks() {
        Path cache = FabricLoader.getInstance().getGameDir().resolve("downloads");
        if (!Files.isDirectory(cache)) {
            return;
        }
        try (Stream<Path> files = Files.walk(cache)) {
            for (Path file : files.filter(Files::isRegularFile).toList()) {
                LOGGER.info("Loaded ahead: {} ({} bytes)", cache.relativize(file), Files.size(file));
            }
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    private static void createWorld(Minecraft minecraft) {
        LevelSettings settings = new LevelSettings("Screen tour", GameType.CREATIVE,
            new LevelSettings.DifficultySettings(Difficulty.PEACEFUL, false, false), true, WorldDataConfiguration.DEFAULT);
        Screen parent = minecraft.gui.screen();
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
