package com.yinian.infiniteinventory.client;

import com.yinian.infiniteinventory.InfiniteInventoryMod;
import com.yinian.infiniteinventory.network.ModNetwork;
import com.yinian.infiniteinventory.network.OpenInfiniteInventoryPacket;
import com.yinian.infiniteinventory.network.TogglePickupPacket;
import net.minecraft.client.Minecraft;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = InfiniteInventoryMod.MODID, value = Dist.CLIENT)
public final class ClientForgeEvents {
    private ClientForgeEvents() {
    }

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null) {
            return;
        }
        if (mc.screen != null) {
            // 打开着界面（例如在搜索框里打字）时不触发快捷键，避免把字母当成开背包或切换拾取去向
            while (KeyBindings.OPEN_INFINITE_INVENTORY.consumeClick()) {
                // 丢弃排队中的点击
            }
            while (KeyBindings.TOGGLE_PICKUP.consumeClick()) {
                // 丢弃排队中的点击
            }
            return;
        }
        while (KeyBindings.OPEN_INFINITE_INVENTORY.consumeClick()) {
            ModNetwork.CHANNEL.sendToServer(new OpenInfiniteInventoryPacket());
        }
        while (KeyBindings.TOGGLE_PICKUP.consumeClick()) {
            ModNetwork.CHANNEL.sendToServer(new TogglePickupPacket());
        }
    }
}