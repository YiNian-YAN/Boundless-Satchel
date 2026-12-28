package com.yinian.infiniteinventory;

import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.CapabilityManager;
import net.minecraftforge.common.capabilities.CapabilityToken;

/**
 * 存放本模组的 Forge Capability 引用。
 *
 * <p>这个类刻意只会在 {@code RegisterCapabilitiesEvent} 触发时被首次加载，
 * 确保 {@link CapabilityManager#get(CapabilityToken)} 调用时能力已经可以解析。</p>
 */
public final class ModCapabilities {
    public static final Capability<InfiniteInventoryData> INFINITE_INVENTORY =
            CapabilityManager.get(new CapabilityToken<>() {
            });

    private ModCapabilities() {
    }
}