package com.yinian.infiniteinventory.mixin;

import com.yinian.infiniteinventory.global.GlobalStackRules;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * 1) 全局最大堆叠数：所有可堆叠物品在玩家背包 / 容器 / 手持堆里都能堆到 10.7 亿。
 * 2) 存档：原版 Count 是 byte（最多 127），超过时额外写入 BigCount(int)，读取时优先按 BigCount 恢复。
 *    旧存档里的大堆叠可以无缝读取。
 */
@Mixin(ItemStack.class)
public abstract class ItemStackMixin {
    @Inject(method = "getMaxStackSize()I", at = @At("RETURN"), cancellable = true)
    private void infiniteinventory$unlimitedStackSize(CallbackInfoReturnable<Integer> cir) {
        cir.setReturnValue(GlobalStackRules.scaleItemLimit(cir.getReturnValue()));
    }

    @Redirect(
            method = "save(Lnet/minecraft/nbt/CompoundTag;)Lnet/minecraft/nbt/CompoundTag;",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/nbt/CompoundTag;putByte(Ljava/lang/String;B)V")
    )
    private void infiniteinventory$saveBigCount(CompoundTag tag, String key, byte original) {
        ItemStack self = (ItemStack) (Object) this;
        int count = self.getCount();
        tag.putByte(key, (byte) Math.min(127, Math.max(0, count)));
        if (count > 127) {
            tag.putInt("BigCount", count);
        } else {
            tag.remove("BigCount");
        }
    }

    @Inject(method = "<init>(Lnet/minecraft/nbt/CompoundTag;)V", at = @At("RETURN"), remap = false)
    private void infiniteinventory$loadBigCount(CompoundTag tag, CallbackInfo ci) {
        int count;
        if (tag.contains("BigCount", Tag.TAG_INT)) {
            count = tag.getInt("BigCount");
        } else if (tag.contains("Count", Tag.TAG_INT)) {
            count = tag.getInt("Count");
        } else {
            count = tag.getByte("Count");
        }
        ((ItemStack) (Object) this).setCount(Math.max(0, count));
    }
}