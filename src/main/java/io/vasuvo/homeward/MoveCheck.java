package io.vasuvo.homeward;

/** Decides whether a player waiting on a teleport has moved far enough to cancel it. */
final class MoveCheck {

    private MoveCheck() {
    }

    /**
     * True when the point (x, y, z) is more than {@code tolerance} blocks from the origin.
     * Looking around changes only yaw and pitch, so it never counts as moving.
     */
    static boolean movedTooFar(double originX, double originY, double originZ,
                               double x, double y, double z, double tolerance) {
        double dx = x - originX;
        double dy = y - originY;
        double dz = z - originZ;
        return dx * dx + dy * dy + dz * dz > tolerance * tolerance;
    }
}
