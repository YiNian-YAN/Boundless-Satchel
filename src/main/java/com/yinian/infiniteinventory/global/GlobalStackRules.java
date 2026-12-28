package com.yinian.infiniteinventory.global;

import com.yinian.infiniteinventory.InfiniteInventoryData;

/**
 * 全局堆叠规则：让整个游戏里的玩家背包、箱子、漏斗、模组容器等都共享同一套无限堆叠上限。
 *
 * <p>数值与无限背包保持一致（{@link InfiniteInventoryData#UNLIMITED_STACK} = 10.7 亿），
 * 同时保证不可堆叠物品（最大堆叠数为 1）以及特殊槽位（原本只能放 1 个的槽位）维持原来的限制。</p>
 */
public final class GlobalStackRules {
    /** 全局堆叠上限，约 10.7 亿，和无限背包内的单格上限一致。 */
    public static final int MAX_STACK_SIZE = InfiniteInventoryData.UNLIMITED_STACK;

    private GlobalStackRules() {
    }

    /** 物品本身的最大堆叠数：原本可堆叠（>1）的物品统一变成无限，原本为 1 的保持 1。 */
    public static int scaleItemLimit(int originalLimit) {
        return originalLimit > 1 ? MAX_STACK_SIZE : originalLimit;
    }

    /**
     * 容器/槽位容量：像原版 64 格一样按比例放大，保留特殊槽位（原本为 1 的槽位仍然是 1）。
     * 例如 64 -> 1073741823，32 -> 536870911，16 -> 268435455，1 -> 1。
     */
    public static int scaleSlotLimit(int originalLimit) {
        if (originalLimit <= 1) {
            return originalLimit;
        }
        if (originalLimit == MAX_STACK_SIZE) {
            return MAX_STACK_SIZE;
        }
        long scaled = (long) originalLimit * (long) MAX_STACK_SIZE / 64L;
        if (scaled < originalLimit) {
            scaled = originalLimit;
        }
        if (scaled > MAX_STACK_SIZE) {
            scaled = MAX_STACK_SIZE;
        }
        return (int) scaled;
    }

    /** 用于需要新上限的地方（掉落物合并、创造模式放物品等）。 */
    public static int maxStackSize() {
        return MAX_STACK_SIZE;
    }

    /** 槽位里显示的超大数量缩写：1234 -> 1.2K，1234567 -> 1.2M，1073741823 -> 1.0B。 */
    public static String formatDisplayCount(int count) {
        if (count < 1000) {
            return Integer.toString(count);
        }
        if (count < 10_000) {
            return oneDecimal(count, 1000, "K");
        }
        if (count < 1_000_000) {
            return (count / 1000) + "K";
        }
        if (count < 10_000_000) {
            return oneDecimal(count, 1_000_000, "M");
        }
        if (count < 1_000_000_000) {
            return (count / 1_000_000) + "M";
        }
        return oneDecimal(count, 1_000_000_000, "B");
    }

    private static String oneDecimal(int count, int divisor, String suffix) {
        int whole = count / divisor;
        int frac = (int) (((long) (count % divisor) * 10L) / divisor);
        return whole + "." + frac + suffix;
    }
}