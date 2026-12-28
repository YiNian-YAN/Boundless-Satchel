package com.yinian.infiniteinventory;

import javax.annotation.Nullable;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.ICapabilityProvider;
import net.minecraftforge.common.util.INBTSerializable;
import net.minecraftforge.common.util.LazyOptional;

/**
 * 挂载在玩家实体上的能力提供者，实现 INBTSerializable 后 Forge 会自动把数据写进玩家存档。
 */
public class InfiniteInventoryProvider implements ICapabilityProvider, INBTSerializable<CompoundTag> {
    private final InfiniteInventoryData data = new InfiniteInventoryData();
    private final LazyOptional<InfiniteInventoryData> optional = LazyOptional.of(() -> data);

    @Override
    public <T> LazyOptional<T> getCapability(Capability<T> cap, @Nullable Direction side) {
        return cap == ModCapabilities.INFINITE_INVENTORY ? optional.cast() : LazyOptional.empty();
    }

    public InfiniteInventoryData getData() {
        return data;
    }

    @Override
    public CompoundTag serializeNBT() {
        return data.save();
    }

    @Override
    public void deserializeNBT(CompoundTag nbt) {
        data.load(nbt);
    }
}