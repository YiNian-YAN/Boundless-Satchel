package com.yinian.infiniteinventory.menu;

import com.yinian.infiniteinventory.InfiniteInventoryData;
import com.yinian.infiniteinventory.ItemCategory;
import com.yinian.infiniteinventory.ModCapabilities;
import com.yinian.infiniteinventory.ModEvents;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import javax.annotation.Nullable;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.DataSlot;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.registries.ForgeRegistries;

/**
 * 无限背包的容器菜单。
 *
 * <p>服务端的 54 个存储槽直接读写玩家 Capability 中“当前页”对应的 54 个槽位；
 * 客户端只是一个普通的 SimpleContainer，由原版容器同步包保持与服务端一致。</p>
 *
 * <p>支持搜索与分类筛选：筛选生效时，54 个显示槽位映射到所有页中符合条件的真实槽位，
 * 按每页 54 个分页展示；另外在最右侧提供一个放入即销毁的垃圾桶槽位。</p>
 */
public class InfiniteInventoryMenu extends AbstractContainerMenu {
    public static final int ROWS = 6;
    public static final int COLS = 9;
    public static final int STORAGE_SLOTS = ROWS * COLS; // 54
    public static final int PLAYER_INV_START = STORAGE_SLOTS; // 54
    public static final int PLAYER_INV_END = PLAYER_INV_START + 36; // 90
    public static final int TRASH_SLOT_INDEX = PLAYER_INV_END; // 90

    public static final int IMAGE_WIDTH = 222;
    public static final int IMAGE_HEIGHT = 284;
    public static final int SEARCH_X = 16;
    public static final int SEARCH_Y = 20;
    public static final int SEARCH_W = 88;
    public static final int SEARCH_H = 14;
    public static final int CATEGORY_X = 106;
    public static final int CATEGORY_Y = 20;
    public static final int CATEGORY_W = 100;
    public static final int CATEGORY_H = 14;
    public static final int STORAGE_X = 16;
    public static final int STORAGE_Y = 40;
    public static final int NAV_Y = 150;
    public static final int PICKUP_X = 16;
    public static final int PICKUP_Y = 170;
    public static final int PICKUP_W = 132;
    public static final int PICKUP_H = 16;
    public static final int TRASH_X = 190;
    public static final int TRASH_Y = 92;
    public static final int INV_X = 16;
    public static final int INV_Y = 204;
    public static final int HOTBAR_Y = 260;

    public static final int BUTTON_FIRST = 0;
    public static final int BUTTON_PREV = 1;
    public static final int BUTTON_NEXT = 2;
    public static final int BUTTON_LAST = 3;
    public static final int BUTTON_SORT = 4;
    public static final int BUTTON_TOGGLE_PICKUP = 5;

    public static final Component TITLE = Component.translatable("container.infiniteinventory.title");

    private final Inventory playerInventory;
    private final boolean clientSide;
    @Nullable
    private final InfiniteInventoryData data;
    private final Container storage;

    /** 当前显示第几页（从 0 开始），与客户端通过 DataSlot 同步。 */
    public int page = 0;
    /** 当前视图的总页数（未筛选时等于已分配页数，筛选时等于结果页数），与客户端同步。 */
    public int pages = 1;
    /** 当前分类 id，与客户端同步。 */
    public int category = ItemCategory.ALL.id();
    /** 筛选状态下的匹配物品总数（未筛选时为 0），与客户端同步。 */
    public int resultCount = 0;
    /** 是否处于筛选/搜索状态：0 否，1 是，与客户端同步。 */
    public int filtered = 0;
    /** 掉落物拾取去向：1 = 直接进入无限背包，0 = 普通背包优先、满了再进无限背包（默认），与客户端同步。 */
    public int pickupToInfinite = 0;

    /** 当前搜索关键词（仅服务端使用，客户端搜索框自己保存文本）。 */
    private String query = "";
    private boolean viewDirty = true;
    private boolean viewFiltered = false;
    @Nullable
    private int[] viewIndex;

    public InfiniteInventoryMenu(int containerId, Inventory playerInventory) {
        super(ModMenus.INFINITE_INVENTORY.get(), containerId);
        this.playerInventory = playerInventory;
        this.clientSide = playerInventory.player.level().isClientSide;

        if (this.clientSide) {
            this.data = null;
            this.storage = new SimpleContainer(STORAGE_SLOTS);
        } else {
            this.data = playerInventory.player.getCapability(ModCapabilities.INFINITE_INVENTORY)
                    .resolve().orElse(null);
            this.pages = this.data != null ? this.data.getPages() : 1;
            this.pickupToInfinite = this.data != null && this.data.isPickupToInfinite() ? 1 : 0;
            this.storage = new CapabilityContainer();
        }

        // 无限背包 6 行 × 9 列
        for (int row = 0; row < ROWS; row++) {
            for (int col = 0; col < COLS; col++) {
                this.addSlot(new StorageSlot(this.storage, col + row * COLS,
                        STORAGE_X + col * 18, STORAGE_Y + row * 18));
            }
        }
        // 玩家主背包 3 行 × 9 列
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < COLS; col++) {
                this.addSlot(new Slot(playerInventory, col + row * 9 + 9,
                        INV_X + col * 18, INV_Y + row * 18));
            }
        }
        // 快捷栏 1 行 × 9 列
        for (int col = 0; col < COLS; col++) {
            this.addSlot(new Slot(playerInventory, col, INV_X + col * 18, HOTBAR_Y));
        }
        // 右侧垃圾桶槽位：放入即销毁，永不保存
        this.addSlot(new TrashSlot(new TrashContainer(), 0, TRASH_X, TRASH_Y));

        // 数据槽同步：页码 / 总页数 / 分类 / 匹配数量 / 是否筛选
        this.addDataSlot(new DataSlot() {
            @Override
            public int get() {
                return page;
            }

            @Override
            public void set(int value) {
                page = value;
            }
        });
        this.addDataSlot(new DataSlot() {
            @Override
            public int get() {
                return pages;
            }

            @Override
            public void set(int value) {
                pages = value;
            }
        });
        this.addDataSlot(new DataSlot() {
            @Override
            public int get() {
                return category;
            }

            @Override
            public void set(int value) {
                category = value;
            }
        });
        this.addDataSlot(new DataSlot() {
            @Override
            public int get() {
                return resultCount;
            }

            @Override
            public void set(int value) {
                resultCount = value;
            }
        });
        this.addDataSlot(new DataSlot() {
            @Override
            public int get() {
                return filtered;
            }

            @Override
            public void set(int value) {
                filtered = value;
            }
        });
        this.addDataSlot(new DataSlot() {
            @Override
            public int get() {
                return pickupToInfinite;
            }

            @Override
            public void set(int value) {
                pickupToInfinite = value;
            }
        });
    }

    private static final Comparator<ItemStack> SORT_COMPARATOR = (a, b) -> {
        int categoryA = sortCategory(a);
        int categoryB = sortCategory(b);
        if (categoryA != categoryB) {
            return Integer.compare(categoryA, categoryB);
        }
        ResourceLocation keyA = ForgeRegistries.ITEMS.getKey(a.getItem());
        ResourceLocation keyB = ForgeRegistries.ITEMS.getKey(b.getItem());
        int cmp = (keyA == null ? "" : keyA.toString()).compareTo(keyB == null ? "" : keyB.toString());
        if (cmp != 0) {
            return cmp;
        }
        cmp = a.getHoverName().getString().compareTo(b.getHoverName().getString());
        if (cmp != 0) {
            return cmp;
        }
        cmp = Integer.compare(a.getDamageValue(), b.getDamageValue());
        if (cmp != 0) {
            return cmp;
        }
        CompoundTag tagA = a.getTag();
        CompoundTag tagB = b.getTag();
        return (tagA == null ? "" : tagA.toString()).compareTo(tagB == null ? "" : tagB.toString());
    };

    private static int sortCategory(ItemStack stack) {
        for (int id = ItemCategory.BLOCKS.id(); id < ItemCategory.OTHER.id(); id++) {
            if (ItemCategory.matches(id, stack)) {
                return id;
            }
        }
        return ItemCategory.OTHER.id();
    }

    /** 一键整理全部页：合并相同物品、按分类/物品ID排序，并把所有物品压缩到最少的页数。 */
    public void sortAll() {
        if (this.clientSide || this.data == null) {
            return;
        }
        Map<StackKey, ItemStack> prototypes = new LinkedHashMap<>();
        Map<StackKey, Long> counts = new HashMap<>();
        int total = this.data.getSlotCount();
        for (int i = 0; i < total; i++) {
            ItemStack stack = this.data.getStack(i);
            if (stack.isEmpty()) {
                continue;
            }
            StackKey key = new StackKey(stack.getItem(), stack.getDamageValue(), stack.getTag());
            prototypes.putIfAbsent(key, stack.copy());
            counts.merge(key, (long) stack.getCount(), Long::sum);
        }

        ArrayList<ItemStack> items = new ArrayList<>();
        for (Map.Entry<StackKey, ItemStack> entry : prototypes.entrySet()) {
            ItemStack proto = entry.getValue();
            long remaining = counts.getOrDefault(entry.getKey(), 0L);
            int maxStack = InfiniteInventoryData.isUnlimitedStackable(proto)
                    ? InfiniteInventoryData.UNLIMITED_STACK
                    : Math.max(1, proto.getMaxStackSize());
            while (remaining > 0) {
                int take = (int) Math.min(remaining, maxStack);
                items.add(proto.copyWithCount(take));
                remaining -= take;
            }
        }
        items.sort(SORT_COMPARATOR);

        int newPages = Math.max(1, Math.min(InfiniteInventoryData.MAX_PAGES,
                (items.size() + STORAGE_SLOTS - 1) / STORAGE_SLOTS));
        this.data.setPages(newPages);
        int capacity = newPages * STORAGE_SLOTS;
        for (int i = 0; i < capacity; i++) {
            this.data.setStack(i, i < items.size() ? items.get(i) : ItemStack.EMPTY);
        }
        if (items.size() > capacity) {
            // 极端情况：物品多到超过页数上限时，剩下的继续尝试塞回存储（不静默丢弃）
            for (int i = capacity; i < items.size(); i++) {
                this.data.insertStack(items.get(i));
            }
        }

        this.page = 0;
        this.viewDirty = true;
        this.broadcastChanges();
    }

    private record StackKey(Item item, int damage, @Nullable CompoundTag tag) {
    }

    /** 快捷销毁：清空指定显示槽位里的整叠物品（服务端执行）。 */
    public void quickDestroy(int slotIndex) {
        if (this.clientSide || this.data == null) {
            return;
        }
        if (slotIndex < 0 || slotIndex >= this.slots.size() || slotIndex == TRASH_SLOT_INDEX) {
            return;
        }
        Slot slot = this.slots.get(slotIndex);
        if (!slot.hasItem()) {
            return;
        }
        if (slotIndex < STORAGE_SLOTS) {
            ensureView();
            int realIndex = resolveRealIndex(slotIndex);
            if (realIndex < 0) {
                return;
            }
            this.data.setStack(realIndex, ItemStack.EMPTY);
            this.viewDirty = true;
        } else if (slotIndex < PLAYER_INV_END) {
            slot.set(ItemStack.EMPTY);
            slot.setChanged();
        } else {
            return;
        }
        Player player = this.playerInventory.player;
        player.level().playSound(null, player.getX(), player.getY(), player.getZ(),
                SoundEvents.ITEM_BREAK, SoundSource.PLAYERS, 0.5F, 1.0F);
        this.broadcastChanges();
    }

    /** 在界面里切换本玩家的掉落物拾取去向（服务端执行）。 */
    public void togglePickupDestination() {
        if (this.clientSide || this.data == null) {
            return;
        }
        boolean nowInfinite = this.data.togglePickupToInfinite();
        this.pickupToInfinite = nowInfinite ? 1 : 0;
        ModEvents.notifyPickupDestination(this.playerInventory.player, nowInfinite);
        this.broadcastChanges();
    }

    /** 玩家数据里的拾取去向被其他途径（例如快捷键）改动后，刷新已打开的界面。 */
    public void syncPickupDestination() {
        if (this.clientSide || this.data == null) {
            return;
        }
        this.pickupToInfinite = this.data.isPickupToInfinite() ? 1 : 0;
        this.broadcastChanges();
    }

    /** 外部（自动拾取等）改动了无限背包数据后，刷新当前打开的界面。 */
    public static void notifyDataChanged(Player player) {
        if (player.containerMenu instanceof InfiniteInventoryMenu menu) {
            menu.markDirtyAndBroadcast();
        }
    }

    public void markDirtyAndBroadcast() {
        if (this.clientSide) {
            return;
        }
        this.viewDirty = true;
        this.broadcastChanges();
    }

    /** 客户端修改搜索词或分类时由网络包调用（服务端执行）。 */
    public void applyFilter(String newQuery, int newCategory) {
        if (this.clientSide || this.data == null) {
            return;
        }
        String q = newQuery == null ? "" : newQuery;
        if (q.length() > 50) {
            q = q.substring(0, 50);
        }
        int c = ItemCategory.clamp(newCategory);
        this.query = q;
        this.category = c;
        this.page = 0;
        this.viewDirty = true;
        this.broadcastChanges();
    }

    @Override
    public void broadcastChanges() {
        if (!this.clientSide) {
            ensureView();
        }
        super.broadcastChanges();
    }

    /** 在需要时重新计算筛选后的视图（匹配的真实槽位列表与总页数）。 */
    private void ensureView() {
        if (this.clientSide || this.data == null) {
            return;
        }
        boolean nowFiltered = this.category != ItemCategory.ALL.id() || !this.query.isBlank();
        if (!this.viewDirty && nowFiltered == this.viewFiltered) {
            return;
        }
        this.viewDirty = false;
        this.viewFiltered = nowFiltered;

        if (!nowFiltered) {
            this.viewIndex = null;
            this.filtered = 0;
            this.resultCount = 0;
            this.pages = this.data.getPages();
        } else {
            this.filtered = 1;
            String lowerQuery = this.query.toLowerCase(Locale.ROOT);
            ArrayList<Integer> matches = new ArrayList<>();
            int total = this.data.getSlotCount();
            for (int i = 0; i < total; i++) {
                ItemStack stack = this.data.getStack(i);
                if (!stack.isEmpty() && matches(stack, lowerQuery)) {
                    matches.add(i);
                }
            }
            this.resultCount = matches.size();
            this.viewIndex = new int[this.resultCount];
            for (int i = 0; i < this.resultCount; i++) {
                this.viewIndex[i] = matches.get(i);
            }
            this.pages = Math.max(1, (this.resultCount + STORAGE_SLOTS - 1) / STORAGE_SLOTS);
        }

        if (this.page < 0) {
            this.page = 0;
        }
        if (this.page >= this.pages) {
            this.page = this.pages - 1;
        }
    }

    private boolean matches(ItemStack stack, String lowerQuery) {
        if (!ItemCategory.matches(this.category, stack)) {
            return false;
        }
        if (lowerQuery.isEmpty()) {
            return true;
        }
        String name = stack.getHoverName().getString().toLowerCase(Locale.ROOT);
        if (name.contains(lowerQuery)) {
            return true;
        }
        String descriptionId = stack.getDescriptionId().toLowerCase(Locale.ROOT);
        if (descriptionId.contains(lowerQuery)) {
            return true;
        }
        ResourceLocation key = ForgeRegistries.ITEMS.getKey(stack.getItem());
        if (key != null) {
            if (key.toString().toLowerCase(Locale.ROOT).contains(lowerQuery)) {
                return true;
            }
            if (key.getPath().toLowerCase(Locale.ROOT).contains(lowerQuery)) {
                return true;
            }
        }
        return false;
    }

    /** 把界面上第 slot 个存储槽（0..53）换算成无限背包数据里的真实槽位；不存在映射时返回 -1。 */
    private int resolveRealIndex(int slot) {
        if (!this.viewFiltered) {
            return this.page * InfiniteInventoryData.SLOTS_PER_PAGE + slot;
        }
        if (this.viewIndex == null) {
            return -1;
        }
        int i = this.page * STORAGE_SLOTS + slot;
        return i >= 0 && i < this.viewIndex.length ? this.viewIndex[i] : -1;
    }

    /** 某个显示槽位当前是否可交互（筛选状态下未映射的空槽位走“直接存入”逻辑）。 */
    private boolean isSlotMapped(int slotIndex) {
        if (this.clientSide) {
            if (this.filtered == 0) {
                return true;
            }
            int mapped = Math.max(0, Math.min(STORAGE_SLOTS, this.resultCount - this.page * STORAGE_SLOTS));
            return slotIndex >= 0 && slotIndex < mapped;
        }
        ensureView();
        return resolveRealIndex(slotIndex) >= 0;
    }

    /** 把光标上的物品（single=true 时只放 1 个）直接存入无限背包（筛选界面点空槽位时使用）。 */
    public void insertCarriedIntoStorage(boolean single) {
        if (this.clientSide || this.data == null) {
            return;
        }
        ItemStack carried = this.getCarried();
        if (carried.isEmpty()) {
            return;
        }
        ItemStack toInsert = single ? carried.copyWithCount(1) : carried.copy();
        ItemStack leftover = this.data.insertStack(toInsert);
        int moved = toInsert.getCount() - leftover.getCount();
        if (moved <= 0) {
            return;
        }
        carried.shrink(moved);
        if (carried.isEmpty()) {
            this.setCarried(ItemStack.EMPTY);
        }
        this.viewDirty = true;
        this.broadcastChanges();
    }

    @Override
    public boolean clickMenuButton(Player player, int buttonId) {
        if (this.clientSide || this.data == null) {
            return false;
        }
        if (buttonId == BUTTON_SORT) {
            sortAll();
            return true;
        }
        if (buttonId == BUTTON_TOGGLE_PICKUP) {
            togglePickupDestination();
            return true;
        }
        ensureView();
        int target;
        switch (buttonId) {
            case BUTTON_FIRST -> target = 0;
            case BUTTON_PREV -> target = Math.max(0, this.page - 1);
            case BUTTON_NEXT -> target = this.page + 1;
            case BUTTON_LAST -> target = this.pages - 1;
            default -> {
                return false;
            }
        }
        // 未筛选时在最后一页继续点“下一页”：自动分配一页新的空白页，实现无限容量
        if (!this.viewFiltered && target >= this.pages) {
            if (this.data.getPages() >= InfiniteInventoryData.MAX_PAGES) {
                return false;
            }
            this.data.addPage();
            this.pages = this.data.getPages();
        }
        this.page = Math.max(0, Math.min(target, this.pages - 1));
        this.broadcastChanges();
        return true;
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        if (index < 0 || index >= this.slots.size()) {
            return ItemStack.EMPTY;
        }
        Slot slot = this.slots.get(index);
        if (!slot.hasItem()) {
            return ItemStack.EMPTY;
        }
        ItemStack stack = slot.getItem();
        ItemStack original = stack.copy();

        if (index < STORAGE_SLOTS) {
            // 无限背包 -> 玩家背包
            if (!this.moveItemStackTo(stack, PLAYER_INV_START, PLAYER_INV_END, true)) {
                return ItemStack.EMPTY;
            }
        } else if (index < PLAYER_INV_END) {
            // 玩家背包 -> 无限背包（跨所有页合并 / 找空格 / 自动开新页）
            if (this.clientSide || this.data == null) {
                return ItemStack.EMPTY;
            }
            ItemStack leftover = this.data.insertStack(stack);
            if (leftover.getCount() == original.getCount()) {
                return ItemStack.EMPTY;
            }
            this.viewDirty = true;
            ensureView();
            slot.set(leftover);
            slot.setChanged();
            this.broadcastChanges();
            return original;
        } else {
            // 垃圾桶槽位不参与 Shift 快速移动
            return ItemStack.EMPTY;
        }

        if (stack.isEmpty()) {
            slot.set(ItemStack.EMPTY);
        } else {
            slot.setChanged();
        }
        return original;
    }

    @Override
    public void removed(Player player) {
        // 关界面时如果光标上还拿着物品，直接收回无限背包（避免堆叠数量很大时掉到地上/丢失）
        if (!this.getCarried().isEmpty()) {
            if (!this.clientSide && this.data != null) {
                ItemStack carried = this.getCarried();
                ItemStack leftover = this.data.insertStack(carried);
                if (!leftover.isEmpty()) {
                    player.drop(leftover, false);
                }
            }
            this.setCarried(ItemStack.EMPTY);
        }
        super.removed(player);
    }

    @Override
    public boolean stillValid(Player player) {
        return player == this.playerInventory.player && !player.isRemoved();
    }

    /** 无限背包的存储槽位：筛选状态下只允许操作有真实映射的槽位；可堆叠物品不受堆叠上限限制。 */
    private class StorageSlot extends Slot {
        StorageSlot(Container container, int index, int x, int y) {
            super(container, index, x, y);
        }

        @Override
        public boolean mayPlace(ItemStack stack) {
            return isSlotMapped(this.getSlotIndex());
        }

        @Override
        public boolean mayPickup(Player player) {
            return isSlotMapped(this.getSlotIndex());
        }

        @Override
        public int getMaxStackSize() {
            return InfiniteInventoryData.UNLIMITED_STACK;
        }

        @Override
        public int getMaxStackSize(ItemStack stack) {
            return InfiniteInventoryData.isUnlimitedStackable(stack)
                    ? InfiniteInventoryData.UNLIMITED_STACK
                    : super.getMaxStackSize(stack);
        }
    }

    /** 垃圾桶容器：不保存任何物品，setItem 直接丢弃。 */
    private static class TrashContainer implements Container {
        @Override
        public int getContainerSize() {
            return 1;
        }

        @Override
        public boolean isEmpty() {
            return true;
        }

        @Override
        public ItemStack getItem(int slot) {
            return ItemStack.EMPTY;
        }

        @Override
        public ItemStack removeItem(int slot, int amount) {
            return ItemStack.EMPTY;
        }

        @Override
        public ItemStack removeItemNoUpdate(int slot) {
            return ItemStack.EMPTY;
        }

        @Override
        public void setItem(int slot, ItemStack stack) {
            // 放入的物品直接销毁
        }

        @Override
        public void setChanged() {
        }

        @Override
        public boolean stillValid(Player player) {
            return true;
        }

        @Override
        public void clearContent() {
        }
    }

    /** 垃圾桶槽位：可以放入（放入即被丢弃），但不能取出。 */
    private static class TrashSlot extends Slot {
        TrashSlot(Container container, int index, int x, int y) {
            super(container, index, x, y);
        }

        @Override
        public boolean mayPlace(ItemStack stack) {
            return !stack.isEmpty();
        }

        @Override
        public boolean mayPickup(Player player) {
            return false;
        }
    }

    /** 服务端侧容器：把 0..53 的槽位映射到无限背包数据里的真实槽位（按当前页或当前筛选结果）。 */
    private class CapabilityContainer implements Container {
        @Override
        public int getContainerSize() {
            return STORAGE_SLOTS;
        }

        @Override
        public boolean isEmpty() {
            for (int i = 0; i < STORAGE_SLOTS; i++) {
                if (!getItem(i).isEmpty()) {
                    return false;
                }
            }
            return true;
        }

        @Override
        public ItemStack getItem(int slot) {
            if (data == null) {
                return ItemStack.EMPTY;
            }
            ensureView();
            int index = resolveRealIndex(slot);
            if (index < 0) {
                return ItemStack.EMPTY;
            }
            return data.getStack(index);
        }

        @Override
        public ItemStack removeItem(int slot, int amount) {
            if (data == null || amount <= 0) {
                return ItemStack.EMPTY;
            }
            ensureView();
            int index = resolveRealIndex(slot);
            if (index < 0) {
                return ItemStack.EMPTY;
            }
            ItemStack result = data.removeStack(index, amount);
            if (!result.isEmpty()) {
                // 筛选视图保持稳定快照，取出后原槽位仍然可放回，不立即重排
                setChanged();
            }
            return result;
        }

        @Override
        public ItemStack removeItemNoUpdate(int slot) {
            if (data == null) {
                return ItemStack.EMPTY;
            }
            ensureView();
            int index = resolveRealIndex(slot);
            if (index < 0) {
                return ItemStack.EMPTY;
            }
            ItemStack existing = data.getStack(index);
            if (existing.isEmpty()) {
                return ItemStack.EMPTY;
            }
            ItemStack copy = existing.copy();
            data.setStack(index, ItemStack.EMPTY);
            return copy;
        }

        @Override
        public void setItem(int slot, ItemStack stack) {
            if (data == null) {
                return;
            }
            ensureView();
            int index = resolveRealIndex(slot);
            if (index < 0) {
                // 筛选视图里未映射的空位：直接存进无限背包，避免物品丢失
                if (!stack.isEmpty()) {
                    data.insertStack(stack);
                }
                setChanged();
                return;
            }
            data.setStack(index, stack);
            setChanged();
        }

        @Override
        public void setChanged() {
            // 数据直接挂在玩家 Capability 上，随玩家存档一起保存，这里不需要额外标记
        }

        @Override
        public boolean stillValid(Player player) {
            return player == playerInventory.player && !player.isRemoved();
        }

        @Override
        public void clearContent() {
            if (data == null) {
                return;
            }
            ensureView();
            for (int i = 0; i < STORAGE_SLOTS; i++) {
                int index = resolveRealIndex(i);
                if (index >= 0) {
                    data.setStack(index, ItemStack.EMPTY);
                }
            }
            viewDirty = true;
        }
    }
}