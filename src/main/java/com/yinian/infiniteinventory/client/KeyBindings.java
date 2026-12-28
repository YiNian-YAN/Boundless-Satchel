package com.yinian.infiniteinventory.client;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.minecraftforge.client.settings.KeyConflictContext;
import org.lwjgl.glfw.GLFW;

public final class KeyBindings {
    public static final String CATEGORY = "key.categories.infiniteinventory";

    /** 默认 K 键打开无限背包（整合包中 K 目前空闲，可在“控制”里自行改键）。 */
    public static final KeyMapping OPEN_INFINITE_INVENTORY = new KeyMapping(
            "key.infiniteinventory.open",
            KeyConflictContext.IN_GAME,
            InputConstants.Type.KEYSYM,
            GLFW.GLFW_KEY_K,
            CATEGORY
    );

    /** 默认 M 键在局内随时切换掉落物拾取去向（当前整合包中 M 键空闲，可在“控制”里自行改键）。 */
    public static final KeyMapping TOGGLE_PICKUP = new KeyMapping(
            "key.infiniteinventory.toggle_pickup",
            KeyConflictContext.IN_GAME,
            InputConstants.Type.KEYSYM,
            GLFW.GLFW_KEY_M,
            CATEGORY
    );

    private KeyBindings() {
    }
}