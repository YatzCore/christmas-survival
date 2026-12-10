package com.christmassurvival.client;

import java.lang.reflect.Method;

/**
 * Detects an active Iris / Oculus shader pack, without a compile-time dependency on either.
 *
 * <p>Shader packs replace the sky programs. Complementary-family packs (Complementary, Rethinking
 * Voxels, BSL and many others) recompute the sky colour for untextured sky geometry and ignore its
 * vertex colours, so our aurora and blizzard veil would just be overpainted. With a pack active we
 * skip those (the packs have their own aurora and storm fog) and draw the sleigh through the textured
 * sky path, which packs keep for custom skyboxes.
 */
public final class ShaderCompat {
    private ShaderCompat() {}

    private static boolean resolved;
    private static Object api;
    private static Method inUse;

    public static boolean isShaderPackActive() {
        if (!resolved) {
            resolved = true;
            for (String name : new String[] {"net.irisshaders.iris.api.v0.IrisApi", "net.coderbot.iris.api.v0.IrisApi"}) {
                try {
                    Class<?> c = Class.forName(name);
                    api = c.getMethod("getInstance").invoke(null);
                    inUse = c.getMethod("isShaderPackInUse");
                    break;
                } catch (Throwable ignored) {
                    api = null;
                    inUse = null;
                }
            }
        }
        if (inUse == null) return false;
        try {
            return (Boolean) inUse.invoke(api);
        } catch (Throwable t) {
            inUse = null;
            return false;
        }
    }
}
