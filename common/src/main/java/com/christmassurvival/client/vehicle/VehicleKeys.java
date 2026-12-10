package com.christmassurvival.client.vehicle;

import com.mojang.blaze3d.platform.InputConstants;
import com.christmassurvival.mixin.KeyMappingAccessor;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import org.lwjgl.glfw.GLFW;

/**
 * Contextual vehicle keybinds (only polled while riding a Sled or Sleigh so they never interfere with on-foot
 * Jump, Sneak, or Sprint). Registered by each loader entrypoint and remappable in Controls.
 */
public final class VehicleKeys {
    private VehicleKeys() {}

    public static final KeyMapping BOOST = new KeyMapping(
            "key.christmassurvival.vehicle_boost",
            InputConstants.Type.KEYSYM,
            GLFW.GLFW_KEY_LEFT_SHIFT,
            "key.categories.christmassurvival"
    );

    public static final KeyMapping BRAKE = new KeyMapping(
            "key.christmassurvival.vehicle_handbrake",
            InputConstants.Type.KEYSYM,
            GLFW.GLFW_KEY_SPACE,
            "key.categories.christmassurvival"
    );

    public static final KeyMapping JUMP = new KeyMapping(
            "key.christmassurvival.vehicle_jump",
            InputConstants.Type.KEYSYM,
            GLFW.GLFW_KEY_LEFT_CONTROL,
            "key.categories.christmassurvival"
    );

    public static final KeyMapping DISMOUNT = new KeyMapping(
            "key.christmassurvival.vehicle_dismount",
            InputConstants.Type.KEYSYM,
            GLFW.GLFW_KEY_X,
            "key.categories.christmassurvival"
    );

    public static boolean isVehicleKey(KeyMapping mapping) {
        return mapping == BOOST || mapping == BRAKE || mapping == JUMP || mapping == DISMOUNT;
    }

    public static boolean isBoostDown() {
        return isPhysicallyDown(BOOST);
    }

    public static boolean isBrakeDown() {
        return isPhysicallyDown(BRAKE);
    }

    public static boolean isJumpDown() {
        return isPhysicallyDown(JUMP);
    }

    public static boolean isDismountDown() {
        return isPhysicallyDown(DISMOUNT);
    }

    private static boolean isPhysicallyDown(KeyMapping mapping) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.screen != null || mc.getWindow() == null) return false;
        InputConstants.Key bound = ((KeyMappingAccessor) mapping).christmassurvival$getKey();
        if (bound == null || bound.equals(InputConstants.UNKNOWN)) return false;
        long window = mc.getWindow().getWindow();
        if (bound.getType() == InputConstants.Type.KEYSYM) {
            return InputConstants.isKeyDown(window, bound.getValue());
        }
        if (bound.getType() == InputConstants.Type.MOUSE) {
            return GLFW.glfwGetMouseButton(window, bound.getValue()) == GLFW.GLFW_PRESS;
        }
        return mapping.isDown();
    }
}
