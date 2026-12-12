package net.natural.motionblur;

import net.minecraft.client.Minecraft;
import org.lwjgl.PointerBuffer;
import org.lwjgl.glfw.GLFW;
import org.lwjgl.glfw.GLFWVidMode;

final class MonitorInfoProvider {
    private static final long CHECK_INTERVAL_NS = 1_000_000_000L;
    private static int lastRefreshRate = 60;
    private static long lastCheckTime = 0L;

    private MonitorInfoProvider() {}

    static void updateDisplayInfo() {
        long now = System.nanoTime();
        if (now - lastCheckTime < CHECK_INTERVAL_NS) return;
        lastCheckTime = now;

        long window = Minecraft.getInstance().getWindow().getWindow();
        long monitor = GLFW.glfwGetWindowMonitor(window);
        if (monitor == 0L) monitor = monitorFromWindowPosition(window);
        lastRefreshRate = detectRefreshRate(monitor);
    }

    static int getRefreshRate() {
        return lastRefreshRate;
    }

    private static long monitorFromWindowPosition(long window) {
        int[] wx = new int[1], wy = new int[1], ww = new int[1], wh = new int[1];
        GLFW.glfwGetWindowPos(window, wx, wy);
        GLFW.glfwGetWindowSize(window, ww, wh);
        int cx = wx[0] + ww[0] / 2;
        int cy = wy[0] + wh[0] / 2;

        PointerBuffer monitors = GLFW.glfwGetMonitors();
        if (monitors != null) {
            for (int i = 0; i < monitors.limit(); i++) {
                long m = monitors.get(i);
                int[] mx = new int[1], my = new int[1];
                GLFW.glfwGetMonitorPos(m, mx, my);
                GLFWVidMode mode = GLFW.glfwGetVideoMode(m);
                if (mode == null) continue;
                if (cx >= mx[0] && cx < mx[0] + mode.width() && cy >= my[0] && cy < my[0] + mode.height()) {
                    return m;
                }
            }
        }
        return GLFW.glfwGetPrimaryMonitor();
    }

    private static int detectRefreshRate(long monitor) {
        if (monitor == 0L) return 60;
        GLFWVidMode mode = GLFW.glfwGetVideoMode(monitor);
        if (mode == null || mode.refreshRate() <= 0) return 60;
        return mode.refreshRate();
    }
}
