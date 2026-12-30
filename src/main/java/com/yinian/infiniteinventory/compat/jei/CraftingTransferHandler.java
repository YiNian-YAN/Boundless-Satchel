package com.yinian.infiniteinventory.compat.jei;

import com.yinian.infiniteinventory.menu.InfiniteInventoryMenu;
import com.yinian.infiniteinventory.menu.ModMenus;
import com.yinian.infiniteinventory.network.JeiTransferRecipePacket;
import com.yinian.infiniteinventory.network.ModNetwork;
import java.util.Optional;
import mezz.jei.api.constants.RecipeTypes;
import mezz.jei.api.gui.ingredient.IRecipeSlotsView;
import mezz.jei.api.recipe.RecipeType;
import mezz.jei.api.recipe.transfer.IRecipeTransferContext;
import mezz.jei.api.recipe.transfer.IRecipeTransferError;
import mezz.jei.api.recipe.transfer.IRecipeTransferHandler;
import mezz.jei.api.recipe.transfer.IRecipeTransferHandlerHelper;
import mezz.jei.api.recipe.transfer.RecipeTransferResult;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.crafting.CraftingRecipe;

/**
 * JEI 合成配方转移：点击配方旁的“+”后，通知服务端按配方 ID 把材料摆进无限背包左侧工作台。
 * Shift+左键“+”会把无限背包里能摆进工作台的材料全部摆进去。
 */
public class CraftingTransferHandler implements IRecipeTransferHandler<InfiniteInventoryMenu, CraftingRecipe> {
    private final IRecipeTransferHandlerHelper helper;

    public CraftingTransferHandler(IRecipeTransferHandlerHelper helper) {
        this.helper = helper;
    }

    @Override
    public Class<? extends InfiniteInventoryMenu> getContainerClass() {
        return InfiniteInventoryMenu.class;
    }

    @Override
    public Optional<MenuType<InfiniteInventoryMenu>> getMenuType() {
        return Optional.of(ModMenus.INFINITE_INVENTORY.get());
    }

    @Override
    public RecipeType<CraftingRecipe> getRecipeType() {
        return RecipeTypes.CRAFTING;
    }

    @Override
    public IRecipeTransferError transferRecipe(InfiniteInventoryMenu container, CraftingRecipe recipe,
                                               IRecipeSlotsView recipeSlots, Player player,
                                               boolean maxTransfer, boolean doTransfer) {
        return this.handleTransfer(container, recipe, maxTransfer, doTransfer);
    }

    @Override
    public IRecipeTransferError transferRecipe(
            IRecipeTransferContext<CraftingRecipe, InfiniteInventoryMenu> context, boolean doTransfer) {
        IRecipeTransferError error = this.handleTransfer(
                context.getContainer(), context.getRecipe(), context.isMaxTransfer(), doTransfer);
        if (error == null && doTransfer) {
            context.completeRecipeTransfer(RecipeTransferResult.SUCCESS);
        }
        return error;
    }

    private IRecipeTransferError handleTransfer(InfiniteInventoryMenu container, CraftingRecipe recipe,
                                                boolean maxTransfer, boolean doTransfer) {
        if (recipe == null) {
            return this.helper.createInternalError();
        }
        if (recipe.isSpecial() || !recipe.canCraftInDimensions(3, 3)) {
            return this.helper.createUserErrorWithTooltip(
                    Component.translatable("message.infiniteinventory.jei_cannot_fit"));
        }
        ResourceLocation id = recipe.getId();
        if (id == null) {
            return this.helper.createInternalError();
        }
        // 服务端会同步一份「无限背包 + 玩家背包 + 工作台」能凑齐材料的全部配方 ID，
        // 不在集合里的配方直接返回 USER_FACING 错误：JEI 会把“+”置灰并在悬停时提示材料不足。
        if (container == null || !container.isJeiRecipeAvailable(id)) {
            return this.helper.createUserErrorWithTooltip(
                    Component.translatable("message.infiniteinventory.jei_missing_materials"));
        }
        if (!doTransfer) {
            return null;
        }
        ModNetwork.CHANNEL.sendToServer(new JeiTransferRecipePacket(id, maxTransfer));
        return null;
    }
}