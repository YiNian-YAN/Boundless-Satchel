package com.yinian.infiniteinventory.mixin;

import com.mojang.logging.LogUtils;
import net.minecraft.server.level.ServerPlayer;
import org.slf4j.Logger;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 可选兼容：「茉莉的随机效果」（random_lottery，包内版本 1.2.2 / 文件名 3.0）。
 *
 * <p>该模组的 ITEM_QUANTITY 效果每个服务器 tick 都会调用 {@code enforceItemQuantity}，
 * 把玩家背包每一格强行截断为 {@code round(factor * 64)}（默认 64，最高 256），再把多出来的
 * 数量按槽位顺序铺进后面的空槽，仍放不下的直接丢到地上。无限堆叠下只要把超过 64 的整叠
 * 放进玩家背包，就会在一 tick 内被它拆成一组组 64，看起来就像全局无限堆叠失效了。</p>
 *
 * <p>用 {@link Pseudo} 做成可选 Mixin：整合包没装随机效果时自动跳过，不会报错；
 * 装了则跳过它的 64 上限截断，并跳过它保存时把 &gt;127 数量挪到玩家 PersistentData 的
 * 暂存逻辑（本模组自己的 BigCount 已能正确保存超大数量）。读取时仍保留它的 restore，
 * 这样以前被它暂存过的存档也能照常恢复。</p>
 */
@Pseudo
@Mixin(targets = "com.randomlottery.server.RandomLotteryEvents")
public abstract class RandomLotteryEventsMixin {
    private static final Logger LOGGER = LogUtils.getLogger();
    private static volatile boolean infiniteinventory$logged = false;

    @Inject(method = "enforceItemQuantity", at = @At("HEAD"), cancellable = true, remap = false, require = 0)
    private static void infiniteinventory$skipItemQuantityCap(ServerPlayer player, CallbackInfo ci) {
        if (!infiniteinventory$logged) {
            infiniteinventory$logged = true;
            LOGGER.info("[InfiniteInventory] 检测到「茉莉的随机效果」：已跳过其 64 堆叠上限，保持全局无限堆叠。");
        }
        ci.cancel();
    }

    @Inject(method = "stashOverstack", at = @At("HEAD"), cancellable = true, remap = false, require = 0)
    private static void infiniteinventory$skipExternalOverstackStash(ServerPlayer player, CallbackInfo ci) {
        ci.cancel();
    }
}