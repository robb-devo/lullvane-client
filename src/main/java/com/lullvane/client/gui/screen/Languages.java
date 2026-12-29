package com.lullvane.client.gui.screen;

import com.lullvane.client.gui.WindowPixels;
import com.lullvane.client.gui.widget.ButtonStyle;
import com.lullvane.client.gui.widget.SegmentedChoice;
import com.lullvane.client.gui.widget.StyledButton;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.options.LanguageSelectScreen;
import net.minecraft.client.resources.language.LanguageInfo;
import net.minecraft.client.resources.language.LanguageManager;
import net.minecraft.network.chat.Component;

import java.util.List;

/** The languages Lullvane speaks itself. */
final class Languages {
    static final String ENGLISH = "en_us";
    static final String GERMAN = "de_de";

    private static final int MORE_HEIGHT = 40;

    private Languages() {
    }

    static String current() {
        return Minecraft.getInstance().getLanguageManager().getSelected();
    }

    /** Only the texts change, so there is no need to load all resources again as Minecraft's own list does. */
    static void select(String code) {
        Minecraft minecraft = Minecraft.getInstance();
        LanguageManager manager = minecraft.getLanguageManager();
        manager.setSelected(code);
        manager.onResourceManagerReload(minecraft.getResourceManager());
        minecraft.options.languageCode = code;
        minecraft.options.save();
    }

    /** @param afterChange rebuilds the screen with the new texts */
    static SegmentedChoice<String> choice(int x, int y, int width, Runnable afterChange) {
        return new SegmentedChoice<>(x, y, width, Component.translatable("options.language.title"), List.of(ENGLISH, GERMAN),
            Languages::nameOf, Languages::current, code -> {
                select(code);
                afterChange.run();
            });
    }

    /** The way to Minecraft's full list: next to the choice where there is room for it, below it otherwise. */
    static StyledButton moreButton(SegmentedChoice<String> choice, int right, Screen parent) {
        Minecraft minecraft = Minecraft.getInstance();
        Component label = Component.translatable("lullvane.language.more");
        int width = ButtonStyle.LINK.widthFor(label);
        int height = WindowPixels.px(MORE_HEIGHT);
        boolean room = choice.getRight() + width <= right;
        return new StyledButton(ButtonStyle.LINK, room ? choice.getRight() : choice.getX(),
            room ? choice.getBottom() - height : choice.getBottom(), width, height, label,
            () -> minecraft.gui.setScreen(new LanguageSelectScreen(parent, minecraft.options, minecraft.getLanguageManager())));
    }

    private static Component nameOf(String code) {
        LanguageInfo language = Minecraft.getInstance().getLanguageManager().getLanguage(code);
        return Component.literal(language == null ? code : language.name());
    }
}
