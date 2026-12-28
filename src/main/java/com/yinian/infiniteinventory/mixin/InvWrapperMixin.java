package com.yinian.infiniteinventory.mixin;

import com.yinian.infiniteinventory.global.GlobalStackRules;
import net.minecraftforge.items.wrapper.InvWrapper;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** 把原版 Container 包装成 Forge IItemHandler 时（管道/漏斗模组常用）使用全局堆叠上限。 */
@Mixin(value = InvWrapper.class, remap = false)
public abstract class InvWrapperMixin {
    @Inject(method = "getSlotLimit(I)I", at = @At("RETURN"), cancellable = true)
    private void infiniteinventory$unlimitedSlotLimit(int slot, CallbackInfoReturnable<Integer> cir) {
        cir.setReturnValue(GlobalStackRules.scaleSlotLimit(cir.getReturnValue()));
    }
}