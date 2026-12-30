package com.yinian.infiniteinventory.mixin;

import com.yinian.infiniteinventory.global.GlobalStackRules;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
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

    /**
     * 原版 {@code Slot#getMaxStackSize(ItemStack)} 会返回
     * {@code Math.min(槽位上限, 物品上限)}。在玩家背包被其他模组/保护插件或同步逻辑
     * 临时改回 64 时，这个方法会让点击放置按 64 拆分并铺满空槽；这里同样把可堆叠物品的
     * 结果放大到全局上限，保证所有调用方拿到的都是无限堆叠上限。
     */
    @Inject(method = "getMaxStackSize(Lnet/minecraft/world/item/ItemStack;)I", at = @At("RETURN"), cancellable = true)
    private void infiniteinventory$unlimitedSlotStackSizeForItem(ItemStack stack, CallbackInfoReturnable<Integer> cir) {
        int original = cir.getReturnValue();
        if (original > 1) {
            cir.setReturnValue(GlobalStackRules.scaleSlotLimit(original));
        }
    }
}