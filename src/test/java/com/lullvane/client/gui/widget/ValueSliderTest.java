package com.lullvane.client.gui.widget;

import com.lullvane.client.gui.widget.ValueSlider.Range;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class ValueSliderTest {
    private static final Range FRAMERATE = new Range(10, 260, 10);

    @Test
    void snapsToSteps() {
        assertEquals(10, FRAMERATE.at(0));
        assertEquals(140, FRAMERATE.at(0.52));
        assertEquals(260, FRAMERATE.at(1));
    }

    @Test
    void staysInsideWhenTheMouseLeavesTheTrack() {
        assertEquals(10, FRAMERATE.at(-3));
        assertEquals(260, FRAMERATE.at(7));
    }

    @Test
    void everyStepHasItsOwnPlace() {
        for (int value = FRAMERATE.min(); value <= FRAMERATE.max(); value += FRAMERATE.step()) {
            assertEquals(value, FRAMERATE.at(FRAMERATE.position(value)));
        }
    }
}
