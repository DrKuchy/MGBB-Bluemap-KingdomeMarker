package me.dev.bluemapkingdommarker;

import java.util.ArrayList;
import java.util.List;
import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.World;

public class Kingdom {
    private final String label;
    private final Color color;
    private final List<Point> shape;

    public Kingdom(String label, Color color, List<Point> shape) {
        this.label = label;
        this.color = color;
        this.shape = shape;
    }

    public String getLabel() {
        return label;
    }

    public Color getColor() {
        return color;
    }

    public boolean contains(double x, double z) {
        if (shape.size() < 3) {
            return false;
        }

        boolean inside = false;
        int j = shape.size() - 1;

        for (int i = 0; i < shape.size(); i++) {
            Point p1 = shape.get(i);
            Point p2 = shape.get(j);

            if ((p1.z > z) != (p2.z > z)
                    && x < (p2.x - p1.x) * (z - p1.z) / (p2.z - p1.z) + p1.x) {
                inside = !inside;
            }
            j = i;
        }

        return inside;
    }

    public List<Location> getBoundaryLocations(World world, Location center, double maxDistance) {
        ArrayList<Location> locations = new ArrayList<>();
        if (shape.size() < 2) {
            return locations;
        }

        for (int i = 0; i < shape.size(); i++) {
            Point p1 = shape.get(i);
            Point p2 = shape.get((i + 1) % shape.size());

            double distance = Math.hypot(p2.x - p1.x, p2.z - p1.z);
            int steps = (int) Math.ceil(distance);

            for (int step = 0; step < steps; step++) {
                double ratio = (double) step / steps;
                double x = p1.x + ratio * (p2.x - p1.x);
                double z = p1.z + ratio * (p2.z - p1.z);
                Location target = new Location(world, x, center.getY(), z);

                if (center.distanceSquared(target) > maxDistance * maxDistance) {
                    continue;
                }

                int y = world.getHighestBlockYAt((int) Math.floor(x), (int) Math.floor(z)) + 1;
                locations.add(new Location(world, x, y + 0.1, z));
            }
        }

        return locations;
    }

    public static class Point {
        public double x;
        public double z;

        public Point(double x, double z) {
            this.x = x;
            this.z = z;
        }
    }
}
