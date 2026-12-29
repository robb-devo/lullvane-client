package com.lullvane.client.graphics;

import com.mojang.blaze3d.systems.RenderSystem;

import java.util.List;
import java.util.Locale;
import java.util.regex.Pattern;

/** Picks a first graphics profile from the name the driver reports for the graphics card. */
public final class GraphicsCard {
    /** The first pattern found in the name decides. */
    private static final List<Rule> RULES = List.of(
        // No graphics card at all
        rule("llvmpipe|softpipe|swiftshader|microsoft basic", GraphicsProfile.MAX_FPS),
        // Integrated graphics of the last years, Apple's chips
        rule("\\biris\\b|\\bxe\\b|radeon(\\(tm\\))? graphics|vega \\d+ graphics|apple m\\d", GraphicsProfile.PERFORMANCE),
        // Older integrated graphics
        rule("intel(\\(r\\))? u?hd|uhd graphics", GraphicsProfile.MAX_FPS),
        // Gaming cards
        rule("\\brtx\\b|\\brx ?(6[6-9]|7\\d|9\\d)\\d\\d|\\barc(\\(tm\\))? ?(a7|b5|b7)\\d\\d", GraphicsProfile.BALANCED)
    );

    private GraphicsCard() {
    }

    public static GraphicsProfile recommendedProfile() {
        return recommendedProfile(RenderSystem.getDevice().getDeviceInfo().name());
    }

    static GraphicsProfile recommendedProfile(String renderer) {
        String name = renderer.toLowerCase(Locale.ROOT);
        return RULES.stream()
            .filter(rule -> rule.pattern.matcher(name).find())
            .map(Rule::profile)
            .findFirst()
            .orElse(GraphicsProfile.PERFORMANCE);
    }

    private static Rule rule(String pattern, GraphicsProfile profile) {
        return new Rule(Pattern.compile(pattern), profile);
    }

    private record Rule(Pattern pattern, GraphicsProfile profile) {
    }
}
