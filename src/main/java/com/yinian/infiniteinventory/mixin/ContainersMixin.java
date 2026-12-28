package com.yinian.infiniteinventory.mixin;

import com.yinian.infiniteinventory.global.GlobalStackRules;
import net.minecraft.world.Containers;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;

/**
 * 破坏箱子/死亡掉落时，dropItemStack 原本每次只切出 10~30 个物品生成一个掉落物实体，
 * 遇到 10 亿堆叠会生成几千万个实体直接卡死。这里按照全局上限同比扩大每次切分的数量。
 */
@Mixin(Containers.class)
public abstract class ContainersMixin {
    @ModifyConstant(method = "dropItemStack", constant = @Constant(intValue = 21))
    private static int infiniteinventory$scaleDropChunk(int original) {
        return GlobalStackRules.scaleSlotLimit(original);
    }
}