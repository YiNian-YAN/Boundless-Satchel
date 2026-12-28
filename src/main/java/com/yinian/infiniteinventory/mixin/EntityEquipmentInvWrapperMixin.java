package com.yinian.infiniteinventory.mixin;

import com.yinian.infiniteinventory.global.GlobalStackRules;
import net.minecraftforge.items.wrapper.EntityEquipmentInvWrapper;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** 实体装备栏的物品能力跟随全局堆叠规则（原本限制为 1 的装备槽保持 1）。 */
@Mixin(value = EntityEquipmentInvWrapper.class, remap = false)
public abstract class EntityEquipmentInvWrapperMixin {
    @Inject(method = "getSlotLimit(I)I", at = @At("RETURN"), cancellable = true)
    private void infiniteinventory$unlimitedSlotLimit(int slot, CallbackInfoReturnable<Integer> cir) {
        cir.setReturnValue(GlobalStackRules.scaleSlotLimit(cir.getReturnValue()));
    }
}