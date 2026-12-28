package com.yinian.infiniteinventory.network;

import com.yinian.infiniteinventory.InfiniteInventoryData;
import com.yinian.infiniteinventory.ModEvents;
import com.yinian.infiniteinventory.menu.InfiniteInventoryMenu;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

/**
 * 客户端按下“切换掉落物拾取去向”快捷键时发给服务端，
 * 切换该玩家自己的设置（直接进无限背包 / 普通背包优先、满了再进无限背包）并在动作栏提示。
 */
public class TogglePickupPacket {
    public TogglePickupPacket() {
    }

    public static void encode(TogglePickupPacket msg, FriendlyByteBuf buf) {
    }

    public static TogglePickupPacket decode(FriendlyByteBuf buf) {
        return new TogglePickupPacket();
    }

    public static void handle(TogglePickupPacket msg, Supplier<NetworkEvent.Context> ctxSupplier) {
        NetworkEvent.Context ctx = ctxSupplier.get();
        ctx.enqueueWork(() -> {
            ServerPlayer player = ctx.getSender();
            if (player == null) {
                return;
            }
            boolean nowInfinite = InfiniteInventoryData.togglePickupToInfinite(player);
            if (player.containerMenu instanceof InfiniteInventoryMenu menu) {
                menu.syncPickupDestination();
            }
            ModEvents.notifyPickupDestination(player, nowInfinite);
        });
        ctx.setPacketHandled(true);
    }
}