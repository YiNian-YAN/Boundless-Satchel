package com.yinian.infiniteinventory;

import net.minecraftforge.common.ForgeConfigSpec;

/**
 * 模组通用配置。配置文件位置：config/infiniteinventory-common.toml
 *
 * <p>这里的 pickupDestination 只是新玩家的默认拾取去向；游戏内可以按 M 键或点击无限背包界面
 * 下方的按钮随时切换，每个玩家自己的选择会单独保存在玩家存档里。</p>
 */
public final class ModConfig {
    /** 掉落物拾取去向。 */
    public enum PickupDestination {
        /** 掉落物自动进入无限背包。 */
        INFINITE_BACKPACK,
        /** 掉落物优先进入玩家普通背包，普通背包满后进入无限背包（默认）。 */
        PLAYER_INVENTORY
    }

    private static final ForgeConfigSpec.Builder BUILDER = new ForgeConfigSpec.Builder();

    public static final ForgeConfigSpec.EnumValue<PickupDestination> PICKUP_DESTINATION = BUILDER
            .comment(
                    "拾取去向的默认值（仅作为新玩家的初始设置；游戏内按 M 键或点击无限背包界面按钮可随时切换，选择会记入玩家存档，死亡后保持不变）。",
                    "PLAYER_INVENTORY = 优先进入玩家普通背包，普通背包满后自动进入无限背包（默认）",
                    "INFINITE_BACKPACK = 自动进入无限背包",
                    "Drop pickup destination: PLAYER_INVENTORY (default, normal inventory first, then infinite backpack when full) or INFINITE_BACKPACK."
            )
            .defineEnum("pickupDestination", PickupDestination.PLAYER_INVENTORY);

    public static final ForgeConfigSpec SPEC = BUILDER.build();

    private ModConfig() {
    }

    /** 当前是否把拾取的掉落物放入无限背包。 */
    public static boolean shouldPickupToInfinite() {
        return PICKUP_DESTINATION.get() == PickupDestination.INFINITE_BACKPACK;
    }
}