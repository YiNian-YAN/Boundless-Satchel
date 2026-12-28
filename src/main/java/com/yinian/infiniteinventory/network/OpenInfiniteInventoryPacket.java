package com.yinian.infiniteinventory.network;

import com.yinian.infiniteinventory.menu.InfiniteInventoryMenu;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraftforge.network.NetworkEvent;

/**
 * 客户端按下快捷键后发给服务端，请求打开无限背包界面。
 */
public class OpenInfiniteInventoryPacket {
    public OpenInfiniteInventoryPacket() {
    }

    public static void encode(OpenInfiniteInventoryPacket msg, FriendlyByteBuf buf) {
        // 无负载
    }

    public static OpenInfiniteInventoryPacket decode(FriendlyByteBuf buf) {
        return new OpenInfiniteInventoryPacket();
    }

    public static void handle(OpenInfiniteInventoryPacket msg, Supplier<NetworkEvent.Context> ctxSupplier) {
        NetworkEvent.Context ctx = ctxSupplier.get();
        ctx.enqueueWork(() -> {
            ServerPlayer player = ctx.getSender();
            if (player != null) {
                player.openMenu(new SimpleMenuProvider(
                        (windowId, inv, p) -> new InfiniteInventoryMenu(windowId, inv),
                        InfiniteInventoryMenu.TITLE));
            }
        });
        ctx.setPacketHandled(true);
    }
}