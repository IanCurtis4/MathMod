package com.mathmod.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.MouseHandler;
import org.lwjgl.glfw.GLFW;

import java.lang.reflect.Field;

/**
 * The mouse of the visual check. The game centers the real pointer each time that a screen opens or closes, also while its
 * window lies under others. This one never touches it, and the window does not hear the real mouse or keyboard either.
 */
final class HarmlessMouse extends MouseHandler {
    private HarmlessMouse(Minecraft minecraft) {
        super(minecraft);
    }

    /** To call once, before the first world opens. */
    static void install(Minecraft minecraft) {
        try {
            Field field = Minecraft.class.getDeclaredField("mouseHandler");
            field.setAccessible(true);
            field.set(minecraft, new HarmlessMouse(minecraft));
        } catch (ReflectiveOperationException exception) {
            throw new IllegalStateException(exception);
        }
        long window = minecraft.getWindow().getWindow();
        GLFW.glfwSetInputMode(window, GLFW.GLFW_CURSOR, GLFW.GLFW_CURSOR_NORMAL);
        GLFW.glfwSetCursorPosCallback(window, null);
        GLFW.glfwSetMouseButtonCallback(window, null);
        GLFW.glfwSetScrollCallback(window, null);
        GLFW.glfwSetKeyCallback(window, null);
        GLFW.glfwSetCharModsCallback(window, null);
    }

    @Override
    public void grabMouse() {
    }

    @Override
    public void releaseMouse() {
    }
}
