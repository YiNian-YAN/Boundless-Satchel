package com.yinian.infiniteinventory.mixin;

import com.yinian.infiniteinventory.global.GlobalStackRules;
import net.minecraftforge.items.wrapper.SidedInvWrapper;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** 带方向限制的容器包装（漏斗、管道抽取）同样使用全局堆叠上限。 */
@Mixin(value = SidedInvWrapper.class, remap = false)
public abstract class SidedInvWrapperMixin {
    @Inject(method = "getSlotLimit(I)I", at = @At("RETURN"), cancellable = true)
    private void infiniteinventory$unlimitedSlotLimit(int slot, CallbackInfoReturnable<Integer> cir) {
        cir.setReturnValue(GlobalStackRules.scaleSlotLimit(cir.getReturnValue()));
    }
}