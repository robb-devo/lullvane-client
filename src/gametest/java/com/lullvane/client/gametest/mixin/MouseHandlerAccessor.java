package com.lullvane.client.gametest.mixin;

import net.minecraft.client.MouseHandler;
import net.minecraft.client.input.MouseButtonInfo;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;
import org.spongepowered.asm.mixin.gen.Invoker;

/** Lets the tour use the mouse without having one. */
@Mixin(MouseHandler.class)
public interface MouseHandlerAccessor {
    @Accessor("xpos")
    void setX(double x);

    @Accessor("ypos")
    void setY(double y);

    @Invoker("onButton")
    void press(long window, MouseButtonInfo button, int action);
}
