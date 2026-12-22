package com.lullvane.client.gui.widget;

import com.lullvane.client.gui.Glide;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.AbstractWidget;

/** How strongly a widget is lit: it fades in under the mouse, or when the keyboard reaches it. */
public final class Highlight {
    private static final float SPEED = 16;

    private final AbstractWidget widget;
    private final Glide glide = new Glide(SPEED);

    public Highlight(AbstractWidget widget) {
        this.widget = widget;
    }

    /** A widget also has the focus after a click; only the keyboard needs to see where it is. */
    static boolean hasKeyboardFocus(AbstractWidget widget) {
        return widget.isFocused() && Minecraft.getInstance().getLastInputType().isKeyboard();
    }

    public float next(float partialTick) {
        boolean lit = widget.isActive() && (widget.isHovered() || hasKeyboardFocus(widget));
        return glide.to(lit ? 1 : 0, partialTick);
    }
}
