package com.yinian.infiniteinventory.mixin;

import io.netty.buffer.ByteBuf;
import net.minecraft.network.FriendlyByteBuf;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * 网络同步：原版 writeItemStack/readItem 用 1 个 byte 传数量（最多 127/255），
 * 这里改成 4 个 byte 的 int，让超过 127 的大堆叠在客户端、服务端、其他模组容器之间正常同步。
 * 用 4 个 byte 的 int 同步数量，保证大堆叠在客户端、服务端、其他模组容器之间正常同步。
 */
@Mixin(FriendlyByteBuf.class)
public abstract class FriendlyByteBufMixin {
    @Redirect(
            method = "writeItemStack(Lnet/minecraft/world/item/ItemStack;Z)Lnet/minecraft/network/FriendlyByteBuf;",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/network/FriendlyByteBuf;writeByte(I)Lio/netty/buffer/ByteBuf;")
    ,
            remap = false
    )
    private ByteBuf infiniteinventory$writeBigStackCount(FriendlyByteBuf instance, int count) {
        return instance.writeInt(count);
    }

    @Redirect(
            method = "readItem()Lnet/minecraft/world/item/ItemStack;",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/network/FriendlyByteBuf;readByte()B")
    )
    private byte infiniteinventory$skipByteCount(FriendlyByteBuf instance) {
        // 真正的数量在下面的 ModifyVariable 里用 readInt() 读取
        return 0;
    }

    @ModifyVariable(method = "readItem()Lnet/minecraft/world/item/ItemStack;", at = @At("STORE"), ordinal = 0)
    private int infiniteinventory$readBigStackCount(int original) {
        return ((FriendlyByteBuf) (Object) this).readInt();
    }
}