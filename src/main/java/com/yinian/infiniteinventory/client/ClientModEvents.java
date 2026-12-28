package com.yinian.infiniteinventory.client;

import com.yinian.infiniteinventory.InfiniteInventoryMod;
import com.yinian.infiniteinventory.menu.InfiniteInventoryScreen;
import com.yinian.infiniteinventory.menu.ModMenus;
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;

@Mod.EventBusSubscriber(modid = InfiniteInventoryMod.MODID,
        bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class ClientModEvents {
    private ClientModEvents() {
    }

    @SubscribeEvent
    public static void onClientSetup(FMLClientSetupEvent event) {
        event.enqueueWork(() -> MenuScreens.register(
                ModMenus.INFINITE_INVENTORY.get(), InfiniteInventoryScreen::new));
    }

    @SubscribeEvent
    public static void onRegisterKeyMappings(RegisterKeyMappingsEvent event) {
        event.register(KeyBindings.OPEN_INFINITE_INVENTORY);
        event.register(KeyBindings.TOGGLE_PICKUP);
    }
}