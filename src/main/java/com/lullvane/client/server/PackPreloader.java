package com.lullvane.client.server;

import com.lullvane.client.LullvaneClient;
import com.lullvane.client.config.LullvaneConfig;
import com.lullvane.client.gui.screen.LullvaneTitleScreen;
import com.google.common.hash.HashCode;
import com.google.common.hash.HashFunction;
import com.google.common.hash.Hashing;
import net.fabricmc.fabric.api.client.networking.v1.ClientLoginConnectionEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.resources.server.DownloadQueue;
import net.minecraft.util.HttpUtil;
import net.minecraft.util.Util;

import java.io.IOException;
import java.io.InputStreamReader;
import java.io.Reader;
import java.net.HttpURLConnection;
import java.net.URI;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.OptionalLong;
import java.util.Properties;
import java.util.UUID;
import java.util.concurrent.CancellationException;
import java.util.concurrent.CompletableFuture;
import java.util.stream.Stream;

/**
 * Loads the network's resource packs while the player is still in the title screen. They go through Minecraft's own download
 * queue into its own cache: whoever joins finds them there, or waits for the rest of a download that has already begun. The
 * server still says which packs it wants, and Minecraft checks every file against the hash that comes with that.
 */
public final class PackPreloader {
    /**
     * Plain HTTP, because this is the very address the server gives to Minecraft, and Minecraft files its packs by address.
     */
    private static final URI FOLDER = URI.create("http://" + LullvaneServer.ADDRESS + ":8088/");
    private static final URI MAIN = FOLDER.resolve("Aetherion_texturepack.zip");
    private static final URI SOUNDS = FOLDER.resolve("Aetherion_sounds.properties");
    /** Minecraft's own limit for a server's pack. */
    private static final int MAX_BYTES = 250 * 1024 * 1024;
    private static final int TIMEOUT_MILLIS = 10_000;
    /** The title screen opens again after every visit to another menu. */
    private static final long PAUSE_MILLIS = 10 * 60 * 1000;

    private static long nextCheck;
    private static volatile boolean stopped;

    private PackPreloader() {
    }

    public static void register() {
        ScreenEvents.AFTER_INIT.register((minecraft, screen, width, height) -> {
            if ((screen instanceof LullvaneTitleScreen || screen instanceof TitleScreen) && LullvaneConfig.get().preloadPack
                && Util.getMillis() >= nextCheck) {
                nextCheck = Util.getMillis() + PAUSE_MILLIS;
                start(minecraft);
            }
        });
        // Another server's pack must not wait for ours.
        ClientLoginConnectionEvents.INIT.register((listener, minecraft) -> stopped = !LullvaneServer.isDestination());
    }

    private static void start(Minecraft minecraft) {
        stopped = false;
        DownloadQueue queue = minecraft.getDownloadedPackSource().downloadQueue;
        DownloadQueue.BatchConfig config =
            new DownloadQueue.BatchConfig(sha1(), MAX_BYTES, Map.of(), minecraft.getProxy(), new Listener());
        CompletableFuture.supplyAsync(() -> missing(minecraft, queue.cacheDir), Util.ioPool())
            .thenCompose(packs -> queue.downloadBatch(config, packs))
            .exceptionally(error -> {
                LullvaneClient.LOGGER.debug("Could not load the resource pack ahead", error);
                return null;
            });
    }

    /** The hash that Minecraft names these files with. */
    @SuppressWarnings("deprecation")
    private static HashFunction sha1() {
        return Hashing.sha1();
    }

    /** What the server would send this player and the cache does not have. */
    private static Map<UUID, DownloadQueue.DownloadRequest> missing(Minecraft minecraft, Path cache) {
        Map<UUID, DownloadQueue.DownloadRequest> packs = new LinkedHashMap<>();
        try {
            UUID main = id(MAIN.toString());
            boolean newcomer = !Files.isDirectory(cache.resolve(main.toString()));
            if (!hasFileOfSize(cache.resolve(main.toString()), size(minecraft, MAIN.toURL()))) {
                packs.put(main, new DownloadQueue.DownloadRequest(MAIN.toURL(), null));
            }
            addSounds(packs, read(minecraft, SOUNDS.toURL()), cache, newcomer);
        } catch (IOException | IllegalArgumentException e) {
            LullvaneClient.LOGGER.debug("Could not ask for the resource packs", e);
        }
        return packs;
    }

    /** The sounds of the places everybody gets, of those the player has been to, and of the first one for a newcomer. */
    static void addSounds(Map<UUID, DownloadQueue.DownloadRequest> packs, Properties index, Path cache, boolean newcomer)
        throws IOException {
        for (String place : index.getProperty("places", "").split(",")) {
            String name = place.trim();
            String file = index.getProperty(name + ".file", "").trim();
            String sha1 = index.getProperty(name + ".sha1", "").trim();
            if (file.isEmpty() || sha1.isEmpty()) {
                continue;
            }
            UUID id = id("sounds:" + name);
            Path folder = cache.resolve(id.toString());
            boolean wanted = index.getProperty(name + ".servers", "").contains("*") || Files.isDirectory(folder)
                || newcomer && name.equals(index.getProperty("first", "").trim());
            if (wanted && !Files.exists(folder.resolve(sha1))) {
                packs.put(id, new DownloadQueue.DownloadRequest(FOLDER.resolve(file).toURL(), HashCode.fromString(sha1)));
            }
        }
    }

    /** The server gives its packs these ids, and Minecraft keeps each in a folder of that name. */
    private static UUID id(String name) {
        return UUID.nameUUIDFromBytes(("aetherion:" + name).getBytes(StandardCharsets.UTF_8));
    }

    /** The size tells well enough whether the pack is still the same. If it is ever wrong, joining loads the pack as always. */
    static boolean hasFileOfSize(Path folder, long size) throws IOException {
        if (!Files.isDirectory(folder)) {
            return false;
        }
        try (Stream<Path> files = Files.list(folder)) {
            for (Path file : files.toList()) {
                if (Files.size(file) == size) {
                    return true;
                }
            }
        }
        return false;
    }

    private static long size(Minecraft minecraft, URL url) throws IOException {
        HttpURLConnection connection = open(minecraft, url);
        connection.setRequestMethod("HEAD");
        try {
            long size = connection.getContentLengthLong();
            if (connection.getResponseCode() != HttpURLConnection.HTTP_OK || size <= 0) {
                throw new IOException("No resource pack at " + url);
            }
            return size;
        } finally {
            connection.disconnect();
        }
    }

    private static Properties read(Minecraft minecraft, URL url) throws IOException {
        Properties properties = new Properties();
        try (Reader reader = new InputStreamReader(open(minecraft, url).getInputStream(), StandardCharsets.UTF_8)) {
            properties.load(reader);
        }
        return properties;
    }

    private static HttpURLConnection open(Minecraft minecraft, URL url) throws IOException {
        HttpURLConnection connection = (HttpURLConnection) url.openConnection(minecraft.getProxy());
        connection.setConnectTimeout(TIMEOUT_MILLIS);
        connection.setReadTimeout(TIMEOUT_MILLIS);
        return connection;
    }

    /** Breaks the download off when nobody wants it any more. */
    private static final class Listener implements HttpUtil.DownloadProgressListener {
        private static void check() {
            if (stopped || !LullvaneConfig.get().preloadPack) {
                throw new CancellationException("No longer wanted");
            }
        }

        @Override
        public void requestStart() {
            check();
        }

        @Override
        public void downloadStart(OptionalLong size) {
        }

        @Override
        public void downloadedBytes(long bytes) {
            check();
        }

        @Override
        public void requestFinished(boolean success) {
        }
    }
}
