package com.yinian.infiniteinventory.mixin;

import com.yinian.infiniteinventory.global.GlobalStackRules;
import net.minecraft.world.item.Item;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** 物品本身的最大堆叠数：所有原本可堆叠的物品都变成无限堆叠（不可堆叠物品仍为 1）。 */
@Mixin(Item.class)
public abstract class ItemMixin {
    @Inject(method = "getMaxStackSize()I", at = @At("RETURN"), cancellable = true)
    private void infiniteinventory$unlimitedStackSize(CallbackInfoReturnable<Integer> cir) {
        cir.setReturnValue(GlobalStackRules.scaleItemLimit(cir.getReturnValue()));
    }
}