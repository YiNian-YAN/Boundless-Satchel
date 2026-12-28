package com.yinian.infiniteinventory;

import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.BowItem;
import net.minecraft.world.item.CrossbowItem;
import net.minecraft.world.item.ElytraItem;
import net.minecraft.world.item.FishingRodItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.PotionItem;
import net.minecraft.world.item.ShearsItem;
import net.minecraft.world.item.ShieldItem;
import net.minecraft.world.item.TieredItem;
import net.minecraft.world.item.TridentItem;

/**
 * 无限背包界面的物品分类（客户端/服务端共用）。
 */
public enum ItemCategory {
    ALL("gui.infiniteinventory.cat.all"),
    BLOCKS("gui.infiniteinventory.cat.blocks"),
    TOOLS("gui.infiniteinventory.cat.tools"),
    EQUIPMENT("gui.infiniteinventory.cat.equipment"),
    FOOD("gui.infiniteinventory.cat.food"),
    POTION("gui.infiniteinventory.cat.potion"),
    OTHER("gui.infiniteinventory.cat.other");

    private static final ItemCategory[] VALUES = values();

    private final String translationKey;

    ItemCategory(String translationKey) {
        this.translationKey = translationKey;
    }

    public int id() {
        return this.ordinal();
    }

    public String translationKey() {
        return this.translationKey;
    }

    public static int count() {
        return VALUES.length;
    }

    public static ItemCategory byId(int id) {
        return id >= 0 && id < VALUES.length ? VALUES[id] : ALL;
    }

    public static int clamp(int id) {
        return Math.max(0, Math.min(VALUES.length - 1, id));
    }

    /** 判断物品是否属于指定分类。 */
    public static boolean matches(int categoryId, ItemStack stack) {
        ItemCategory category = byId(categoryId);
        Item item = stack.getItem();
        return switch (category) {
            case ALL -> true;
            case BLOCKS -> item instanceof BlockItem;
            case TOOLS -> item instanceof TieredItem
                    || item instanceof ShearsItem
                    || item instanceof FishingRodItem
                    || item instanceof BowItem
                    || item instanceof CrossbowItem
                    || item instanceof TridentItem;
            case EQUIPMENT -> item instanceof ArmorItem
                    || item instanceof ShieldItem
                    || item instanceof ElytraItem;
            case FOOD -> stack.isEdible();
            case POTION -> item instanceof PotionItem;
            case OTHER -> true;
        };
    }
}