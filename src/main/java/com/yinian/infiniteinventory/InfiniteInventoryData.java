package com.yinian.infiniteinventory;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

/**
 * 一个玩家的无限背包数据。
 *
 * <p>存储按「页」组织，每页 {@value #SLOTS_PER_PAGE} 格（6 行 × 9 列）。
 * 页数没有固定上限：只要玩家继续点“下一页”或继续 Shift 存入物品，
 * 就会自动分配新的空白页，直到 {@link #MAX_PAGES}（5400 万格，仅作为 int 下标的安全上限）。</p>
 */
public class InfiniteInventoryData {
    public static final int SLOTS_PER_PAGE = 54;
    /** 防止 int 下标溢出的安全上限，实际使用中几乎不可能达到。 */
    public static final int MAX_PAGES = 1_000_000;
    /** 无限背包内可堆叠物品的单格上限：约 10.7 亿，实际等于无限堆叠（也避免 int 溢出）。 */
    public static final int UNLIMITED_STACK = Integer.MAX_VALUE / 2;

    /** 物品本身可堆叠（最大堆叠数大于 1）时，在无限背包里就不限制堆叠上限。 */
    public static boolean isUnlimitedStackable(ItemStack stack) {
        return !stack.isEmpty() && stack.getMaxStackSize() > 1;
    }

    private int pages = 1;
    private final List<ItemStack> stacks = new ArrayList<>();
    /** 内容变化计数：菜单用它判断“可合成配方列表”和当前页显示是否需要刷新。 */
    private int modCount;
    /**
     * 拾取的掉落物是否直接进入无限背包。
     * true = 直接进入无限背包；false = 优先进入普通背包，普通背包满后再进入无限背包（默认）。
     * 这是每个玩家自己的设置，支持局内随时切换并随玩家存档保存（PickupToInfinite），
     * 重生/切换维度时由 copyFrom 原样复制给新实体，不会重置；初始值取通用配置的默认值。
     */
    private boolean pickupToInfinite = ModConfig.shouldPickupToInfinite();

    public InfiniteInventoryData() {
        ensureSize(SLOTS_PER_PAGE);
    }

    public boolean isPickupToInfinite() {
        return pickupToInfinite;
    }

    public void setPickupToInfinite(boolean value) {
        this.pickupToInfinite = value;
    }

    /** 切换本玩家的拾取去向，返回切换后的状态（true = 直接进入无限背包）。 */
    public boolean togglePickupToInfinite() {
        this.pickupToInfinite = !this.pickupToInfinite;
        return this.pickupToInfinite;
    }

    /** 读取玩家当前的拾取去向设置；读不到玩家数据时退回通用配置的默认值。 */
    public static boolean isPickupToInfinite(Player player) {
        if (player == null) {
            return ModConfig.shouldPickupToInfinite();
        }
        return player.getCapability(ModCapabilities.INFINITE_INVENTORY).resolve()
                .map(InfiniteInventoryData::isPickupToInfinite)
                .orElseGet(ModConfig::shouldPickupToInfinite);
    }

    /** 切换玩家拾取去向并返回切换后的状态；没有玩家数据时只返回配置默认值。 */
    public static boolean togglePickupToInfinite(Player player) {
        if (player == null) {
            return ModConfig.shouldPickupToInfinite();
        }
        return player.getCapability(ModCapabilities.INFINITE_INVENTORY).resolve()
                .map(InfiniteInventoryData::togglePickupToInfinite)
                .orElseGet(ModConfig::shouldPickupToInfinite);
    }

    public int getPages() {
        return pages;
    }

    public int getModCount() {
        return modCount;
    }

    public int getSlotCount() {
        return pages * SLOTS_PER_PAGE;
    }

    /** 在末尾新增一页空白页。 */
    public void addPage() {
        setPages(pages + 1);
    }

    public void setPages(int newPages) {
        int clamped = Math.max(1, Math.min(MAX_PAGES, newPages));
        this.pages = clamped;
        int targetSize = clamped * SLOTS_PER_PAGE;
        ensureSize(targetSize);
        // 缩减页数（例如整理全部后）时，把多余的槽位裁掉，避免残留的旧数据被再次保存
        while (stacks.size() > targetSize) {
            stacks.remove(stacks.size() - 1);
        }
        this.modCount++;
    }

    private void ensureSize(int slotCount) {
        while (stacks.size() < slotCount) {
            stacks.add(ItemStack.EMPTY);
        }
    }

    private void ensureSlotCapacity(int index) {
        if (index < stacks.size()) {
            return;
        }
        int neededPages = (index + 1 + SLOTS_PER_PAGE - 1) / SLOTS_PER_PAGE;
        if (neededPages > pages) {
            pages = Math.min(neededPages, MAX_PAGES);
        }
        ensureSize(Math.min(pages * SLOTS_PER_PAGE, index + 1));
    }

    public ItemStack getStack(int index) {
        if (index < 0 || index >= stacks.size()) {
            return ItemStack.EMPTY;
        }
        return stacks.get(index);
    }

    public void setStack(int index, ItemStack stack) {
        if (index < 0 || index >= MAX_PAGES * SLOTS_PER_PAGE) {
            return;
        }
        ensureSlotCapacity(index);
        if (index >= stacks.size()) {
            return;
        }
        stacks.set(index, stack == null || stack.isEmpty() ? ItemStack.EMPTY : stack);
        this.modCount++;
    }

    /** 从指定槽位取出最多 amount 个物品（等价于 Container#removeItem）。 */
    public ItemStack removeStack(int index, int amount) {
        if (amount <= 0) {
            return ItemStack.EMPTY;
        }
        ItemStack current = getStack(index);
        if (current.isEmpty()) {
            return ItemStack.EMPTY;
        }
        ItemStack taken = current.split(amount);
        if (current.isEmpty()) {
            stacks.set(index, ItemStack.EMPTY);
        }
        this.modCount++;
        return taken;
    }

    /**
     * 把一整叠物品塞进无限背包：
     * 先合并到已有的同类堆，再放进第一个空格，所有已分配页都满了就自动开新页。
     *
     * @return 没有放下的剩余物品（全部放下时为空）
     */
    public ItemStack insertStack(ItemStack incoming) {
        if (incoming.isEmpty()) {
            return ItemStack.EMPTY;
        }
        ItemStack remaining = incoming.copy();
        int limit = isUnlimitedStackable(remaining) ? UNLIMITED_STACK : remaining.getMaxStackSize();

        // 1. 合并到已有的同类物品堆（可堆叠物品不受原版/其他模组的堆叠上限限制）
        for (int i = 0; i < stacks.size() && !remaining.isEmpty(); i++) {
            ItemStack existing = stacks.get(i);
            if (existing.isEmpty() || !ItemStack.isSameItemSameTags(existing, remaining)) {
                continue;
            }
            int max = isUnlimitedStackable(existing) ? UNLIMITED_STACK : Math.min(existing.getMaxStackSize(), limit);
            if (existing.getCount() >= max) {
                continue;
            }
            int move = (int) Math.min((long) (max - existing.getCount()), (long) remaining.getCount());
            if (move <= 0) {
                continue;
            }
            existing.grow(move);
            remaining.shrink(move);
            this.modCount++;
        }

        // 2. 放进第一个空格（一堆可能分到多个空格，但正常不超过 1 格）
        if (!remaining.isEmpty()) {
            for (int i = 0; i < stacks.size() && !remaining.isEmpty(); i++) {
                if (stacks.get(i).isEmpty()) {
                    int place = Math.min(remaining.getCount(), limit);
                    stacks.set(i, remaining.copyWithCount(place));
                    remaining.shrink(place);
                    this.modCount++;
                }
            }
        }

        // 3. 已分配的所有页都满了：自动开一页新的
        if (!remaining.isEmpty() && pages < MAX_PAGES) {
            addPage();
            int firstSlotOfNewPage = (pages - 1) * SLOTS_PER_PAGE;
            for (int i = firstSlotOfNewPage; i < stacks.size() && !remaining.isEmpty(); i++) {
                if (stacks.get(i).isEmpty()) {
                    int place = Math.min(remaining.getCount(), limit);
                    stacks.set(i, remaining.copyWithCount(place));
                    remaining.shrink(place);
                    this.modCount++;
                }
            }
        }

        return remaining;
    }

    public CompoundTag save() {
        CompoundTag tag = new CompoundTag();
        tag.putInt("Pages", pages);
        tag.putBoolean("PickupToInfinite", pickupToInfinite);
        ListTag items = new ListTag();
        for (int i = 0; i < stacks.size(); i++) {
            ItemStack stack = stacks.get(i);
            if (stack.isEmpty()) {
                continue;
            }
            CompoundTag entry = new CompoundTag();
            entry.putInt("Slot", i);
            // 单独保存数量（原版 ItemStack 的 Count 是 byte，超过 255 会溢出），Item 里只存 1 个的原样数据
            entry.putInt("StackCount", stack.getCount());
            entry.put("Item", stack.copyWithCount(1).save(new CompoundTag()));
            items.add(entry);
        }
        tag.put("Items", items);
        return tag;
    }

    public void load(CompoundTag tag) {
        stacks.clear();
        int savedPages = tag.contains("Pages", Tag.TAG_ANY_NUMERIC) ? tag.getInt("Pages") : 1;
        pages = Math.max(1, Math.min(MAX_PAGES, savedPages));
        // 旧版本存档没有这个字段时，使用通用配置里的默认值
        pickupToInfinite = tag.contains("PickupToInfinite")
                ? tag.getBoolean("PickupToInfinite")
                : ModConfig.shouldPickupToInfinite();
        ensureSize(pages * SLOTS_PER_PAGE);

        ListTag items = tag.getList("Items", Tag.TAG_COMPOUND);
        for (int i = 0; i < items.size(); i++) {
            CompoundTag entry = items.getCompound(i);
            int slot = entry.getInt("Slot");
            if (slot < 0 || slot >= MAX_PAGES * SLOTS_PER_PAGE) {
                continue;
            }
            ItemStack stack = ItemStack.of(entry.getCompound("Item"));
            if (stack.isEmpty()) {
                continue;
            }
            if (entry.contains("StackCount", Tag.TAG_ANY_NUMERIC)) {
                int count = entry.getInt("StackCount");
                if (count > 0) {
                    stack.setCount(count);
                }
            }
            ensureSlotCapacity(slot);
            if (slot < stacks.size()) {
                stacks.set(slot, stack);
            }
        }
        this.modCount++;
    }

    public void copyFrom(InfiniteInventoryData other) {
        this.pages = other.pages;
        this.pickupToInfinite = other.pickupToInfinite;
        this.stacks.clear();
        for (ItemStack stack : other.stacks) {
            this.stacks.add(stack.copy());
        }
        ensureSize(this.pages * SLOTS_PER_PAGE);
        this.modCount++;
    }
}