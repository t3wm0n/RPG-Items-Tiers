package com.t3wm0n.rpgit.client;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.Minecraft;
import org.lwjgl.glfw.GLFW;

/**
 * Состояние Shift/Ctrl — ЕДИНСТВЕННОЕ место, зависящее от способа ввода
 * (Screen.hasShiftDown/hasControlDown в 26.x убраны; в 26.3 ввод переезжает на SDL — менять только здесь).
 */
public final class KeyState {

    private KeyState() {
    }

    public static boolean shift() {
        return down(GLFW.GLFW_KEY_LEFT_SHIFT) || down(GLFW.GLFW_KEY_RIGHT_SHIFT);
    }

    public static boolean control() {
        return down(GLFW.GLFW_KEY_LEFT_CONTROL) || down(GLFW.GLFW_KEY_RIGHT_CONTROL);
    }

    private static boolean down(int key) {
        return InputConstants.isKeyDown(Minecraft.getInstance().getWindow(), key);
    }
}
