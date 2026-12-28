package com.yinian.infiniteinventory.mixin;

import com.yinian.infiniteinventory.global.GlobalStackRules;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * 客户端显示：所有容器/背包槽位里的超大数量显示成 1.2K / 34M / 1.0B 这样的缩写，
 * 并且自动缩放字号保证不会撑出 16x16 的槽位。
 */
@Mixin(GuiGraphics.class)
public abstract class GuiGraphicsMixin {
    @Redirect(
            method = "renderItemDecorations(Lnet/minecraft/client/gui/Font;Lnet/minecraft/world/item/ItemStack;IILjava/lang/String;)V",
            at = @At(value = "INVOKE", target = "Ljava/lang/String;valueOf(I)Ljava/lang/String;")
    )
    private String infiniteinventory$formatStackCount(int count) {
        return GlobalStackRules.formatDisplayCount(count);
    }

    @Redirect(
            method = "renderItemDecorations(Lnet/minecraft/client/gui/Font;Lnet/minecraft/world/item/ItemStack;IILjava/lang/String;)V",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/client/gui/GuiGraphics;drawString(Lnet/minecraft/client/gui/Font;Ljava/lang/String;IIIZ)I"
            )
    )
    private int infiniteinventory$drawScaledStackCount(GuiGraphics instance, Font font, String text,
                                                        int x, int y, int color, boolean shadow) {
        if (text == null || text.isEmpty()) {
            return instance.drawString(font, text, x, y, color, shadow);
        }
        int textWidth = font.width(text);
        if (textWidth <= 14) {
            return instance.drawString(font, text, x, y, color, shadow);
        }
        // 数量文字向右下角对齐并整体缩小到槽位宽度内
        float scale = 14.0F / (float) textWidth;
        var pose = instance.pose();
        pose.pushPose();
        pose.translate((float) (x + textWidth), (float) (y + 7), 0.0F);
        pose.scale(scale, scale, 1.0F);
        pose.translate((float) -(x + textWidth), (float) -(y + 7), 0.0F);
        int result = instance.drawString(font, text, x, y, color, shadow);
        pose.popPose();
        return result;
    }
}