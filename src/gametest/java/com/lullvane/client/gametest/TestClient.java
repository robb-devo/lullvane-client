package com.lullvane.client.gametest;

import com.lullvane.client.gametest.mixin.MouseHandlerAccessor;
import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.blaze3d.platform.Window;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.events.ContainerEventHandler;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonInfo;
import net.minecraft.client.resources.language.I18n;

import java.time.Duration;
import java.util.Optional;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.Predicate;

/** Plays the game from a thread of its own, step by step, the way a player would. */
final class TestClient {
    private static final Duration PATIENCE = Duration.ofMinutes(5);
    private static final String PIXEL_WIDGETS = "com.lullvane.client.gui.widget";

    private final Minecraft minecraft = Minecraft.getInstance();
    private int pictures;

    int pictures() {
        return pictures;
    }

    <T> T ask(Function<Minecraft, T> question) {
        return minecraft.submit(() -> question.apply(minecraft)).join();
    }

    void run(Consumer<Minecraft> action) {
        minecraft.submit(() -> action.accept(minecraft)).join();
    }

    void sleep(int millis) throws InterruptedException {
        Thread.sleep(millis);
        // At least one new frame, however slow the computer is
        run(client -> { });
        Thread.sleep(1);
        run(client -> { });
    }

    void waitUntil(String what, Predicate<Minecraft> condition) throws InterruptedException {
        long end = System.nanoTime() + PATIENCE.toNanos();
        while (!ask(condition::test)) {
            if (System.nanoTime() > end) {
                throw new AssertionError("Still waiting for " + what);
            }
            Thread.sleep(20);
        }
    }

    void waitForScreen(Class<? extends Screen> type) throws InterruptedException {
        waitUntil(type.getSimpleName(), client -> type.isInstance(client.gui.screen()) && client.gui.overlay() == null);
    }

    void show(Function<Minecraft, Screen> screen) throws InterruptedException {
        run(client -> client.gui.setScreen(screen.apply(client)));
        settle();
    }

    /** Lets everything that glides or fades arrive. */
    void settle() throws InterruptedException {
        sleep(1200);
    }

    void picture(String name) {
        pictures++;
        String file = "%02d_%s.png".formatted(pictures, name);
        run(client -> Screenshot.grab(client.gameDirectory, file, client.gameRenderer.mainRenderTarget(), 1,
            message -> ScreenTour.LOGGER.info("{}", message.getString())));
    }

    /** Turns the wheel in the middle of the window, in the GUI units the game reports the mouse in. */
    void scroll(int notches) {
        run(client -> client.gui.screen().mouseScrolled(client.getWindow().getGuiScaledWidth() / 2.0,
            client.getWindow().getGuiScaledHeight() / 2.0, 0, notches));
    }

    /** Moves the mouse onto the widget with this text. */
    void hover(String key) throws InterruptedException {
        run(client -> {
            AbstractWidget widget = find(client.gui.screen(), I18n.get(key))
                .orElseThrow(() -> new AssertionError("No \"" + key + "\" on " + client.gui.screen()));
            boolean pixels = widget.getClass().getPackageName().equals(PIXEL_WIDGETS);
            double scale = pixels ? 1 : client.getWindow().getGuiScale();
            moveMouse(client, (widget.getX() + widget.getWidth() / 2.0) * scale, (widget.getY() + widget.getHeight() / 2.0) * scale);
        });
        sleep(400);
    }

    /** A click with the mouse on the widget with this text. */
    void click(String key) throws InterruptedException {
        hover(key);
        clickHere();
    }

    void clickHere() throws InterruptedException {
        run(client -> {
            press(client, InputConstants.PRESS);
            press(client, InputConstants.RELEASE);
        });
        sleep(100);
    }

    void key(int key, boolean pressed) throws InterruptedException {
        run(client -> client.keyboardHandler.keyPress(client.getWindow().handle(), pressed ? InputConstants.PRESS : InputConstants.RELEASE,
            new KeyEvent(key, 0, 0, false)));
        sleep(100);
    }

    void moveMouseAway() throws InterruptedException {
        run(client -> moveMouse(client, 0, 0));
        sleep(400);
    }

    /** @param x in pixels of the window */
    static void moveMouse(Minecraft client, double x, double y) {
        Window window = client.getWindow();
        MouseHandlerAccessor mouse = (MouseHandlerAccessor) client.mouseHandler;
        mouse.setX(x * window.getScreenWidth() / window.getWidth());
        mouse.setY(y * window.getScreenHeight() / window.getHeight());
    }

    private static void press(Minecraft client, int action) {
        ((MouseHandlerAccessor) client.mouseHandler).press(client.getWindow().handle(), new MouseButtonInfo(InputConstants.MOUSE_BUTTON_LEFT, 0), action);
    }

    void resize(int width, int height) throws InterruptedException {
        run(client -> client.getWindow().setWindowed(width, height));
        waitUntil("the new window size", client -> client.getWindow().getWidth() == width && client.getWindow().getHeight() == height);
        settle();
    }

    private static Optional<AbstractWidget> find(ContainerEventHandler parent, String text) {
        for (GuiEventListener child : parent.children()) {
            if (child instanceof AbstractWidget widget && widget.getMessage().getString().equals(text)) {
                return Optional.of(widget);
            }
            Optional<AbstractWidget> inside = child instanceof ContainerEventHandler container ? find(container, text) : Optional.empty();
            if (inside.isPresent()) {
                return inside;
            }
        }
        return Optional.empty();
    }
}
