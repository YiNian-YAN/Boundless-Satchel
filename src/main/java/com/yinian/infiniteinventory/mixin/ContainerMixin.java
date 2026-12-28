package com.yinian.infiniteinventory.mixin;

import com.yinian.infiniteinventory.global.GlobalStackRules;
import net.minecraft.world.Container;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Overwrite;

/** 所有使用默认容器上限（64）的原版 / 模组容器都变成无限堆叠。 */
@Mixin(Container.class)
public interface ContainerMixin {
    /**
     * 把默认容器上限 64 按比例放大为全局堆叠上限（约 10.7 亿）。
     *
     * <p>方法名必须直接写成生产环境的 SRG 名 {@code m_6893_}：Mixin 对 {@code @Overwrite}
     * 不会做名字重映射，而 Forge 正式运行时的 Container#getMaxStackSize 就是 m_6893_。</p>
     *
     * @author InfiniteInventory
     * @since 1.0.0
     * @reason 让所有容器（玩家背包、箱子、漏斗、模组容器等）共享全局无限堆叠
     */
    @Overwrite(remap = false)
    default int m_6893_() {
        return GlobalStackRules.scaleSlotLimit(64);
    }
}