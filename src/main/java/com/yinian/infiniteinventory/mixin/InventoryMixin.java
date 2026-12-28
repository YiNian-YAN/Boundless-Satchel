package com.yinian.infiniteinventory.mixin;

import com.yinian.infiniteinventory.InfiniteInventoryData;
import com.yinian.infiniteinventory.ModCapabilities;
import com.yinian.infiniteinventory.menu.InfiniteInventoryMenu;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.lang.reflect.Field;
import java.lang.reflect.Modifier;

/**
 * 拦截“直接塞进玩家普通背包”的获得物品路径：
 * 部分模组/原版拾取方式（例如箭矢、三叉戟回收、Re-Avaritia 的 ImmortalItemEntity 自动飞回、
 * 磁铁类模组直接调用 Inventory.add / placeItemBackInInventory）不会触发 EntityItemPickupEvent。
 *
 * 拾取去向由每个玩家自己的设置控制（可在游戏内按 M 键或在无限背包界面点击按钮随时切换）：
 * - 直接进入无限背包：获得物品直接进无限背包。
 * - 普通背包优先：优先塞满玩家普通 36 格背包，放不下的剩余部分再进入无限背包。
 */
@Mixin(Inventory.class)
public abstract class InventoryMixin {
    /**
     * 取得拥有这个背包的 Player。
     * 不用 @Shadow 字段：生产环境里字段名会被重映射（player -> f_35978_），
     * 而 Mixin 注解处理器没有为这个 @Shadow 字段生成 refmap 条目；这里直接按字段类型查找，
     * 不依赖混淆名，开发环境和生产环境都能用。
     */
    private Player infiniteinventory$getPlayer() {
        for (Field field : this.getClass().getDeclaredFields()) {
            if (!Modifier.isStatic(field.getModifiers()) && Player.class.isAssignableFrom(field.getType())) {
                try {
                    field.setAccessible(true);
                    Object value = field.get(this);
                    if (value instanceof Player player) {
                        return player;
                    }
                } catch (Throwable ignored) {
                }
            }
        }
        return null;
    }

    /**
     * 尝试把 stack 放进无限背包（不检查配置），成功移动的部分从 stack 中扣除。
     *
     * @return 实际移入无限背包的数量
     */
    private static int infiniteinventory$insertIntoInfinite(Player player, ItemStack stack) {
        if (stack.isEmpty() || player == null || player.level().isClientSide) {
            return 0;
        }
        InfiniteInventoryData data = player.getCapability(ModCapabilities.INFINITE_INVENTORY).resolve().orElse(null);
        if (data == null) {
            return 0;
        }
        int originalCount = stack.getCount();
        ItemStack leftover = data.insertStack(stack);
        int moved = originalCount - leftover.getCount();
        if (moved <= 0) {
            return 0;
        }
        stack.setCount(leftover.getCount());
        InfiniteInventoryMenu.notifyDataChanged(player);
        return moved;
    }

    /** 玩家当前设置为“直接进入无限背包”时，尝试把 stack 放进无限背包；返回实际移动的数量。 */
    private static int infiniteinventory$moveToInfinite(Player player, ItemStack stack) {
        if (player == null || !InfiniteInventoryData.isPickupToInfinite(player)) {
            return 0;
        }
        return infiniteinventory$insertIntoInfinite(player, stack);
    }

    /**
     * 玩家设置为“直接进入无限背包”时，在 Inventory#add 开头拦截：
     * 把物品全部塞进无限背包并取消原版普通背包的放置。
     */
    @Inject(method = "add(ILnet/minecraft/world/item/ItemStack;)Z", at = @At("HEAD"), cancellable = true)
    private void infiniteinventory$addToInfinite(int slot, ItemStack stack, CallbackInfoReturnable<Boolean> cir) {
        Player player = infiniteinventory$getPlayer();
        int moved = infiniteinventory$moveToInfinite(player, stack);
        if (moved > 0) {
            // 原版语义：只要移入了物品就返回 true；只有全部放下时 stack 才会清空
            cir.setReturnValue(stack.isEmpty());
        }
    }

    /**
     * 玩家设置为“普通背包优先”时，原版/模组通过 Inventory#add 塞物品会先尽量塞满普通 36 格；
     * 放不下的剩余部分在这里转入无限背包，并把返回值改成 true，让拾取方正常消耗掉落物。
     */
    @Inject(method = "add(ILnet/minecraft/world/item/ItemStack;)Z", at = @At("RETURN"), cancellable = true)
    private void infiniteinventory$overflowToInfinite(int slot, ItemStack stack, CallbackInfoReturnable<Boolean> cir) {
        if (stack.isEmpty()) {
            return;
        }
        Player player = infiniteinventory$getPlayer();
        if (player == null || player.level().isClientSide || InfiniteInventoryData.isPickupToInfinite(player)) {
            return;
        }
        int moved = infiniteinventory$insertIntoInfinite(player, stack);
        if (moved > 0 && stack.isEmpty()) {
            cir.setReturnValue(true);
        }
    }

    /**
     * 配置为“直接进入无限背包”时，覆盖模组直接调用 placeItemBackInInventory 塞普通背包的情况。
     * 配置为“先放普通背包”时这里不处理，交给原版先填普通背包，满出的部分由下方 drop 注入接管。
     */
    @Inject(method = "placeItemBackInInventory(Lnet/minecraft/world/item/ItemStack;Z)V", at = @At("HEAD"), cancellable = true)
    private void infiniteinventory$placeIntoInfinite(ItemStack stack, boolean sendPacket, CallbackInfo ci) {
        Player player = infiniteinventory$getPlayer();
        int moved = infiniteinventory$moveToInfinite(player, stack);
        if (moved > 0) {
            if (!stack.isEmpty() && player != null) {
                // 极罕见（无限背包达到页数上限）：剩余部分掉落在玩家脚边，避免丢失
                player.drop(stack.copy(), false);
            }
            stack.setCount(0);
            ci.cancel();
        }
    }

    /**
     * 原版 placeItemBackInInventory 在普通背包找不到空位时会直接 player.drop 把物品丢在脚边。
     * 配置为“先放普通背包”时，在 drop 前把剩余物品转入无限背包；无限背包也满时才让原版正常掉落。
     */
    @Inject(
            method = "placeItemBackInInventory(Lnet/minecraft/world/item/ItemStack;Z)V",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/world/entity/player/Player;drop(Lnet/minecraft/world/item/ItemStack;Z)Lnet/minecraft/world/entity/item/ItemEntity;"
            ),
            cancellable = true
    )
    private void infiniteinventory$overflowBeforeDrop(ItemStack stack, boolean sendPacket, CallbackInfo ci) {
        if (stack.isEmpty()) {
            return;
        }
        Player player = infiniteinventory$getPlayer();
        if (player == null || player.level().isClientSide || InfiniteInventoryData.isPickupToInfinite(player)) {
            return;
        }
        int moved = infiniteinventory$insertIntoInfinite(player, stack);
        if (moved > 0 && stack.isEmpty()) {
            // 已全部转入无限背包，跳过原版的 drop
            ci.cancel();
        }
    }
}