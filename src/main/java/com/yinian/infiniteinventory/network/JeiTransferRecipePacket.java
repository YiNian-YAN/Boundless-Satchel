package com.yinian.infiniteinventory.network;

import com.yinian.infiniteinventory.menu.InfiniteInventoryMenu;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

/**
 * JEI 等物品管理器的“+”按钮：把配方材料一键摆进无限背包界面的左侧 3×3 工作台。
 * maxTransfer 为 true（Shift+左键“+”）时，把无限背包里能装进工作台的所有材料都摆进去。
 */
public class JeiTransferRecipePacket {
    private final ResourceLocation recipeId;
    private final boolean maxTransfer;

    public JeiTransferRecipePacket(ResourceLocation recipeId, boolean maxTransfer) {
        this.recipeId = recipeId;
        this.maxTransfer = maxTransfer;
    }

    public static void encode(JeiTransferRecipePacket msg, FriendlyByteBuf buf) {
        buf.writeResourceLocation(msg.recipeId);
        buf.writeBoolean(msg.maxTransfer);
    }

    public static JeiTransferRecipePacket decode(FriendlyByteBuf buf) {
        return new JeiTransferRecipePacket(buf.readResourceLocation(), buf.readBoolean());
    }

    public static void handle(JeiTransferRecipePacket msg, Supplier<NetworkEvent.Context> ctxSupplier) {
        NetworkEvent.Context ctx = ctxSupplier.get();
        ctx.enqueueWork(() -> {
            ServerPlayer player = ctx.getSender();
            if (player != null && player.containerMenu instanceof InfiniteInventoryMenu menu) {
                menu.transferRecipeFromJei(msg.recipeId, msg.maxTransfer);
            }
        });
        ctx.setPacketHandled(true);
    }
}