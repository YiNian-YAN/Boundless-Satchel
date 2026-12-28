package com.yinian.infiniteinventory.mixin;

import com.yinian.infiniteinventory.global.GlobalStackRules;
import net.minecraft.world.entity.item.ItemEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;

/** 地面掉落物合并上限从 64 改成全局堆叠上限，大堆叠物品不会拆成 64 个一堆。 */
@Mixin(ItemEntity.class)
public abstract class ItemEntityMixin {
    @ModifyConstant(
            method = "merge(Lnet/minecraft/world/entity/item/ItemEntity;Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/item/ItemStack;)V",
            constant = @Constant(intValue = 64)
    )
    private static int infiniteinventory$unlimitedMergeLimit(int original) {
        return GlobalStackRules.maxStackSize();
    }
}