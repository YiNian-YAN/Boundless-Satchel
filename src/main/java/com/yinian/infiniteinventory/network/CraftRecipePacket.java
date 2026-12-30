package com.yinian.infiniteinventory.network;

import com.yinian.infiniteinventory.menu.InfiniteInventoryMenu;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.network.NetworkEvent;

/**
 * 客户端点击左下角「可合成」列表里的配方时发给服务端：
 * 服务端把配方材料从无限背包摆进左侧 3×3 工作台，由玩家手动取走成品。
 * 携带当前页码与点击时看到的产物，服务端校验列表没有变化后才执行，避免连点时串到别的配方。
 */
public class CraftRecipePacket {
    private final int page;
    private final int recipeSlot;
    private final ItemStack expectedResult;
    /** 是否按住 Shift 点击：true 时尽量把无限背包/普通背包里能摆的材料一次摆满工作台。 */
    private final boolean maxTransfer;

    public CraftRecipePacket(int page, int recipeSlot, ItemStack expectedResult, boolean maxTransfer) {
        this.page = page;
        this.recipeSlot = recipeSlot;
        this.expectedResult = expectedResult;
        this.maxTransfer = maxTransfer;
    }

    public static void encode(CraftRecipePacket msg, FriendlyByteBuf buf) {
        buf.writeVarInt(msg.page);
        buf.writeVarInt(msg.recipeSlot);
        buf.writeItem(msg.expectedResult);
        buf.writeBoolean(msg.maxTransfer);
    }

    public static CraftRecipePacket decode(FriendlyByteBuf buf) {
        return new CraftRecipePacket(buf.readVarInt(), buf.readVarInt(), buf.readItem(), buf.readBoolean());
    }

    public static void handle(CraftRecipePacket msg, Supplier<NetworkEvent.Context> ctxSupplier) {
        NetworkEvent.Context ctx = ctxSupplier.get();
        ctx.enqueueWork(() -> {
            ServerPlayer player = ctx.getSender();
            if (player != null && player.containerMenu instanceof InfiniteInventoryMenu menu) {
                menu.putRecipeIntoWorkbench(msg.page, msg.recipeSlot, msg.expectedResult, msg.maxTransfer);
            }
        });
        ctx.setPacketHandled(true);
    }
}