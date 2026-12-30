package com.yinian.infiniteinventory;

import com.yinian.infiniteinventory.menu.InfiniteInventoryMenu;
import com.yinian.infiniteinventory.network.ModNetwork;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.stats.Stats;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.common.capabilities.RegisterCapabilitiesEvent;
import net.minecraftforge.event.AttachCapabilitiesEvent;
import net.minecraftforge.event.ForgeEventFactory;
import net.minecraftforge.event.entity.player.EntityItemPickupEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;

/**
 * 模组事件监听。通用事件（AttachCapabilitiesEvent 等）通过 @EventBusSubscriber 注册，
 * 避免 addListener 无法注册泛型事件的问题。
 */
@Mod.EventBusSubscriber(modid = InfiniteInventoryMod.MODID)
public final class ModEvents {
    private ModEvents() {
    }

    public static void commonSetup(FMLCommonSetupEvent event) {
        event.enqueueWork(ModNetwork::register);
    }

    public static void registerCapabilities(RegisterCapabilitiesEvent event) {
        // Forge 1.20.1 的写法：注册能力接口/类型本身，提供者通过 AttachCapabilitiesEvent 挂载
        event.register(InfiniteInventoryData.class);
    }

    @SubscribeEvent
    public static void attachCapabilities(AttachCapabilitiesEvent<Entity> event) {
        if (event.getObject() instanceof Player) {
            // 沿用旧版能力键，确保从 1.2.10 及更早版本升级时仍能读到玩家原有的无界行囊数据
            event.addCapability(InfiniteInventoryMod.legacyId("infinite_inventory"), new InfiniteInventoryProvider());
        }
    }

    /** 玩家死亡重生或切换维度时，把旧实体的无限背包数据复制到新实体。 */
    @SubscribeEvent
    public static void onPlayerClone(PlayerEvent.Clone event) {
        event.getOriginal().reviveCaps();
        event.getOriginal().getCapability(ModCapabilities.INFINITE_INVENTORY).ifPresent(oldData -> {
            event.getEntity().getCapability(ModCapabilities.INFINITE_INVENTORY).ifPresent(newData -> {
                // 注意方向：把旧玩家的数据复制进新玩家，而不是反过来
                newData.copyFrom(oldData);
            });
        });
        event.getOriginal().invalidateCaps();
    }

    /** 在玩家动作栏提示当前的掉落物拾取去向。 */
    public static void notifyPickupDestination(Player player, boolean infinite) {
        player.displayClientMessage(Component.translatable(infinite
                ? "message.infiniteinventory.pickup_infinite"
                : "message.infiniteinventory.pickup_player"), true);
    }

    /**
     * 自动拾取：玩家即将捡起地面掉落物时，按该玩家当前的拾取去向设置处理。
     * 设置为“直接进入无限背包”时直接存入无限背包，不再占普通 36 格背包；
     * 设置为“普通背包优先”时交回原版拾取流程，普通背包满后由 InventoryMixin 把剩余部分转入无限背包。
     */
    @SubscribeEvent
    public static void onItemPickup(EntityItemPickupEvent event) {
        Player player = event.getEntity();
        if (player.level().isClientSide) {
            return;
        }
        ItemEntity itemEntity = event.getItem();
        ItemStack stack = itemEntity.getItem();
        if (stack.isEmpty()) {
            return;
        }
        InfiniteInventoryData data = player.getCapability(ModCapabilities.INFINITE_INVENTORY).resolve().orElse(null);
        if (data == null) {
            return;
        }
        if (!data.isPickupToInfinite()) {
            return;
        }
        int originalCount = stack.getCount();
        ItemStack leftover = data.insertStack(stack);
        int moved = originalCount - leftover.getCount();
        if (moved <= 0) {
            return;
        }

        InfiniteInventoryMenu.notifyDataChanged(player);

        if (leftover.isEmpty()) {
            ItemStack picked = stack.copy();
            picked.setCount(moved);
            // 取消事件：阻止原版把物品塞进普通背包
            event.setCanceled(true);
            if (player instanceof ServerPlayer serverPlayer) {
                ForgeEventFactory.firePlayerItemPickupEvent(serverPlayer, itemEntity, picked);
                serverPlayer.take(itemEntity, moved);
                serverPlayer.awardStat(Stats.ITEM_PICKED_UP.get(picked.getItem()), moved);
                serverPlayer.onItemPickup(itemEntity);
                // 清空实体里的物品再移除，避免同一刻被其他玩家重复触发拾取
                itemEntity.setItem(ItemStack.EMPTY);
                itemEntity.discard();
            } else {
                itemEntity.setItem(ItemStack.EMPTY);
                itemEntity.discard();
            }
        } else {
            // 极罕见情况（无限背包已到页数上限）：把剩下的数量留给原版继续拾取
            stack.setCount(leftover.getCount());
        }
    }
}