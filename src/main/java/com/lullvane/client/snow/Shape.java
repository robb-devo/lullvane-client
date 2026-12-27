package com.lullvane.client.snow;

/** What presses into the snow, seen from above. */
interface Shape {
    float PIXELS = SnowLook.SIZE;

    /** How far it goes from its middle, in blocks. */
    double reach();

    /** @return pixels the snow goes down here, or up where it is above 0 */
    float change(double x, double z);

    /** @return from 0 to 1, how much the mod's own track counts here */
    float known(double x, double z);

    /** Where somebody has waded through: nothing but the knowledge of it. */
    static Shape trail(double radius) {
        return new Shape() {
            @Override
            public double reach() {
                return radius;
            }

            @Override
            public float change(double x, double z) {
                return 0;
            }

            @Override
            public float known(double x, double z) {
                return (float) Math.clamp((radius - Math.hypot(x, z)) / 0.3, 0, 1);
            }
        };
    }

    /**
     * A foot: a hollow with a flat floor, a little deeper at heel and toe, and round it the snow it has pushed away.
     *
     * @param yaw the way it points, as an angle from the x axis
     * @param drag how far behind it the snow is torn open, for whoever runs
     */
    static Shape foot(double yaw, double length, double width, float depth, double drag) {
        double cos = Math.cos(yaw);
        double sin = Math.sin(yaw);
        double rim = 2.6 / PIXELS;
        return new Shape() {
            @Override
            public double reach() {
                return length + drag + rim;
            }

            @Override
            public float change(double x, double z) {
                double along = x * cos + z * sin;
                double across = z * cos - x * sin;
                double behind = Math.clamp((-along - length * 0.5) / Math.max(drag, 1.0E-6), 0, 1);
                double from = along < 0 ? length + drag : length;
                double narrow = width * (1 - 0.45 * behind);
                double part = Math.pow(Math.pow(Math.abs(along / from), 3) + Math.pow(Math.abs(across / narrow), 3), 1 / 3.0);
                double outside = (part - 1) * Math.min(from, narrow);
                if (outside >= 0) {
                    return outside > rim ? 0 : (float) (1.3 * Math.sin(Math.PI * Math.clamp(outside / rim, 0, 1)));
                }
                double heel = 0.82 + 0.18 * Math.min(1, Math.abs(along) / length);
                double wall = Math.min(1, -outside * PIXELS / 1.2 + 0.35);
                return (float) (-depth * heel * wall * (1 - 0.6 * behind));
            }

            @Override
            public float known(double x, double z) {
                return 0;
            }
        };
    }

    /** Something heavy came down: a bowl with an uneven edge and a bank round it. */
    static Shape crater(double radius, float depth, double turn) {
        return new Shape() {
            @Override
            public double reach() {
                return radius * 1.65;
            }

            @Override
            public float change(double x, double z) {
                double part = part(x, z);
                if (part < 1) {
                    return (float) (-depth * Math.min(1, (1 - part * part) * 1.7));
                }
                return part > 1.5 ? 0 : (float) (1.7 * Math.sin(Math.PI * (part - 1) / 0.5));
            }

            @Override
            public float known(double x, double z) {
                return (float) Math.clamp((1.6 - part(x, z)) / 0.3, 0, 1);
            }

            private double part(double x, double z) {
                double angle = Math.atan2(z, x) + turn;
                return Math.hypot(x, z) / (radius * (0.92 + 0.09 * Math.sin(3 * angle) + 0.06 * Math.sin(7 * angle + 1)));
            }
        };
    }
}
