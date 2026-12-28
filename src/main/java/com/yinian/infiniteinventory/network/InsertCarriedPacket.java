package com.yinian.infiniteinventory.network;

import com.yinian.infiniteinventory.menu.InfiniteInventoryMenu;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

/**
 * 客户端在筛选视图的空槽位（未映射槽位）点击时，把光标上的物品直接存入无限背包。
 * single=true 表示右键只放 1 个。
 */
public class InsertCarriedPacket {
    private final boolean single;

    public InsertCarriedPacket(boolean single) {
        this.single = single;
    }

    public static void encode(InsertCarriedPacket msg, FriendlyByteBuf buf) {
        buf.writeBoolean(msg.single);
    }

    public static InsertCarriedPacket decode(FriendlyByteBuf buf) {
        return new InsertCarriedPacket(buf.readBoolean());
    }

    public static void handle(InsertCarriedPacket msg, Supplier<NetworkEvent.Context> ctxSupplier) {
        NetworkEvent.Context ctx = ctxSupplier.get();
        ctx.enqueueWork(() -> {
            ServerPlayer player = ctx.getSender();
            if (player != null && player.containerMenu instanceof InfiniteInventoryMenu menu) {
                menu.insertCarriedIntoStorage(msg.single);
            }
        });
        ctx.setPacketHandled(true);
    }
}