package de.rehleiin.flashbacksplitaudio;

/** Volume and left/right balance of a voice, as heard from the camera. */
public final class Spatial {
    public static final float DEFAULT_DISTANCE = 48f;

    private Spatial() {}

    /**
     * @return {left gain, right gain}, each 0..1. Straight ahead or behind is 1/1 times the distance falloff,
     *         fully to one side silences the other channel.
     */
    public static float[] gains(double camX, double camY, double camZ, float camYaw,
                                double srcX, double srcY, double srcZ, float maxDistance) {
        double dx = srcX - camX, dy = srcY - camY, dz = srcZ - camZ;
        double distance = Math.sqrt(dx * dx + dy * dy + dz * dz);
        float range = maxDistance > 0 ? maxDistance : DEFAULT_DISTANCE;
        float volume = (float) Math.max(0.0, Math.min(1.0, 1.0 - distance / range));

        double yaw = Math.toRadians(camYaw);
        double rightX = -Math.cos(yaw), rightZ = -Math.sin(yaw);
        double flat = Math.sqrt(dx * dx + dz * dz);
        float pan = 0f;
        if (flat > 1e-3) {
            pan = (float) ((dx * rightX + dz * rightZ) / flat);
            pan *= (float) Math.min(1.0, flat / 2.0);
        }
        float left = Math.min(1f, 1f - pan);
        float right = Math.min(1f, 1f + pan);
        return new float[]{left * volume, right * volume};
    }
}
