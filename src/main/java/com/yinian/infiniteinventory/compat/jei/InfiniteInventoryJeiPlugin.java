package com.yinian.infiniteinventory.compat.jei;

import com.yinian.infiniteinventory.InfiniteInventoryMod;
import mezz.jei.api.IModPlugin;
import mezz.jei.api.JeiPlugin;
import mezz.jei.api.constants.RecipeTypes;
import mezz.jei.api.registration.IRecipeTransferRegistration;
import net.minecraft.resources.ResourceLocation;

/**
 * JEI 兼容：让 JEI 在无限背包界面里照常显示全部合成配方，
 * 并在配方旁提供“+”按钮，一键把材料从无限背包摆进左侧 3×3 工作台。
 */
@JeiPlugin
public class InfiniteInventoryJeiPlugin implements IModPlugin {
    private static final ResourceLocation PLUGIN_UID =
            new ResourceLocation(InfiniteInventoryMod.MODID, "jei_plugin");

    @Override
    public ResourceLocation getPluginUid() {
        return PLUGIN_UID;
    }

    @Override
    public void registerRecipeTransferHandlers(IRecipeTransferRegistration registration) {
        registration.addRecipeTransferHandler(
                new CraftingTransferHandler(registration.getTransferHelper()),
                RecipeTypes.CRAFTING);
    }
}