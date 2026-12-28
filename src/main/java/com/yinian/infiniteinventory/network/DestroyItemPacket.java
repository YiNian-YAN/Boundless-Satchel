package com.yinian.infiniteinventory.network;

import com.yinian.infiniteinventory.menu.InfiniteInventoryMenu;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

/**
 * 客户端在无限背包界面内快捷销毁某个槽位物品时发给服务端。
 */
public class DestroyItemPacket {
    private final int slotIndex;

    public DestroyItemPacket(int slotIndex) {
        this.slotIndex = slotIndex;
    }

    public static void encode(DestroyItemPacket msg, FriendlyByteBuf buf) {
        buf.writeVarInt(msg.slotIndex);
    }

    public static DestroyItemPacket decode(FriendlyByteBuf buf) {
        return new DestroyItemPacket(buf.readVarInt());
    }

    public static void handle(DestroyItemPacket msg, Supplier<NetworkEvent.Context> ctxSupplier) {
        NetworkEvent.Context ctx = ctxSupplier.get();
        ctx.enqueueWork(() -> {
            ServerPlayer player = ctx.getSender();
            if (player != null && player.containerMenu instanceof InfiniteInventoryMenu menu) {
                menu.quickDestroy(msg.slotIndex);
            }
        });
        ctx.setPacketHandled(true);
    }
}