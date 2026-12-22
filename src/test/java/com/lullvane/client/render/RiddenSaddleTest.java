package com.lullvane.client.render;

import org.joml.Quaternionf;
import org.joml.Vector3f;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class RiddenSaddleTest {
    private static final float DEGREE = (float) Math.PI / 180;

    private static Quaternionf saddle(float heading, float pitch, float roll) {
        return new Quaternionf().rotationYXZ(heading * DEGREE, pitch * DEGREE, roll * DEGREE);
    }

    @Test
    void aLevelSaddleLeavesTheRiderUpright() {
        for (int heading = -180; heading < 180; heading += 15) {
            Vector3f up = RiddenSaddle.tilt(saddle(heading, 0, 0)).transform(new Vector3f(0, 1, 0));
            Vector3f ahead = RiddenSaddle.tilt(saddle(heading, 0, 0)).transform(new Vector3f(0, 0, 1));
            assertEquals(0, up.distance(0, 1, 0), 1.0E-4);
            assertEquals(0, ahead.distance(0, 0, 1), 1.0E-4);
        }
    }

    @Test
    void theRiderPointsWhereTheSaddlePointsInEveryAngleOfARoll() {
        for (int heading = -170; heading < 180; heading += 35) {
            for (int pitch = -60; pitch <= 60; pitch += 30) {
                for (int roll = -180; roll <= 180; roll += 10) {
                    Quaternionf saddle = saddle(heading, pitch, roll);
                    Quaternionf rider = RiddenSaddle.tilt(saddle).rotateY(heading * DEGREE);
                    for (Vector3f axis : new Vector3f[] {new Vector3f(0, 1, 0), new Vector3f(0, 0, 1)}) {
                        Vector3f expected = saddle.transform(new Vector3f(axis));
                        assertEquals(0, rider.transform(new Vector3f(axis)).distance(expected), 1.0E-3);
                    }
                }
            }
        }
    }

    @Test
    void theViewGoesRoundInARollAndStaysLevelInATurn() {
        assertEquals(0, RiddenSaddle.viewRoll(saddle(40, 10, 25)) / DEGREE, 1);
        assertEquals(180, Math.abs(RiddenSaddle.viewRoll(saddle(40, 10, 180)) / DEGREE), 0.1);
        float last = 0;
        for (int roll = 0; roll <= 360; roll += 5) {
            float view = -RiddenSaddle.viewRoll(saddle(40, 10, roll)) / DEGREE;
            float step = (view - last + 540) % 360 - 180;
            assertEquals(5, step, 5.1, "at " + roll);
            last = view;
        }
    }
}
