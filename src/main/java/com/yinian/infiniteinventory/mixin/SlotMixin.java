package com.yinian.infiniteinventory.mixin;

import com.yinian.infiniteinventory.global.GlobalStackRules;
import net.minecraft.world.inventory.Slot;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** 所有常规槽位（玩家背包、箱子、漏斗、熔炉、模组 GUI 槽位等）都按放大后的容器上限堆叠。 */
@Mixin(Slot.class)
public abstract class SlotMixin {
    @Inject(method = "getMaxStackSize()I", at = @At("RETURN"), cancellable = true)
    private void infiniteinventory$unlimitedSlotStackSize(CallbackInfoReturnable<Integer> cir) {
        cir.setReturnValue(GlobalStackRules.scaleSlotLimit(cir.getReturnValue()));
    }
}