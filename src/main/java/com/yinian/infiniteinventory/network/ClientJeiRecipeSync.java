package com.yinian.infiniteinventory.network;

import com.yinian.infiniteinventory.menu.InfiniteInventoryMenu;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.ResourceLocation;

/** 客户端专用：接收服务端同步的可转移配方 ID 集合并写入当前无限背包菜单。 */
public final class ClientJeiRecipeSync {
    private ClientJeiRecipeSync() {
    }

    public static void apply(List<ResourceLocation> recipeIds) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player != null && mc.player.containerMenu instanceof InfiniteInventoryMenu menu) {
            menu.setClientJeiAvailableRecipes(recipeIds);
        }
    }
}