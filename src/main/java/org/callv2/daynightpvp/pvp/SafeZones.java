package org.callv2.daynightpvp.pvp;

import java.util.Optional;

/** Geometry for the built-in safe zones, which need no WorldGuard. */
public final class SafeZones {

    /** Inclusive block cuboid with its corners already ordered. */
    public record Box(int minX, int minY, int minZ, int maxX, int maxY, int maxZ) {
        public boolean contains(int x, int y, int z) {
            return x >= minX && x <= maxX && y >= minY && y <= maxY && z >= minZ && z <= maxZ;
        }
    }

    private SafeZones() {
    }

    /** "x1,y1,z1,x2,y2,z2" in any corner order; empty when it is not six integers. */
    public static Optional<Box> parse(String text) {
        String[] p = text.split(",");
        if (p.length != 6) return Optional.empty();
        try {
            int[] v = new int[6];
            for (int i = 0; i < 6; i++) v[i] = Integer.parseInt(p[i].trim());
            return Optional.of(new Box(Math.min(v[0], v[3]), Math.min(v[1], v[4]), Math.min(v[2], v[5]),
                    Math.max(v[0], v[3]), Math.max(v[1], v[4]), Math.max(v[2], v[5])));
        } catch (NumberFormatException e) {
            return Optional.empty();
        }
    }

    /** Horizontal distance from the spawn block; radius 0 means off. */
    public static boolean inRadius(int spawnX, int spawnZ, int radius, int x, int z) {
        if (radius <= 0) return false;
        long dx = x - spawnX, dz = z - spawnZ;
        return dx * dx + dz * dz <= (long) radius * radius;
    }
}
