package com.yinian.infiniteinventory;

import com.yinian.infiniteinventory.menu.ModMenus;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.config.ModConfig;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;

/**
 * 无限背包模组入口。
 *
 * <p>模组为每个玩家挂载一份无限容量的分页存储（每页 54 格），
 * 通过按键打开独立背包界面，把物品 Shift 点击即可存入无限空间。</p>
 */
@Mod(InfiniteInventoryMod.MODID)
public class InfiniteInventoryMod {
    public static final String MODID = "infiniteinventory";

    public InfiniteInventoryMod() {
        ModLoadingContext.get().registerConfig(ModConfig.Type.COMMON,
                com.yinian.infiniteinventory.ModConfig.SPEC, "infiniteinventory-common.toml");

        IEventBus modBus = FMLJavaModLoadingContext.get().getModEventBus();
        ModMenus.register(modBus);

        modBus.addListener(ModEvents::commonSetup);
        modBus.addListener(ModEvents::registerCapabilities);
    }

    public static ResourceLocation id(String path) {
        return new ResourceLocation(MODID, path);
    }
}