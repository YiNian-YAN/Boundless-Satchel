package com.yinian.infiniteinventory.mixin;

import com.yinian.infiniteinventory.global.GlobalStackRules;
import net.minecraft.world.CompoundContainer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** 大箱子（两个容器拼在一起）同样使用全局堆叠上限。 */
@Mixin(CompoundContainer.class)
public abstract class CompoundContainerMixin {
    @Inject(method = "getMaxStackSize()I", at = @At("RETURN"), cancellable = true)
    private void infiniteinventory$unlimitedContainerStackSize(CallbackInfoReturnable<Integer> cir) {
        cir.setReturnValue(GlobalStackRules.scaleSlotLimit(cir.getReturnValue()));
    }
}