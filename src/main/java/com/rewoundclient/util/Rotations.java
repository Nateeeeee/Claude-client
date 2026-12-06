package com.rewoundclient.util;

import net.minecraft.entity.Entity;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.MathHelper;
import net.minecraft.util.Vec3;

public final class Rotations {

    private Rotations() {
    }

    /** The point on the target's hitbox nearest to the viewer's eyes. */
    private static Vec3 closestPoint(Entity from, Entity target) {
        Vec3 eyes = from.getPositionEyes(1.0F);
        AxisAlignedBB box = target.getEntityBoundingBox();
        return new Vec3(
                MathHelper.clamp_double(eyes.xCoord, box.minX, box.maxX),
                MathHelper.clamp_double(eyes.yCoord, box.minY, box.maxY),
                MathHelper.clamp_double(eyes.zCoord, box.minZ, box.maxZ));
    }

    /** Reach distance: from the eyes to the nearest point of the hitbox. */
    public static double distance(Entity from, Entity target) {
        return from.getPositionEyes(1.0F).distanceTo(closestPoint(from, target));
    }

    /** Yaw and pitch that look at the target, aiming a little inside the hitbox. */
    public static float[] to(Entity from, Entity target) {
        Vec3 eyes = from.getPositionEyes(1.0F);
        AxisAlignedBB box = target.getEntityBoundingBox();
        double x = (box.minX + box.maxX) / 2.0 - eyes.xCoord;
        double z = (box.minZ + box.maxZ) / 2.0 - eyes.zCoord;
        double y = MathHelper.clamp_double(eyes.yCoord, box.minY + 0.2, box.maxY - 0.2) - eyes.yCoord;
        float yaw = (float) Math.toDegrees(Math.atan2(z, x)) - 90.0F;
        float pitch = (float) -Math.toDegrees(Math.atan2(y, Math.sqrt(x * x + z * z)));
        return new float[]{yaw, pitch};
    }

    /** Yaw and pitch that look at a point. */
    public static float[] toPoint(Entity from, Vec3 point) {
        Vec3 eyes = from.getPositionEyes(1.0F);
        double x = point.xCoord - eyes.xCoord;
        double y = point.yCoord - eyes.yCoord;
        double z = point.zCoord - eyes.zCoord;
        float yaw = (float) Math.toDegrees(Math.atan2(z, x)) - 90.0F;
        float pitch = (float) -Math.toDegrees(Math.atan2(y, Math.sqrt(x * x + z * z)));
        return new float[]{yaw, pitch};
    }

    /** How far, in degrees, the viewer's camera is from facing the target horizontally. */
    public static double yawDifference(Entity from, Entity target) {
        return Math.abs(MathHelper.wrapAngleTo180_float(to(from, target)[0] - from.rotationYaw));
    }

    /**
     * Turns from one rotation towards another, limited to maxStep degrees and rounded
     * to the steps a real mouse can produce at this sensitivity.
     */
    public static float[] step(float yaw, float pitch, float wantedYaw, float wantedPitch,
                               float maxStep, float sensitivity) {
        float yawDelta = MathHelper.clamp_float(MathHelper.wrapAngleTo180_float(wantedYaw - yaw), -maxStep, maxStep);
        float pitchDelta = MathHelper.clamp_float(wantedPitch - pitch, -maxStep, maxStep);
        float f = sensitivity * 0.6F + 0.2F;
        float unit = f * f * f * 8.0F * 0.15F;
        yawDelta = Math.round(yawDelta / unit) * unit;
        pitchDelta = Math.round(pitchDelta / unit) * unit;
        return new float[]{yaw + yawDelta, MathHelper.clamp_float(pitch + pitchDelta, -90.0F, 90.0F)};
    }

    /** Whether looking along this rotation actually reaches the target's hitbox. */
    public static boolean hits(Entity from, Entity target, float yaw, float pitch, double range) {
        Vec3 eyes = from.getPositionEyes(1.0F);
        float yawRad = -yaw * 0.017453292F - (float) Math.PI;
        float pitchRad = -pitch * 0.017453292F;
        float horizontal = -MathHelper.cos(pitchRad);
        Vec3 end = eyes.addVector(
                MathHelper.sin(yawRad) * horizontal * range,
                MathHelper.sin(pitchRad) * range,
                MathHelper.cos(yawRad) * horizontal * range);
        float border = target.getCollisionBorderSize();
        AxisAlignedBB box = target.getEntityBoundingBox().expand(border, border, border);
        return box.isVecInside(eyes) || box.calculateIntercept(eyes, end) != null;
    }
}
