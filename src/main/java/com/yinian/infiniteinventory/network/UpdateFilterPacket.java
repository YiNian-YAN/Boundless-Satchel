package com.yinian.infiniteinventory.network;

import com.yinian.infiniteinventory.menu.InfiniteInventoryMenu;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

/**
 * 客户端修改无限背包界面的搜索词 / 分类筛选时发给服务端。
 */
public class UpdateFilterPacket {
    private final String query;
    private final int category;

    public UpdateFilterPacket(String query, int category) {
        this.query = query == null ? "" : query;
        this.category = category;
    }

    public static void encode(UpdateFilterPacket msg, FriendlyByteBuf buf) {
        buf.writeUtf(msg.query, 50);
        buf.writeVarInt(msg.category);
    }

    public static UpdateFilterPacket decode(FriendlyByteBuf buf) {
        return new UpdateFilterPacket(buf.readUtf(50), buf.readVarInt());
    }

    public static void handle(UpdateFilterPacket msg, Supplier<NetworkEvent.Context> ctxSupplier) {
        NetworkEvent.Context ctx = ctxSupplier.get();
        ctx.enqueueWork(() -> {
            ServerPlayer player = ctx.getSender();
            if (player != null && player.containerMenu instanceof InfiniteInventoryMenu menu) {
                menu.applyFilter(msg.query, msg.category);
            }
        });
        ctx.setPacketHandled(true);
    }
}