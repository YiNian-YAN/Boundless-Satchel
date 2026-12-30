package com.yinian.infiniteinventory.network;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

/**
 * 服务端 -> 客户端：同步当前（无限背包 + 玩家背包 + 工作台）能凑齐材料的全部合成配方 ID，
 * 让 JEI 的“+”按钮准确判断哪些配方缺少材料（不能只看客户端当前页里同步到的 54 格）。
 */
public class SyncJeiRecipesPacket {
    private final List<ResourceLocation> recipeIds;

    public SyncJeiRecipesPacket(List<ResourceLocation> recipeIds) {
        this.recipeIds = recipeIds == null ? new ArrayList<>() : recipeIds;
    }

    public static void encode(SyncJeiRecipesPacket msg, FriendlyByteBuf buf) {
        buf.writeVarInt(msg.recipeIds.size());
        for (ResourceLocation id : msg.recipeIds) {
            buf.writeResourceLocation(id);
        }
    }

    public static SyncJeiRecipesPacket decode(FriendlyByteBuf buf) {
        int size = buf.readVarInt();
        List<ResourceLocation> ids = new ArrayList<>(Math.max(0, size));
        for (int i = 0; i < size; i++) {
            ids.add(buf.readResourceLocation());
        }
        return new SyncJeiRecipesPacket(ids);
    }

    public static void handle(SyncJeiRecipesPacket msg, Supplier<NetworkEvent.Context> ctxSupplier) {
        NetworkEvent.Context ctx = ctxSupplier.get();
        ctx.enqueueWork(() -> DistExecutor.unsafeRunWhenOn(
                net.minecraftforge.api.distmarker.Dist.CLIENT,
                () -> () -> ClientJeiRecipeSync.apply(msg.recipeIds)));
        ctx.setPacketHandled(true);
    }
}