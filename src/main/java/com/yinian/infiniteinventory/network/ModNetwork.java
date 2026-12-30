package com.yinian.infiniteinventory.network;

import com.yinian.infiniteinventory.InfiniteInventoryMod;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.simple.SimpleChannel;

public final class ModNetwork {
    private static final String PROTOCOL_VERSION = "5";

    public static final SimpleChannel CHANNEL = NetworkRegistry.ChannelBuilder
            .named(new ResourceLocation(InfiniteInventoryMod.MODID, "main"))
            .networkProtocolVersion(() -> PROTOCOL_VERSION)
            .clientAcceptedVersions(PROTOCOL_VERSION::equals)
            .serverAcceptedVersions(PROTOCOL_VERSION::equals)
            .simpleChannel();

    private ModNetwork() {
    }

    public static void register() {
        int id = 0;
        CHANNEL.registerMessage(id++, OpenInfiniteInventoryPacket.class,
                OpenInfiniteInventoryPacket::encode,
                OpenInfiniteInventoryPacket::decode,
                OpenInfiniteInventoryPacket::handle);
        CHANNEL.registerMessage(id++, UpdateFilterPacket.class,
                UpdateFilterPacket::encode,
                UpdateFilterPacket::decode,
                UpdateFilterPacket::handle);
        CHANNEL.registerMessage(id++, DestroyItemPacket.class,
                DestroyItemPacket::encode,
                DestroyItemPacket::decode,
                DestroyItemPacket::handle);
        CHANNEL.registerMessage(id++, InsertCarriedPacket.class,
                InsertCarriedPacket::encode,
                InsertCarriedPacket::decode,
                InsertCarriedPacket::handle);
        CHANNEL.registerMessage(id++, TogglePickupPacket.class,
                TogglePickupPacket::encode,
                TogglePickupPacket::decode,
                TogglePickupPacket::handle);
        CHANNEL.registerMessage(id++, CraftRecipePacket.class,
                CraftRecipePacket::encode,
                CraftRecipePacket::decode,
                CraftRecipePacket::handle);
        CHANNEL.registerMessage(id++, JeiTransferRecipePacket.class,
                JeiTransferRecipePacket::encode,
                JeiTransferRecipePacket::decode,
                JeiTransferRecipePacket::handle);
        CHANNEL.registerMessage(id++, SyncJeiRecipesPacket.class,
                SyncJeiRecipesPacket::encode,
                SyncJeiRecipesPacket::decode,
                SyncJeiRecipesPacket::handle);
    }
}