/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  org.bukkit.Color
 *  org.bukkit.Location
 *  org.bukkit.World
 */
package de.deinserver.bluemapkingdommarker;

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
        return this.label;
    }

    public Color getColor() {
        return this.color;
    }

    public boolean contains(double x, double z) {
        if (this.shape.size() < 3) {
            return false;
        }
        boolean inside = false;
        int i = 0;
        int j = this.shape.size() - 1;
        while (i < this.shape.size()) {
            Point p1 = this.shape.get(i);
            Point p2 = this.shape.get(j);
            if (p1.z > z != p2.z > z && x < (p2.x - p1.x) * (z - p1.z) / (p2.z - p1.z) + p1.x) {
                inside = !inside;
            }
            j = i++;
        }
        return inside;
    }

    public List<Location> getBoundaryLocations(World world, Location center, double maxDistance) {
        ArrayList<Location> locs = new ArrayList<Location>();
        if (this.shape.size() < 2) {
            return locs;
        }
        for (int i = 0; i < this.shape.size(); ++i) {
            Point p1 = this.shape.get(i);
            Point p2 = this.shape.get((i + 1) % this.shape.size());
            double dist = Math.hypot(p2.x - p1.x, p2.z - p1.z);
            int steps = (int)Math.ceil(dist / 1.0);
            for (int s = 0; s < steps; ++s) {
                double ratio = (double)s / (double)steps;
                double x = p1.x + ratio * (p2.x - p1.x);
                double z = p1.z + ratio * (p2.z - p1.z);
                Location target = new Location(world, x, center.getY(), z);
                if (!(center.distanceSquared(target) <= maxDistance * maxDistance)) continue;
                int y = world.getHighestBlockYAt((int)Math.floor(x), (int)Math.floor(z)) + 1;
                locs.add(new Location(world, x, (double)y + 0.1, z));
            }
        }
        return locs;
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

