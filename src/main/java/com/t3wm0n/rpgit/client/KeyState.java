package com.t3wm0n.rpgit.client;

import com.mojang.blaze3d.platform.InputConstants;

/**
 * Состояние Shift/Ctrl — ЕДИНСТВЕННОЕ место, зависящее от способа ввода
 * (в 26.3 ввод переехал с GLFW на SDL: константы InputConstants.KEY_* — это SDL-сканкоды, isKeyDown больше не принимает Window).
 */
public final class KeyState {

    private KeyState() {
    }

    public static boolean shift() {
        return down(InputConstants.KEY_LSHIFT) || down(InputConstants.KEY_RSHIFT);
    }

    public static boolean control() {
        return down(InputConstants.KEY_LCONTROL) || down(InputConstants.KEY_RCONTROL);
    }

    /** Tab — тоже отсюда, чтобы весь ввод был в одном месте. */
    public static boolean tab() {
        return down(InputConstants.KEY_TAB);
    }

    private static boolean down(int key) {
        return InputConstants.isKeyDown(key);
    }
}
