package com.lullvane.client.gui.widget;

import com.lullvane.client.gui.Palette;
import com.lullvane.client.gui.TextStyle;
import com.lullvane.client.gui.WindowPixels;
import com.lullvane.client.server.LullvaneServer;
import com.lullvane.client.server.ServerStatus;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import org.jspecify.annotations.Nullable;

import java.util.function.Supplier;

/** "Join Lullvane", with the state of the server underneath. */
public final class JoinButton extends StyledButton {
    private static final int PADDING = 22;
    private static final int LINE_GAP = 11;
    private static final float SUBLINE_OPACITY = 0.72F;

    private final Supplier<@Nullable ServerStatus> status;

    /** @param status null when the player does not want it to be asked for */
    public JoinButton(int x, int y, int width, int height, Supplier<@Nullable ServerStatus> status, Runnable action) {
        super(ButtonStyle.FILLED, x, y, width, height, Component.translatable("lullvane.title.join"), action);
        this.status = status;
    }

    @Override
    protected void renderButton(GuiGraphicsExtractor graphics, int x, float highlight, float opacity) {
        ButtonStyle.FILLED.renderPlate(graphics, x, getY(), width, height, highlight, opacity);
        int gap = WindowPixels.px(LINE_GAP);
        int textHeight = TextStyle.HEADING.capitalHeight() + gap + TextStyle.BODY.capitalHeight();
        int left = x + WindowPixels.px(PADDING);
        int top = getY() + (height - textHeight) / 2;
        int room = width - 2 * WindowPixels.px(PADDING);
        TextStyle.HEADING.draw(graphics, TextStyle.HEADING.fit(getMessage(), room), left, top, Palette.fade(Palette.INK, opacity));

        top += TextStyle.HEADING.capitalHeight() + gap;
        TextStyle.BODY.draw(graphics, TextStyle.BODY.fit(describe(status.get()), room), left, top,
            Palette.fade(Palette.INK, SUBLINE_OPACITY * opacity));
    }

    private static Component describe(@Nullable ServerStatus status) {
        Component address = Component.literal(LullvaneServer.ADDRESS);
        if (status == null || status.state() == ServerStatus.State.ONLINE && status.players() == 0) {
            return address;
        }
        return switch (status.state()) {
            case CHECKING -> Component.translatable("lullvane.title.status.checking");
            case OFFLINE -> Component.translatable("lullvane.title.status.offline");
            case ONLINE -> Component.translatable("lullvane.title.status.online", status.players()).append(" · ").append(address);
        };
    }

    @Override
    protected MutableComponent createNarrationMessage() {
        return wrapDefaultNarrationMessage(CommonComponents.joinForNarration(getMessage(), describe(status.get())));
    }
}
