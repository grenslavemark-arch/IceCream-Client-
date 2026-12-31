package dev.xen;

import net.minecraft.client.Minecraft;
import net.minecraft.client.player.ClientInput;
import net.minecraft.client.player.KeyboardInput;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.Marker;

public class Freecam {
    public static Marker camera;
    private static LocalPlayer owner;

    public static boolean active() { return camera != null; }

    public static void toggle() {
        if (active()) { stop(); return; }
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || !mc.player.onGround()) return;
        owner = mc.player;
        camera = new Marker(EntityTypes.MARKER, mc.level);
        camera.setPos(owner.getX(), owner.getEyeY(), owner.getZ());
        camera.setYRot(owner.getYRot());
        camera.setXRot(owner.getXRot());
        camera.setOldPosAndRot();
        owner.input = new ClientInput();
        owner.setSprinting(false);
        mc.setCameraEntity(camera);
    }

    public static void stop() {
        Minecraft mc = Minecraft.getInstance();
        owner.input = new KeyboardInput(mc.options);
        if (mc.player != null) mc.setCameraEntity(mc.player);
        camera = null;
        owner = null;
    }

    public static void tick(Minecraft mc) {
        if (!active()) return;
        if (mc.player != owner || camera.level() != mc.level || owner.hurtTime > 0) { stop(); return; }

        var o = mc.options;
        double forward = (o.keyUp.isDown() ? 1 : 0) - (o.keyDown.isDown() ? 1 : 0);
        double left = (o.keyLeft.isDown() ? 1 : 0) - (o.keyRight.isDown() ? 1 : 0);
        double up = (o.keyJump.isDown() ? 1 : 0) - (o.keyShift.isDown() ? 1 : 0);
        double yaw = Math.toRadians(camera.getYRot());
        double speed = o.keySprint.isDown() ? 1.5 : 0.6;

        camera.setOldPosAndRot();
        camera.setPos(
                camera.getX() + (-Math.sin(yaw) * forward + Math.cos(yaw) * left) * speed,
                camera.getY() + up * speed,
                camera.getZ() + (Math.cos(yaw) * forward + Math.sin(yaw) * left) * speed);
    }
}
