package com.yinian.infiniteinventory.menu;

import com.mojang.logging.LogUtils;
import com.yinian.infiniteinventory.InfiniteInventoryData;
import com.yinian.infiniteinventory.ItemCategory;
import com.yinian.infiniteinventory.global.GlobalStackRules;
import com.yinian.infiniteinventory.ModCapabilities;
import com.yinian.infiniteinventory.ModEvents;
import com.yinian.infiniteinventory.network.ModNetwork;
import com.yinian.infiniteinventory.network.SyncJeiRecipesPacket;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import javax.annotation.Nullable;
import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundContainerSetSlotPacket;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.player.StackedContents;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.CraftingContainer;
import net.minecraft.world.inventory.DataSlot;
import net.minecraft.world.inventory.ResultContainer;
import net.minecraft.world.inventory.ResultSlot;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.inventory.TransientCraftingContainer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.Level;
import org.slf4j.Logger;
import net.minecraftforge.common.crafting.IShapedRecipe;
import net.minecraftforge.event.ForgeEventFactory;
import net.minecraftforge.network.PacketDistributor;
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
    private static final Logger LOGGER = LogUtils.getLogger();
    private static volatile boolean stackLimitLogged = false;
    public static final int ROWS = 6;
    public static final int COLS = 9;
    public static final int STORAGE_SLOTS = ROWS * COLS; // 54
    public static final int PLAYER_INV_START = STORAGE_SLOTS; // 54
    public static final int PLAYER_INV_END = PLAYER_INV_START + 36; // 90
    public static final int TRASH_SLOT_INDEX = PLAYER_INV_END; // 90
    public static final int CRAFT_GRID_START = TRASH_SLOT_INDEX + 1; // 91
    public static final int CRAFT_GRID_END = CRAFT_GRID_START + 9; // 100
    public static final int CRAFT_RESULT_INDEX = CRAFT_GRID_END; // 100
    /** 左下角「可合成」配方列表的幽灵槽位范围（只显示/点击，不能放入或取出）。 */
    public static final int RECIPE_SLOT_START = CRAFT_RESULT_INDEX + 1; // 101
    public static final int RECIPE_COLS = 5;
    public static final int RECIPE_ROWS = 7;
    public static final int RECIPE_SLOTS_PER_PAGE = RECIPE_COLS * RECIPE_ROWS; // 35
    public static final int RECIPE_SLOT_END = RECIPE_SLOT_START + RECIPE_SLOTS_PER_PAGE; // 136
    public static final int RECIPE_X = 6;
    public static final int RECIPE_Y = 114;
    public static final int RECIPE_BUTTON_Y = RECIPE_Y + RECIPE_ROWS * 18 + 4;

    /** 左侧工作台面板宽度：原有界面所有 X 坐标整体右移这么多。 */
    public static final int SHIFT_X = 100;
    public static final int IMAGE_WIDTH = 222 + SHIFT_X;
    public static final int IMAGE_HEIGHT = 284;
    /** 左侧工作台 3×3 合成格的左上角（菜单坐标）。 */
    public static final int CRAFT_X = 6;
    public static final int CRAFT_Y = 40;
    /** 合成结果槽的位置（与 3×3 合成格垂直居中）。 */
    public static final int CRAFT_RESULT_X = 78;
    public static final int CRAFT_RESULT_Y = 58;
    public static final int SEARCH_X = 16 + SHIFT_X;
    public static final int SEARCH_Y = 20;
    public static final int SEARCH_W = 88;
    public static final int SEARCH_H = 14;
    public static final int CATEGORY_X = 106 + SHIFT_X;
    public static final int CATEGORY_Y = 20;
    public static final int CATEGORY_W = 100;
    public static final int CATEGORY_H = 14;
    public static final int STORAGE_X = 16 + SHIFT_X;
    public static final int STORAGE_Y = 40;
    public static final int NAV_Y = 150;
    public static final int PICKUP_X = 16 + SHIFT_X;
    public static final int PICKUP_Y = 170;
    public static final int PICKUP_W = 132;
    public static final int PICKUP_H = 16;
    public static final int TRASH_X = 190 + SHIFT_X;
    public static final int TRASH_Y = 92;
    public static final int INV_X = 16 + SHIFT_X;
    public static final int INV_Y = 204;
    public static final int HOTBAR_Y = 260;

    public static final int BUTTON_FIRST = 0;
    public static final int BUTTON_PREV = 1;
    public static final int BUTTON_NEXT = 2;
    public static final int BUTTON_LAST = 3;
    public static final int BUTTON_SORT = 4;
    public static final int BUTTON_TOGGLE_PICKUP = 5;
    public static final int BUTTON_RECIPE_PREV = 6;
    public static final int BUTTON_RECIPE_NEXT = 7;

    public static final Component TITLE = Component.translatable("container.infiniteinventory.title");

    private final Inventory playerInventory;
    private final boolean clientSide;
    @Nullable
    private final InfiniteInventoryData data;
    private final Container storage;
    /** 界面左侧的工作台 3×3 合成格与结果槽（关界面时物品会退回无限背包，不会丢失）。 */
    private final CraftingContainer craftSlots;
    private final ResultContainer resultSlots;
    /** 「可合成」配方列表的显示容器，内容由服务端按页填充并同步给客户端。 */
    private final SimpleContainer recipeDisplay;
    /** 配方列表当前页与总页数，与客户端通过 DataSlot 同步。 */
    public int recipePage = 0;
    public int recipePages = 1;
    /** 服务端缓存的全部候选配方（所有第三方/模组/脚本配方都从全局配方管理器读取）。 */
    @Nullable
    private List<RecipeCandidate> recipeCandidates;
    private List<RecipeEntry> craftableRecipes = new ArrayList<>();
    private int lastRecipeModCount = -1;
    /** 玩家普通背包（含快捷栏）的库存签名，变化时也刷新「可合成」列表。 */
    private long lastRecipePlayerSig = Long.MIN_VALUE;
    /** 每个菜单实例只在第一次刷新时输出一份配方列表诊断日志，方便排查漏配方。 */
    private boolean recipeListLogged = false;
    private final IdentityHashMap<Recipe<?>, List<Ingredient>> recipeIngredientsCache = new IdentityHashMap<>();
    /** 点击「可合成」列表后记住选中的具体配方，避免多配方冲突时结果槽换成别的配方。 */
    @Nullable
    private CraftingRecipe forcedRecipe;
    /** 程序化往工作台摆材料时置 true，避免中间状态触发重算把 forcedRecipe 清掉。 */
    private boolean fillingGrid;
    /** 客户端：服务端同步的可转移 JEI 配方 ID 集合（无限背包 + 玩家背包 + 工作台里能凑齐材料）。 */
    private Set<ResourceLocation> jeiAvailableRecipes = Collections.emptySet();
    /** 服务端：上一次发送给客户端的可转移配方集合，以及对应的库存签名。 */
    @Nullable
    private Set<ResourceLocation> lastSentJeiRecipes;
    private long lastJeiEnvSignature = Long.MIN_VALUE;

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

        this.craftSlots = new TransientCraftingContainer(this, 3, 3);
        this.resultSlots = new ResultContainer();
        this.recipeDisplay = new SimpleContainer(RECIPE_SLOTS_PER_PAGE);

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
        // 左侧工作台 3×3 合成格（槽位索引 91..99）
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 3; col++) {
                this.addSlot(new Slot(this.craftSlots, col + row * 3,
                        CRAFT_X + col * 18, CRAFT_Y + row * 18));
            }
        }
        // 合成结果槽（槽位索引 100）
        this.addSlot(new ResultSlot(playerInventory.player, this.craftSlots, this.resultSlots, 0,
                CRAFT_RESULT_X, CRAFT_RESULT_Y));
        // 左下角「可合成」列表：只用于显示与点击，不能放入/取出（槽位索引 101..135）
        for (int row = 0; row < RECIPE_ROWS; row++) {
            for (int col = 0; col < RECIPE_COLS; col++) {
                this.addSlot(new RecipeDisplaySlot(this.recipeDisplay, col + row * RECIPE_COLS,
                        RECIPE_X + col * 18, RECIPE_Y + row * 18));
            }
        }

        if (!this.clientSide && !stackLimitLogged) {
            stackLimitLogged = true;
            Slot probeSlot = this.slots.get(PLAYER_INV_START);
            ItemStack probeItem = new ItemStack(Items.STONE);
            LOGGER.info("[InfiniteInventory] 堆叠上限自检: slotMax={}, itemMax={}, slotItemMax={}, invMax={}, globalMax={}, pickupToInfinite={}",
                    probeSlot.getMaxStackSize(),
                    probeItem.getMaxStackSize(),
                    probeSlot.getMaxStackSize(probeItem),
                    playerInventory.getMaxStackSize(),
                    GlobalStackRules.maxStackSize(),
                    InfiniteInventoryData.isPickupToInfinite(playerInventory.player));
        }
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
        this.addDataSlot(new DataSlot() {
            @Override
            public int get() {
                return recipePage;
            }

            @Override
            public void set(int value) {
                recipePage = value;
            }
        });
        this.addDataSlot(new DataSlot() {
            @Override
            public int get() {
                return recipePages;
            }

            @Override
            public void set(int value) {
                recipePages = value;
            }
        });

        // 打开界面时先构建一次「可合成」列表（服务端）
        if (!this.clientSide) {
            this.rebuildCraftableRecipes();
            this.lastRecipeModCount = this.data != null ? this.data.getModCount() : -1;
            this.lastRecipePlayerSig = this.computePlayerInvSignature();
        }
    }

    @Override
    public void slotsChanged(Container container) {
        super.slotsChanged(container);
        if (container == this.craftSlots) {
            if (this.fillingGrid) {
                return;
            }
            // 玩家手动改动工作台后不再强制使用之前点击的配方
            this.forcedRecipe = null;
            this.updateCraftingResult();
        }
    }

    /** 服务端重新计算左侧 3×3 工作台的合成结果，并立即同步结果槽到客户端。 */
    private void updateCraftingResult() {
        if (this.clientSide) {
            return;
        }
        Player player = this.playerInventory.player;
        if (!(player instanceof ServerPlayer serverPlayer)) {
            return;
        }
        Level level = player.level();
        ItemStack output = ItemStack.EMPTY;
        CraftingRecipe recipe = null;
        if (this.forcedRecipe != null
                && this.forcedRecipe.canCraftInDimensions(3, 3)
                && this.forcedRecipe.matches(this.craftSlots, level)) {
            recipe = this.forcedRecipe;
        } else {
            this.forcedRecipe = null;
            Optional<CraftingRecipe> optional = level.getServer().getRecipeManager()
                    .getRecipeFor(RecipeType.CRAFTING, this.craftSlots, level);
            if (optional.isPresent()) {
                recipe = optional.get();
            }
        }
        if (recipe != null) {
            if (this.resultSlots.setRecipeUsed(level, serverPlayer, recipe)) {
                ItemStack assembled = recipe.assemble(this.craftSlots, level.registryAccess());
                if (assembled.isItemEnabled(level.enabledFeatures())) {
                    output = assembled;
                }
            }
        }
        this.resultSlots.setItem(0, output);
        this.setRemoteSlot(CRAFT_RESULT_INDEX, output);
        serverPlayer.connection.send(new ClientboundContainerSetSlotPacket(
                this.containerId, this.incrementStateId(), CRAFT_RESULT_INDEX, output));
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
        static StackKey of(ItemStack stack) {
            CompoundTag tag = stack.getTag();
            return new StackKey(stack.getItem(), stack.getDamageValue(),
                    tag == null ? null : tag.copy());
        }
    }

    private record RecipeCandidate(CraftingRecipe recipe, ItemStack result, String sortKey) {
    }

    private record RecipeEntry(CraftingRecipe recipe, ItemStack result) {
    }

    private static final class PoolItem {
        final ItemStack prototype;
        final List<Integer> slotIndices = new ArrayList<>();
        final List<Integer> playerSlotIndices = new ArrayList<>();
        long count;
        int nextSlotIndex;
        int nextPlayerSlotIndex;

        PoolItem(ItemStack prototype) {
            this.prototype = prototype;
            this.count = 0;
        }
    }

    private static final class ItemPool {
        final List<PoolItem> items = new ArrayList<>();
        final Map<StackKey, PoolItem> byKey = new LinkedHashMap<>();
        final Map<Item, List<PoolItem>> byItem = new HashMap<>();
        final IdentityHashMap<Ingredient, List<PoolItem>> matchCache = new IdentityHashMap<>();
    }

    /** 「可合成」列表里的幽灵槽位：只显示和响应点击，不能放入或取出物品。 */
    private static class RecipeDisplaySlot extends Slot {
        RecipeDisplaySlot(Container container, int index, int x, int y) {
            super(container, index, x, y);
        }

        @Override
        public boolean mayPlace(ItemStack stack) {
            return false;
        }

        @Override
        public boolean mayPickup(Player player) {
            return false;
        }
    }

    /** 校验配方布局/匹配时使用的临时 3×3 合成格，不参与界面同步。 */
    private static class TempCraftingContainer implements CraftingContainer {
        private final ItemStack[] items = new ItemStack[9];

        TempCraftingContainer() {
            Arrays.fill(this.items, ItemStack.EMPTY);
        }

        @Override
        public int getWidth() {
            return 3;
        }

        @Override
        public int getHeight() {
            return 3;
        }

        @Override
        public List<ItemStack> getItems() {
            return Arrays.asList(this.items);
        }

        @Override
        public int getContainerSize() {
            return 9;
        }

        @Override
        public boolean isEmpty() {
            for (ItemStack stack : this.items) {
                if (!stack.isEmpty()) {
                    return false;
                }
            }
            return true;
        }

        @Override
        public ItemStack getItem(int slot) {
            return slot >= 0 && slot < 9 ? this.items[slot] : ItemStack.EMPTY;
        }

        @Override
        public ItemStack removeItem(int slot, int amount) {
            if (slot < 0 || slot >= 9 || amount <= 0) {
                return ItemStack.EMPTY;
            }
            ItemStack stack = this.items[slot];
            if (stack.isEmpty()) {
                return ItemStack.EMPTY;
            }
            ItemStack taken = stack.split(Math.min(amount, stack.getCount()));
            if (stack.isEmpty()) {
                this.items[slot] = ItemStack.EMPTY;
            }
            return taken;
        }

        @Override
        public ItemStack removeItemNoUpdate(int slot) {
            if (slot < 0 || slot >= 9) {
                return ItemStack.EMPTY;
            }
            ItemStack stack = this.items[slot];
            this.items[slot] = ItemStack.EMPTY;
            return stack;
        }

        @Override
        public void setItem(int slot, ItemStack stack) {
            if (slot >= 0 && slot < 9) {
                this.items[slot] = stack == null ? ItemStack.EMPTY : stack;
            }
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
            Arrays.fill(this.items, ItemStack.EMPTY);
        }

        @Override
        public void fillStackedContents(StackedContents contents) {
        }
    }

    /** 快捷销毁：清空指定显示槽位里的整叠物品（服务端执行）。 */
    public void quickDestroy(int slotIndex) {
        if (this.clientSide || this.data == null) {
            return;
        }
        if (slotIndex < 0 || slotIndex >= PLAYER_INV_END) {
            // 垃圾桶、左侧合成格和合成结果槽都不参与快捷销毁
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
            this.syncCraftableRecipesIfNeeded();
            ensureView();
            this.syncJeiAvailableRecipesIfNeeded();
        }
        super.broadcastChanges();
    }

    /** 客户端收到服务端同步后更新，JEI 用来判断“+”按钮是否可用。 */
    public void setClientJeiAvailableRecipes(@Nullable List<ResourceLocation> recipeIds) {
        this.jeiAvailableRecipes = recipeIds == null || recipeIds.isEmpty()
                ? Collections.emptySet()
                : new HashSet<>(recipeIds);
    }

    /** JEI 客户端校验：该配方是否能用当前无限背包 + 玩家背包 + 工作台里的材料凑齐。 */
    public boolean isJeiRecipeAvailable(@Nullable ResourceLocation recipeId) {
        return recipeId != null && this.jeiAvailableRecipes.contains(recipeId);
    }

    /**
     * 服务端在库存变化时重新计算可转移配方 ID 集合并同步给客户端，
     * 避免客户端因为只同步了当前页 54 格而误判其它页里的材料。
     */
    private void syncJeiAvailableRecipesIfNeeded() {
        if (this.clientSide || this.data == null) {
            return;
        }
        long signature = this.computeJeiEnvSignature();
        if (signature == this.lastJeiEnvSignature && this.lastSentJeiRecipes != null) {
            return;
        }
        this.lastJeiEnvSignature = signature;
        if (this.recipeCandidates == null) {
            this.recipeCandidates = this.buildRecipeCandidates();
        }
        ItemPool pool = this.buildItemPool(true, true);
        Level level = this.playerInventory.player.level();
        HashSet<ResourceLocation> ids = new HashSet<>();
        for (RecipeCandidate candidate : this.recipeCandidates) {
            ResourceLocation id = candidate.recipe.getId();
            if (id == null) {
                continue;
            }
            List<Ingredient> ingredients = this.nonEmptyIngredients(candidate.recipe);
            if (ingredients.isEmpty() || ingredients.size() > 9) {
                continue;
            }
            List<PoolItem> chosen = this.selectIngredients(ingredients, pool);
            if (chosen == null) {
                continue;
            }
            ItemStack[] grid = new ItemStack[9];
            Arrays.fill(grid, ItemStack.EMPTY);
            if (layoutIngredients(candidate.recipe, chosen, grid)
                    && matchesRecipeGrid(candidate.recipe, grid, level)) {
                ids.add(id);
            }
        }
        if (this.lastSentJeiRecipes == null || !this.lastSentJeiRecipes.equals(ids)) {
            this.lastSentJeiRecipes = ids;
            if (this.playerInventory.player instanceof ServerPlayer serverPlayer) {
                ModNetwork.CHANNEL.send(PacketDistributor.PLAYER.with(() -> serverPlayer),
                        new SyncJeiRecipesPacket(new ArrayList<>(ids)));
            }
        }
    }

    /** 库存签名：无限背包修改计数 + 玩家背包/快捷栏 + 左侧工作台里每个物品堆的摘要。 */
    private long computeJeiEnvSignature() {
        long h = 1125899906842597L;
        if (this.data != null) {
            h = 31L * h + this.data.getModCount();
        }
        for (int i = PLAYER_INV_START; i < PLAYER_INV_END; i++) {
            h = 31L * h + stackSignature(this.slots.get(i).getItem());
        }
        for (int i = 0; i < this.craftSlots.getContainerSize(); i++) {
            h = 31L * h + stackSignature(this.craftSlots.getItem(i));
        }
        return h;
    }

    private static long stackSignature(ItemStack stack) {
        if (stack == null || stack.isEmpty()) {
            return 0L;
        }
        return 31L * (31L * stack.hashCode() + stack.getCount()) + stack.getDamageValue();
    }

    /** 无限背包内容或玩家普通背包变化时，重新计算「可合成」配方列表。 */
    private void syncCraftableRecipesIfNeeded() {
        if (this.clientSide || this.data == null) {
            return;
        }
        int mod = this.data.getModCount();
        long playerSig = this.computePlayerInvSignature();
        if (mod != this.lastRecipeModCount || playerSig != this.lastRecipePlayerSig) {
            this.lastRecipeModCount = mod;
            this.lastRecipePlayerSig = playerSig;
            this.rebuildCraftableRecipes();
        }
    }

    private long computePlayerInvSignature() {
        long h = 1469598103934665603L;
        for (int i = PLAYER_INV_START; i < PLAYER_INV_END; i++) {
            h = 31L * h + stackSignature(this.slots.get(i).getItem());
        }
        return h;
    }

    private void rebuildCraftableRecipes() {
        if (this.clientSide || this.data == null) {
            return;
        }
        if (this.recipeCandidates == null) {
            this.recipeCandidates = this.buildRecipeCandidates();
        }
        // 「可合成」列表同时统计无限背包、玩家普通背包（含快捷栏）以及当前摆在 3×3 工作台里的材料
        ItemPool pool = this.buildItemPool(true, true);
        ArrayList<RecipeEntry> list = new ArrayList<>();
        for (RecipeCandidate candidate : this.recipeCandidates) {
            List<Ingredient> ingredients = this.nonEmptyIngredients(candidate.recipe);
            if (ingredients.size() > 9) {
                continue;
            }
            if (this.selectIngredients(ingredients, pool) != null) {
                list.add(new RecipeEntry(candidate.recipe, candidate.result.copy()));
            }
        }
        this.craftableRecipes = list;
        if (!this.recipeListLogged) {
            this.recipeListLogged = true;
            StringBuilder ids = new StringBuilder();
            for (RecipeEntry entry : list) {
                ResourceLocation rid = entry.recipe.getId();
                if (ids.length() > 0) {
                    ids.append(", ");
                }
                ids.append(rid == null ? "?" : rid);
            }
            LOGGER.info("[InfiniteInventory] 可合成列表: 候选={}, 可合成={}, 配方=[{}]",
                    this.recipeCandidates.size(), list.size(), ids);
            ArrayList<String> allTypesButNotEnough = new ArrayList<>();
            for (RecipeCandidate candidate : this.recipeCandidates) {
                List<Ingredient> ingredients = this.nonEmptyIngredients(candidate.recipe);
                if (ingredients.isEmpty() || ingredients.size() > 9
                        || this.selectIngredients(ingredients, pool) != null) {
                    continue;
                }
                boolean everyIngredientHasMatch = true;
                for (Ingredient ingredient : ingredients) {
                    if (this.matchIngredient(ingredient, pool).isEmpty()) {
                        everyIngredientHasMatch = false;
                        break;
                    }
                }
                if (everyIngredientHasMatch) {
                    allTypesButNotEnough.add(String.valueOf(candidate.recipe.getId()));
                }
            }
            if (!allTypesButNotEnough.isEmpty()) {
                LOGGER.info("[InfiniteInventory] 材料种类齐全但数量不足/未分配的配方: {}",
                        allTypesButNotEnough);
            }
        }
        this.recipePages = Math.max(1, (list.size() + RECIPE_SLOTS_PER_PAGE - 1) / RECIPE_SLOTS_PER_PAGE);
        if (this.recipePage >= this.recipePages) {
            this.recipePage = this.recipePages - 1;
        }
        if (this.recipePage < 0) {
            this.recipePage = 0;
        }
        this.fillRecipeDisplay();
    }

    /** 读取全局配方管理器里的全部 3×3 合成配方（含模组/CraftTweaker/KubeJS 等第三方配方）。 */
    private List<RecipeCandidate> buildRecipeCandidates() {
        ArrayList<RecipeCandidate> list = new ArrayList<>();
        Level level = this.playerInventory.player.level();
        if (level.getServer() == null) {
            return list;
        }
        for (CraftingRecipe recipe : level.getServer().getRecipeManager()
                .getAllRecipesFor(RecipeType.CRAFTING)) {
            if (recipe == null || recipe.isSpecial() || !recipe.canCraftInDimensions(3, 3)) {
                continue;
            }
            List<Ingredient> ingredients = this.nonEmptyIngredients(recipe);
            if (ingredients.isEmpty() || ingredients.size() > 9) {
                continue;
            }
            ItemStack output = recipe.getResultItem(level.registryAccess());
            if (output.isEmpty()) {
                continue;
            }
            ResourceLocation id = recipe.getId();
            ResourceLocation itemKey = ForgeRegistries.ITEMS.getKey(output.getItem());
            String sortKey = (itemKey == null ? "" : itemKey.toString())
                    + "|" + output.getDamageValue()
                    + "|" + (id == null ? "" : id.toString());
            list.add(new RecipeCandidate(recipe, output.copy(), sortKey));
        }
        list.sort(Comparator.comparing(c -> c.sortKey));
        return list;
    }

    private void fillRecipeDisplay() {
        int start = this.recipePage * RECIPE_SLOTS_PER_PAGE;
        for (int i = 0; i < RECIPE_SLOTS_PER_PAGE; i++) {
            int index = start + i;
            ItemStack stack = index >= 0 && index < this.craftableRecipes.size()
                    ? this.craftableRecipes.get(index).result.copy()
                    : ItemStack.EMPTY;
            this.recipeDisplay.setItem(i, stack);
        }
    }

    /**
     * 客户端点击「可合成」列表里的配方时：先把工作台里原有的材料退回无限背包，
     * 再从无限背包（不够时从玩家普通背包）扣 1 份材料摆进 3×3 工作台，由玩家手动从结果槽取出成品。
     */
    public void putRecipeIntoWorkbench(int expectedPage, int recipeSlot, ItemStack expectedResult, boolean maxTransfer) {
        if (this.clientSide || this.data == null) {
            return;
        }
        if (expectedResult == null || expectedResult.isEmpty()) {
            this.broadcastChanges();
            return;
        }
        // 1. 工作台原有物品先退回无限背包（不丢失、不吞物品）
        this.fillingGrid = true;
        try {
            for (int i = 0; i < this.craftSlots.getContainerSize(); i++) {
                ItemStack stack = this.craftSlots.getItem(i);
                if (!stack.isEmpty()) {
                    this.craftSlots.setItem(i, ItemStack.EMPTY);
                    ItemStack remainder = this.data.insertStack(stack.copy());
                    if (!remainder.isEmpty()) {
                        this.playerInventory.player.drop(remainder, false);
                    }
                }
            }
        } finally {
            this.fillingGrid = false;
        }
        this.forcedRecipe = null;
        this.viewDirty = true;
        // 工作台物品退回后无限背包内容变了，刷新「可合成」列表
        this.lastRecipeModCount = -1;
        this.syncCraftableRecipesIfNeeded();

        // 优先用点击时所在的槽位；如果退回物品导致列表顺序变化，则按产物重新找到该配方
        RecipeEntry entry = null;
        int index = expectedPage * RECIPE_SLOTS_PER_PAGE + recipeSlot;
        if (expectedPage >= 0 && recipeSlot >= 0 && recipeSlot < RECIPE_SLOTS_PER_PAGE
                && index >= 0 && index < this.craftableRecipes.size()
                && sameRecipeResult(this.craftableRecipes.get(index).result, expectedResult)) {
            entry = this.craftableRecipes.get(index);
        } else {
            for (RecipeEntry candidate : this.craftableRecipes) {
                if (sameRecipeResult(candidate.result, expectedResult)) {
                    entry = candidate;
                    break;
                }
            }
        }
        if (entry == null) {
            this.updateCraftingResult();
            this.broadcastChanges();
            return;
        }

        // 2. 从无限背包和玩家普通背包里选好 1 份材料，并排成 3×3 工作台布局
        CraftingRecipe recipe = entry.recipe;
        List<Ingredient> ingredients = this.nonEmptyIngredients(recipe);
        ItemPool pool = this.buildItemPool(true, false);
        List<PoolItem> chosen = ingredients.isEmpty() || ingredients.size() > 9
                ? null : this.selectIngredients(ingredients, pool);
        ItemStack[] grid = new ItemStack[9];
        Arrays.fill(grid, ItemStack.EMPTY);
        TempCraftingContainer checkContainer = new TempCraftingContainer();
        boolean valid = chosen != null && layoutIngredients(recipe, chosen, grid);
        if (valid) {
            for (int i = 0; i < 9; i++) {
                if (!grid[i].isEmpty()) {
                    checkContainer.setItem(i, grid[i].copy());
                }
            }
            valid = recipe.matches(checkContainer, this.playerInventory.player.level());
        }
        if (!valid) {
            this.updateCraftingResult();
            this.broadcastChanges();
            return;
        }

        // 3. 从无限背包扣材料（不够时从玩家普通背包扣）；Shift 点击时一次扣出尽可能多的份数
        int sets = maxTransfer ? maxTransferSets(chosen) : 1;
        if (sets < 1) {
            this.lastRecipeModCount = -1;
            this.updateCraftingResult();
            this.broadcastChanges();
            return;
        }
        int[] consumedCounts = new int[chosen.size()];
        boolean consumeOk = true;
        for (int i = 0; i < chosen.size(); i++) {
            int got = this.consumeFromPoolItem(chosen.get(i), sets);
            consumedCounts[i] = got;
            if (got != sets) {
                consumeOk = false;
                break;
            }
        }
        if (!consumeOk) {
            for (int i = 0; i < consumedCounts.length; i++) {
                int amount = consumedCounts[i];
                if (amount > 0) {
                    ItemStack remainder = this.data.insertStack(chosen.get(i).prototype.copyWithCount(amount));
                    if (!remainder.isEmpty()) {
                        this.playerInventory.player.drop(remainder, false);
                    }
                }
            }
            this.lastRecipeModCount = -1;
            this.updateCraftingResult();
            this.broadcastChanges();
            return;
        }

        // 4. 把材料摆进工作台，并记住这次点击的配方（兼容多配方冲突）
        if (sets > 1) {
            for (int i = 0; i < 9; i++) {
                if (!grid[i].isEmpty()) {
                    grid[i].setCount(sets);
                }
            }
        }
        this.fillingGrid = true;
        try {
            for (int i = 0; i < 9; i++) {
                this.craftSlots.setItem(i, grid[i]);
            }
        } finally {
            this.fillingGrid = false;
        }
        this.forcedRecipe = recipe;
        this.viewDirty = true;
        this.lastRecipeModCount = -1;
        this.updateCraftingResult();
        this.broadcastChanges();
    }

    private static boolean sameRecipeResult(ItemStack recipeResult, ItemStack expectedResult) {
        return recipeResult != null && expectedResult != null
                && !recipeResult.isEmpty() && !expectedResult.isEmpty()
                && recipeResult.getCount() == expectedResult.getCount()
                && ItemStack.isSameItemSameTags(recipeResult, expectedResult);
    }

    private static boolean layoutIngredients(CraftingRecipe recipe, List<PoolItem> chosen, ItemStack[] grid) {
        if (grid.length != 9) {
            return false;
        }
        int chosenIndex = 0;
        if (recipe instanceof IShapedRecipe<?> shaped) {
            int width = shaped.getRecipeWidth();
            int height = shaped.getRecipeHeight();
            if (width <= 0 || height <= 0 || width > 3 || height > 3) {
                return false;
            }
            List<Ingredient> raw = recipe.getIngredients();
            if (raw.size() == width * height) {
                for (int pos = 0; pos < raw.size(); pos++) {
                    Ingredient ingredient = raw.get(pos);
                    if (ingredient == null || ingredient.isEmpty()) {
                        continue;
                    }
                    if (chosenIndex >= chosen.size()) {
                        return false;
                    }
                    int row = pos / width;
                    int col = pos % width;
                    grid[row * 3 + col] = chosen.get(chosenIndex++).prototype.copy();
                }
                return chosenIndex == chosen.size();
            }
        }
        if (chosen.size() > 9) {
            return false;
        }
        for (int i = 0; i < chosen.size(); i++) {
            grid[i] = chosen.get(i).prototype.copy();
        }
        return true;
    }

    private List<PoolItem> selectIngredients(List<Ingredient> ingredients, ItemPool pool) {
        int count = ingredients.size();
        if (count == 0 || count > 9) {
            return null;
        }
        ArrayList<List<PoolItem>> options = new ArrayList<>(count);
        for (Ingredient ingredient : ingredients) {
            List<PoolItem> matches = this.matchIngredient(ingredient, pool);
            if (matches.isEmpty()) {
                return null;
            }
            options.add(matches);
        }
        // 按可选种类从少到多依次分配，并用带容量的增广路保证“数量也够”时一定能配出来
        Integer[] order = new Integer[count];
        for (int i = 0; i < count; i++) {
            order[i] = i;
        }
        Arrays.sort(order, Comparator.comparingInt(i -> options.get(i).size()));
        PoolItem[] chosen = new PoolItem[count];
        IdentityHashMap<PoolItem, List<Integer>> owners = new IdentityHashMap<>();
        for (int idx : order) {
            boolean[] seenIngredients = new boolean[count];
            Set<PoolItem> seenItems = Collections.newSetFromMap(new IdentityHashMap<PoolItem, Boolean>());
            seenIngredients[idx] = true;
            if (!this.tryAssignIngredient(idx, options, chosen, owners, seenIngredients, seenItems)) {
                return null;
            }
        }
        return Arrays.asList(chosen);
    }

    /**
     * 给某个配方槽位找材料：优先占用还有剩余数量的材料堆；
     * 如果某个材料堆容量已满，就尝试把占用它的其它槽位改派到别的材料，走增广路。
     */
    private boolean tryAssignIngredient(int ingredientIndex, List<List<PoolItem>> options,
            PoolItem[] chosen, IdentityHashMap<PoolItem, List<Integer>> owners,
            boolean[] seenIngredients, Set<PoolItem> seenItems) {
        for (PoolItem item : options.get(ingredientIndex)) {
            if (item.count <= 0 || !seenItems.add(item)) {
                continue;
            }
            List<Integer> assigned = owners.computeIfAbsent(item, k -> new ArrayList<>());
            if (assigned.size() < item.count) {
                assigned.add(ingredientIndex);
                chosen[ingredientIndex] = item;
                return true;
            }
            for (int i = 0; i < assigned.size(); i++) {
                int other = assigned.get(i);
                if (seenIngredients[other]) {
                    continue;
                }
                seenIngredients[other] = true;
                if (this.tryAssignIngredient(other, options, chosen, owners, seenIngredients, seenItems)) {
                    assigned.set(i, ingredientIndex);
                    chosen[ingredientIndex] = item;
                    return true;
                }
            }
        }
        return false;
    }

    private List<PoolItem> matchIngredient(Ingredient ingredient, ItemPool pool) {
        List<PoolItem> cached = pool.matchCache.get(ingredient);
        if (cached != null) {
            return cached;
        }
        ArrayList<PoolItem> result = new ArrayList<>();
        ItemStack[] candidates = null;
        try {
            candidates = ingredient.getItems();
        } catch (RuntimeException ignored) {
            // 个别模组的自定义 Ingredient 在 getItems 里可能抛异常，下面退回逐项 test
        }
        if (candidates != null) {
            for (ItemStack candidate : candidates) {
                if (candidate == null || candidate.isEmpty()) {
                    continue;
                }
                List<PoolItem> forItem = pool.byItem.get(candidate.getItem());
                if (forItem == null) {
                    continue;
                }
                for (PoolItem item : forItem) {
                    if (!result.contains(item) && ingredient.test(item.prototype)) {
                        result.add(item);
                    }
                }
            }
        }
        // 有些自定义 Ingredient 的 getItems() 返回空/占位屏障，或不包含 NBT 变体，再直接拿池子里的物品逐项 test
        if (result.isEmpty()) {
            for (PoolItem item : pool.items) {
                try {
                    if (item.count > 0 && ingredient.test(item.prototype)) {
                        result.add(item);
                    }
                } catch (RuntimeException ignored) {
                    // 单个自定义 Ingredient 测试失败不影响其它配方
                }
            }
        }
        pool.matchCache.put(ingredient, result);
        return result;
    }

    private List<Ingredient> nonEmptyIngredients(Recipe<?> recipe) {
        return this.recipeIngredientsCache.computeIfAbsent(recipe, r -> {
            ArrayList<Ingredient> list = new ArrayList<>();
            for (Ingredient ingredient : r.getIngredients()) {
                if (ingredient != null && !ingredient.isEmpty()) {
                    list.add(ingredient);
                }
            }
            return list;
        });
    }

    private ItemPool buildItemPool() {
        return this.buildItemPool(false, false);
    }

    /**
     * @param includePlayerInventory 是否把玩家普通背包 36 格也作为材料来源（JEI 一键转移用）
     * @param includeCraftGridPreview 是否把当前工作台里的物品也计入可用数量（只用于预览校验，不用于扣料）
     */
    private ItemPool buildItemPool(boolean includePlayerInventory, boolean includeCraftGridPreview) {
        ItemPool pool = new ItemPool();
        if (this.data == null) {
            return pool;
        }
        int total = this.data.getSlotCount();
        for (int i = 0; i < total; i++) {
            ItemStack stack = this.data.getStack(i);
            if (stack.isEmpty()) {
                continue;
            }
            PoolItem item = poolItem(pool, stack);
            item.count += stack.getCount();
            item.slotIndices.add(i);
        }
        if (includePlayerInventory) {
            for (int menuSlotIndex = PLAYER_INV_START; menuSlotIndex < PLAYER_INV_END; menuSlotIndex++) {
                ItemStack stack = this.slots.get(menuSlotIndex).getItem();
                if (stack.isEmpty()) {
                    continue;
                }
                PoolItem item = poolItem(pool, stack);
                item.count += stack.getCount();
                item.playerSlotIndices.add(menuSlotIndex);
            }
        }
        if (includeCraftGridPreview) {
            for (int i = 0; i < this.craftSlots.getContainerSize(); i++) {
                ItemStack stack = this.craftSlots.getItem(i);
                if (stack.isEmpty()) {
                    continue;
                }
                PoolItem item = poolItem(pool, stack);
                item.count += stack.getCount();
            }
        }
        return pool;
    }

    private static PoolItem poolItem(ItemPool pool, ItemStack stack) {
        StackKey key = StackKey.of(stack);
        PoolItem item = pool.byKey.get(key);
        if (item == null) {
            item = new PoolItem(stack.copyWithCount(1));
            pool.byKey.put(key, item);
            pool.items.add(item);
            pool.byItem.computeIfAbsent(stack.getItem(), k -> new ArrayList<>()).add(item);
        }
        return item;
    }

    /**
     * 从无限背包槽位优先扣 1 个；无限背包没有时再从玩家普通背包扣 1 个。
     * 使用池里记录好的槽位，避免每次批量合成都从第 0 页重新扫描。
     */
    private boolean consumeOneFromPoolItem(PoolItem item) {
        return this.consumeFromPoolItem(item, 1) == 1;
    }

    /**
     * 从池子里连续扣除最多 amount 个同类物品（先无限背包，再玩家普通背包），
     * 并同步减少 PoolItem.count。返回实际扣除数量。
     */
    private int consumeFromPoolItem(PoolItem item, int amount) {
        if (this.data == null || amount <= 0) {
            return 0;
        }
        int remaining = amount;
        int consumed = 0;
        while (remaining > 0 && item.nextSlotIndex < item.slotIndices.size()) {
            int slotIndex = item.slotIndices.get(item.nextSlotIndex);
            ItemStack stack = this.data.getStack(slotIndex);
            if (!stack.isEmpty() && ItemStack.isSameItemSameTags(stack, item.prototype)) {
                int take = Math.min(remaining, stack.getCount());
                this.data.removeStack(slotIndex, take);
                remaining -= take;
                consumed += take;
                if (this.data.getStack(slotIndex).isEmpty()) {
                    item.nextSlotIndex++;
                }
                continue;
            }
            item.nextSlotIndex++;
        }
        while (remaining > 0 && item.nextPlayerSlotIndex < item.playerSlotIndices.size()) {
            int menuSlotIndex = item.playerSlotIndices.get(item.nextPlayerSlotIndex);
            if (menuSlotIndex < 0 || menuSlotIndex >= this.slots.size()) {
                item.nextPlayerSlotIndex++;
                continue;
            }
            Slot slot = this.slots.get(menuSlotIndex);
            ItemStack stack = slot.getItem();
            if (!stack.isEmpty() && ItemStack.isSameItemSameTags(stack, item.prototype)) {
                int take = Math.min(remaining, stack.getCount());
                if (take >= stack.getCount()) {
                    slot.set(ItemStack.EMPTY);
                    item.nextPlayerSlotIndex++;
                } else {
                    ItemStack shrunk = stack.copy();
                    shrunk.shrink(take);
                    slot.set(shrunk);
                    slot.setChanged();
                }
                remaining -= take;
                consumed += take;
                continue;
            }
            item.nextPlayerSlotIndex++;
        }
        item.count -= consumed;
        return consumed;
    }

    /** 把当前左侧工作台里的东西全部退回无限背包，并清空工作台。 */
    private void clearCraftGridToStorage() {
        if (this.data == null) {
            return;
        }
        this.fillingGrid = true;
        try {
            for (int i = 0; i < this.craftSlots.getContainerSize(); i++) {
                ItemStack stack = this.craftSlots.getItem(i);
                if (!stack.isEmpty()) {
                    this.craftSlots.setItem(i, ItemStack.EMPTY);
                    ItemStack remainder = this.data.insertStack(stack.copy());
                    if (!remainder.isEmpty()) {
                        this.playerInventory.player.drop(remainder, false);
                    }
                }
            }
        } finally {
            this.fillingGrid = false;
        }
        this.forcedRecipe = null;
        this.viewDirty = true;
        this.lastRecipeModCount = -1;
    }

    private static boolean matchesRecipeGrid(CraftingRecipe recipe, ItemStack[] grid, Level level) {
        TempCraftingContainer container = new TempCraftingContainer();
        for (int i = 0; i < 9 && i < grid.length; i++) {
            if (grid[i] != null && !grid[i].isEmpty()) {
                container.setItem(i, grid[i].copy());
            }
        }
        return recipe.matches(container, level);
    }

    /**
     * 第三方物品管理器（JEI 等）的“+”按钮调用：按配方 ID 把材料从无限背包
     * （不够时再从玩家普通背包）摆进左侧 3×3 工作台，由玩家手动取走成品。
     * maxTransfer 为 true（Shift+左键“+”）时，把能摆进工作台的材料尽可能全部摆进去。
     */
    public void transferRecipeFromJei(ResourceLocation recipeId, boolean maxTransfer) {
        if (this.clientSide || this.data == null || recipeId == null) {
            return;
        }
        Player player = this.playerInventory.player;
        if (!(player instanceof ServerPlayer serverPlayer)) {
            return;
        }
        Level level = player.level();
        Optional<? extends Recipe<?>> optional = level.getRecipeManager().byKey(recipeId);
        if (optional.isEmpty() || !(optional.get() instanceof CraftingRecipe recipe)
                || recipe.isSpecial() || !recipe.canCraftInDimensions(3, 3)) {
            sendActionBar(serverPlayer, Component.translatable("message.infiniteinventory.jei_cannot_fit"));
            return;
        }
        List<Ingredient> ingredients = this.nonEmptyIngredients(recipe);
        if (ingredients.isEmpty() || ingredients.size() > 9) {
            sendActionBar(serverPlayer, Component.translatable("message.infiniteinventory.jei_cannot_fit"));
            return;
        }

        // 1. 先只做校验（无限背包 + 玩家背包 + 当前工作台里已有的材料），材料不够时不动原工作台
        ItemStack[] previewGrid = new ItemStack[9];
        Arrays.fill(previewGrid, ItemStack.EMPTY);
        ItemPool previewPool = this.buildItemPool(true, true);
        List<PoolItem> previewChosen = this.selectIngredients(ingredients, previewPool);
        boolean previewOk = previewChosen != null
                && layoutIngredients(recipe, previewChosen, previewGrid)
                && matchesRecipeGrid(recipe, previewGrid, level);
        if (!previewOk) {
            sendActionBar(serverPlayer, Component.translatable("message.infiniteinventory.jei_missing_materials"));
            return;
        }

        // 2. 正式转移：清空工作台（物品退回无限背包）后重新选料，优先从无限背包扣，不够再扣玩家背包
        this.clearCraftGridToStorage();
        ItemPool pool = this.buildItemPool(true, false);
        List<PoolItem> chosen = this.selectIngredients(ingredients, pool);
        ItemStack[] grid = new ItemStack[9];
        Arrays.fill(grid, ItemStack.EMPTY);
        if (chosen == null || !layoutIngredients(recipe, chosen, grid)
                || !matchesRecipeGrid(recipe, grid, level)) {
            this.lastRecipeModCount = -1;
            this.updateCraftingResult();
            this.broadcastChanges();
            sendActionBar(serverPlayer, Component.translatable("message.infiniteinventory.jei_missing_materials"));
            return;
        }
        int sets = maxTransfer ? maxTransferSets(chosen) : 1;
        if (sets < 1) {
            this.lastRecipeModCount = -1;
            this.updateCraftingResult();
            this.broadcastChanges();
            sendActionBar(serverPlayer, Component.translatable("message.infiniteinventory.jei_missing_materials"));
            return;
        }
        if (sets > 1) {
            for (int i = 0; i < 9; i++) {
                if (!grid[i].isEmpty()) {
                    grid[i].setCount(sets);
                }
            }
        }

        // 3. 扣除材料（每个工作台格子要扣 sets 个；同一个物品出现在多个格子时会分别扣除）
        int[] consumedCounts = new int[chosen.size()];
        boolean consumeOk = true;
        for (int i = 0; i < chosen.size(); i++) {
            int got = this.consumeFromPoolItem(chosen.get(i), sets);
            consumedCounts[i] = got;
            if (got != sets) {
                consumeOk = false;
                break;
            }
        }
        if (!consumeOk) {
            for (int i = 0; i < consumedCounts.length; i++) {
                int amount = consumedCounts[i];
                if (amount > 0) {
                    ItemStack remainder = this.data.insertStack(chosen.get(i).prototype.copyWithCount(amount));
                    if (!remainder.isEmpty()) {
                        player.drop(remainder, false);
                    }
                }
            }
            this.lastRecipeModCount = -1;
            this.updateCraftingResult();
            this.broadcastChanges();
            sendActionBar(serverPlayer, Component.translatable("message.infiniteinventory.jei_missing_materials"));
            return;
        }

        // 4. 摆进工作台并记住 JEI 选中的配方
        this.fillingGrid = true;
        try {
            for (int i = 0; i < 9; i++) {
                this.craftSlots.setItem(i, grid[i]);
            }
        } finally {
            this.fillingGrid = false;
        }
        this.forcedRecipe = recipe;
        this.viewDirty = true;
        this.lastRecipeModCount = -1;
        this.updateCraftingResult();
        this.broadcastChanges();
        if (sets > 1) {
            sendActionBar(serverPlayer,
                    Component.translatable("message.infiniteinventory.jei_transferred_many", sets));
        } else {
            sendActionBar(serverPlayer, Component.translatable("message.infiniteinventory.jei_transferred"));
        }
    }

    /** 按当前材料池，计算每格最多能摆多少份（受可用数量与工作台槽位堆叠上限限制）。 */
    private static int maxTransferSets(List<PoolItem> chosen) {
        IdentityHashMap<PoolItem, Integer> multiplicity = new IdentityHashMap<>();
        for (PoolItem item : chosen) {
            multiplicity.merge(item, 1, Integer::sum);
        }
        long sets = Long.MAX_VALUE;
        for (Map.Entry<PoolItem, Integer> entry : multiplicity.entrySet()) {
            PoolItem item = entry.getKey();
            int perCraft = entry.getValue();
            long byAmount = item.count / perCraft;
            int byStack = item.prototype.getMaxStackSize() > 1
                    ? GlobalStackRules.maxStackSize() : 1;
            sets = Math.min(sets, Math.min(byAmount, byStack));
        }
        if (sets == Long.MAX_VALUE || sets < 1) {
            return sets == Long.MAX_VALUE ? 1 : 0;
        }
        return (int) Math.min(sets, Integer.MAX_VALUE);
    }

    private static void sendActionBar(ServerPlayer player, Component message) {
        player.displayClientMessage(message, true);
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
        if (buttonId == BUTTON_RECIPE_PREV) {
            this.syncCraftableRecipesIfNeeded();
            if (this.recipePage > 0) {
                this.recipePage--;
                this.fillRecipeDisplay();
                this.broadcastChanges();
            }
            return true;
        }
        if (buttonId == BUTTON_RECIPE_NEXT) {
            this.syncCraftableRecipesIfNeeded();
            if (this.recipePage + 1 < this.recipePages) {
                this.recipePage++;
                this.fillRecipeDisplay();
                this.broadcastChanges();
            }
            return true;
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

    /** 玩家 36 格背包还能再放下多少个指定物品（用于判断能否整组拿走合成结果）。 */
    private int playerInventoryRoom(ItemStack stack) {
        long room = 0;
        for (int i = PLAYER_INV_START; i < PLAYER_INV_END; i++) {
            Slot slot = this.slots.get(i);
            ItemStack existing = slot.getItem();
            int limit = Math.min(slot.getMaxStackSize(), stack.getMaxStackSize());
            if (existing.isEmpty()) {
                room += limit;
            } else if (ItemStack.isSameItemSameTags(existing, stack)) {
                room += Math.max(0, limit - existing.getCount());
            }
            if (room >= stack.getCount()) {
                return stack.getCount();
            }
        }
        return (int) Math.min(room, Integer.MAX_VALUE);
    }

    /**
     * 直接往玩家普通背包槽位放物品：优先合并同类，再放入空槽位。
     * 不依赖 Slot/ItemStack 的全局堆叠上限（即使槽位仍然只认 64，这里也按 10.7 亿上限整叠放进去）。
     */
    private ItemStack putIntoPlayerSlotsDirect(ItemStack stack) {
        if (stack.isEmpty()) {
            return stack;
        }
        int cap = GlobalStackRules.maxStackSize();
        for (int i = PLAYER_INV_START; i < PLAYER_INV_END && !stack.isEmpty(); i++) {
            Slot slot = this.slots.get(i);
            ItemStack existing = slot.getItem();
            if (!existing.isEmpty() && ItemStack.isSameItemSameTags(existing, stack)) {
                int room = cap - existing.getCount();
                if (room > 0) {
                    int move = Math.min(room, stack.getCount());
                    ItemStack updated = existing.copy();
                    updated.setCount(existing.getCount() + move);
                    slot.set(updated);
                    slot.setChanged();
                    stack.shrink(move);
                }
            }
        }
        for (int i = PLAYER_INV_START; i < PLAYER_INV_END && !stack.isEmpty(); i++) {
            Slot slot = this.slots.get(i);
            if (slot.getItem().isEmpty() && slot.mayPlace(stack)) {
                int move = Math.min(cap, stack.getCount());
                ItemStack placed = stack.copyWithCount(move);
                slot.set(placed);
                slot.setChanged();
                stack.shrink(move);
            }
        }
        return stack;
    }

    /**
     * 玩家背包槽位左键放置兜底：光标上拿着超过 64 的整叠物品时，直接整叠放进当前槽位，
     * 不再走原版 {@code Slot#safeInsert}/{@code doClick} 按 64 拆分并铺满空槽的路径。
     */
    @Override
    public void clicked(int slotId, int button, ClickType clickType, Player player) {
        if (clickType == ClickType.PICKUP && button == 0
                && slotId >= PLAYER_INV_START && slotId < PLAYER_INV_END) {
            ItemStack carried = this.getCarried();
            if (!carried.isEmpty() && carried.getMaxStackSize() > 1) {
                Slot slot = this.slots.get(slotId);
                int cap = GlobalStackRules.maxStackSize();
                if (slot.mayPlace(carried)) {
                    ItemStack existing = slot.getItem();
                    if (existing.isEmpty()) {
                        int move = Math.min(cap, carried.getCount());
                        ItemStack placed = carried.copyWithCount(move);
                        slot.setByPlayer(placed);
                        slot.setChanged();
                        carried.shrink(move);
                        if (carried.isEmpty()) {
                            this.setCarried(ItemStack.EMPTY);
                        }
                        if (!this.clientSide) {
                            LOGGER.info("[InfiniteInventory] 点击放入玩家槽 {}: clientSide={}, carriedLeft={}, slotCount={}, slotMax={}, itemMax={}, invMax={}",
                                    slotId, this.clientSide, carried.getCount(), slot.getItem().getCount(),
                                    slot.getMaxStackSize(carried), carried.getMaxStackSize(),
                                    player.getInventory().getMaxStackSize());
                            this.broadcastChanges();
                        }
                        return;
                    } else if (ItemStack.isSameItemSameTags(existing, carried)) {
                        int room = cap - existing.getCount();
                        if (room > 0) {
                            int move = Math.min(room, carried.getCount());
                            ItemStack updated = existing.copy();
                            updated.setCount(existing.getCount() + move);
                            slot.setByPlayer(updated);
                            slot.setChanged();
                            carried.shrink(move);
                            if (carried.isEmpty()) {
                                this.setCarried(ItemStack.EMPTY);
                            }
                            if (!this.clientSide) {
                                this.broadcastChanges();
                            }
                            return;
                        }
                    }
                }
            }
        }
        if (!this.clientSide && clickType == ClickType.PICKUP && slotId >= PLAYER_INV_START && slotId < PLAYER_INV_END
                && !this.getCarried().isEmpty()) {
            ItemStack c = this.getCarried();
            LOGGER.info("[InfiniteInventory] 点击玩家槽走原版路径: slotId={}, button={}, carried={}, slotMax={}, itemMax={}, invMax={}",
                    slotId, button, c.getCount(), this.slots.get(slotId).getMaxStackSize(c),
                    c.getMaxStackSize(), player.getInventory().getMaxStackSize());
        }
        super.clicked(slotId, button, clickType, player);
    }
    /**
     * Shift+左键点击结果槽：把工作台里的材料一次全部合完。
     *
     * <p>如果工作台里只有 1 份材料（比如刚点过左侧「可合成」配方），会先从无限背包和
     * 玩家普通背包里补充与工作台相同的材料，再按最多能合的份数批量合成；产物优先放进
     * 玩家普通背包，放不下的进入无限背包，不再有 64 份的批次上限。</p>
     */
    private ItemStack craftResultAll(Player player, Slot resultSlot) {
        if (this.clientSide || this.data == null) {
            // 客户端不做预测，等服务端同步结果
            return ItemStack.EMPTY;
        }
        if (resultSlot == null || !resultSlot.hasItem()) {
            return ItemStack.EMPTY;
        }
        Level level = player.level();
        CraftingRecipe recipe = null;
        if (this.forcedRecipe != null
                && this.forcedRecipe.canCraftInDimensions(3, 3)
                && this.forcedRecipe.matches(this.craftSlots, level)) {
            recipe = this.forcedRecipe;
        } else {
            Optional<CraftingRecipe> optional = level.getRecipeManager()
                    .getRecipeFor(RecipeType.CRAFTING, this.craftSlots, level);
            if (optional.isPresent()) {
                recipe = optional.get();
            }
        }
        if (recipe == null) {
            return ItemStack.EMPTY;
        }

        // 1. 先从无限背包 / 普通背包把工作台里的每种材料补到尽量多
        this.topUpCraftGridFromInventory(player);

        if (!recipe.matches(this.craftSlots, level)) {
            this.updateCraftingResult();
            this.broadcastChanges();
            return ItemStack.EMPTY;
        }
        ItemStack perCraft = recipe.assemble(this.craftSlots, level.registryAccess());
        if (perCraft.isEmpty() || !perCraft.isItemEnabled(level.enabledFeatures())) {
            this.updateCraftingResult();
            this.broadcastChanges();
            return ItemStack.EMPTY;
        }

        int maxByGrid = Integer.MAX_VALUE;
        for (int i = 0; i < this.craftSlots.getContainerSize(); i++) {
            ItemStack cell = this.craftSlots.getItem(i);
            if (!cell.isEmpty()) {
                maxByGrid = Math.min(maxByGrid, cell.getCount());
            }
        }
        if (maxByGrid <= 0 || maxByGrid == Integer.MAX_VALUE) {
            return ItemStack.EMPTY;
        }

        NonNullList<ItemStack> remainders = level.getRecipeManager()
                .getRemainingItemsFor(RecipeType.CRAFTING, this.craftSlots, level);
        boolean hasRemainder = false;
        for (ItemStack remainder : remainders) {
            if (!remainder.isEmpty()) {
                hasRemainder = true;
                break;
            }
        }
        if (hasRemainder) {
            // 带容器返还的特殊配方（蛋糕、蘑菇煲等）走逐次合成，保证返还物逻辑完全一致
            return this.craftResultOneByOne(player, resultSlot, perCraft, maxByGrid);
        }

        int perCount = Math.max(1, perCraft.getCount());
        long maxStack = GlobalStackRules.maxStackSize();
        int crafts = (int) Math.min(maxByGrid, maxStack / perCount);
        if (crafts <= 0) {
            return ItemStack.EMPTY;
        }
        ItemStack returned = perCraft.copyWithCount(perCount);
        ItemStack total = perCraft.copyWithCount(crafts * perCount);

        // 2. 产物先放玩家普通背包，放不下的进无限背包
        ItemStack toGive = this.putIntoPlayerSlotsDirect(total.copy());
        if (!toGive.isEmpty()) {
            ItemStack leftover = this.data.insertStack(toGive);
            if (!leftover.isEmpty()) {
                player.drop(leftover, false);
            }
            this.viewDirty = true;
        }

        // 3. 一次性扣除 crafts 份材料（每格每份消耗 1 个）
        this.fillingGrid = true;
        try {
            for (int i = 0; i < this.craftSlots.getContainerSize(); i++) {
                ItemStack cell = this.craftSlots.getItem(i);
                if (cell.isEmpty()) {
                    continue;
                }
                int left = cell.getCount() - crafts;
                if (left <= 0) {
                    this.craftSlots.setItem(i, ItemStack.EMPTY);
                } else {
                    ItemStack shrunk = cell.copy();
                    shrunk.setCount(left);
                    this.craftSlots.setItem(i, shrunk);
                }
            }
        } finally {
            this.fillingGrid = false;
        }

        if (player instanceof ServerPlayer serverPlayer) {
            this.resultSlots.setRecipeUsed(level, serverPlayer, recipe);
        }
        ForgeEventFactory.firePlayerCraftingEvent(player, returned.copy(), this.craftSlots);
        this.lastRecipeModCount = -1;
        this.updateCraftingResult();
        this.broadcastChanges();
        return returned;
    }

    /** 带容器返还物的特殊配方：逐次调用结果槽的原版 onTake，保证返还物完全一致。 */
    private ItemStack craftResultOneByOne(Player player, Slot resultSlot, ItemStack perCraft, int maxByGrid) {
        ItemStack firstResult = ItemStack.EMPTY;
        int limit = Math.min(maxByGrid, 4096);
        int crafted = 0;
        for (; crafted < limit; crafted++) {
            ItemStack output = resultSlot.getItem();
            if (output.isEmpty() || !ItemStack.isSameItemSameTags(perCraft, output)) {
                break;
            }
            ItemStack result = output.copy();
            ItemStack toGive = this.putIntoPlayerSlotsDirect(result.copy());
            if (!toGive.isEmpty()) {
                ItemStack leftover = this.data.insertStack(toGive);
                if (!leftover.isEmpty()) {
                    break;
                }
                this.viewDirty = true;
            }
            if (firstResult.isEmpty()) {
                firstResult = result;
            }
            resultSlot.onTake(player, result);
        }
        this.lastRecipeModCount = -1;
        this.updateCraftingResult();
        this.broadcastChanges();
        if (crafted >= limit && resultSlot.hasItem()
                && ItemStack.isSameItem(firstResult, resultSlot.getItem())) {
            return ItemStack.EMPTY;
        }
        return firstResult;
    }

    /** 从无限背包和玩家普通背包补充工作台里现有材料的数量，让 Shift 批量合成能一次合完。 */
    private void topUpCraftGridFromInventory(Player player) {
        if (this.data == null) {
            return;
        }
        int maxCell = GlobalStackRules.maxStackSize();
        this.fillingGrid = true;
        try {
            for (int i = 0; i < this.craftSlots.getContainerSize(); i++) {
                ItemStack cell = this.craftSlots.getItem(i);
                if (cell.isEmpty() || cell.getMaxStackSize() <= 1) {
                    continue; // 不可堆叠材料（水桶、工具等）不补数量
                }
                int need = maxCell - cell.getCount();
                if (need <= 0) {
                    continue;
                }
                int taken = this.takeMatchingFromStorageAndPlayer(player, cell, need);
                if (taken > 0) {
                    cell.grow(taken);
                }
            }
        } finally {
            this.fillingGrid = false;
        }
    }

    /** 从无限背包（优先）和玩家普通背包里取出与 sample 相同的最多 amount 个物品，返回实际取出数量。 */
    private int takeMatchingFromStorageAndPlayer(Player player, ItemStack sample, int amount) {
        int remaining = amount;
        int taken = 0;
        if (this.data != null) {
            int total = this.data.getSlotCount();
            for (int i = 0; i < total && remaining > 0; i++) {
                ItemStack stack = this.data.getStack(i);
                if (stack.isEmpty() || !ItemStack.isSameItemSameTags(stack, sample)) {
                    continue;
                }
                int take = Math.min(remaining, stack.getCount());
                ItemStack left = stack.copy();
                left.shrink(take);
                this.data.setStack(i, left.isEmpty() ? ItemStack.EMPTY : left);
                remaining -= take;
                taken += take;
            }
        }
        for (int menuSlotIndex = PLAYER_INV_START; menuSlotIndex < PLAYER_INV_END && remaining > 0; menuSlotIndex++) {
            Slot slot = this.slots.get(menuSlotIndex);
            ItemStack stack = slot.getItem();
            if (stack.isEmpty() || !ItemStack.isSameItemSameTags(stack, sample)) {
                continue;
            }
            int take = Math.min(remaining, stack.getCount());
            if (take >= stack.getCount()) {
                slot.set(ItemStack.EMPTY);
            } else {
                ItemStack shrunk = stack.copy();
                shrunk.shrink(take);
                slot.set(shrunk);
                slot.setChanged();
            }
            remaining -= take;
            taken += take;
        }
        if (taken > 0) {
            this.viewDirty = true;
        }
        return taken;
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

        if (index == CRAFT_RESULT_INDEX) {
            return this.craftResultAll(player, slot);
        }

        ItemStack stack = slot.getItem();
        ItemStack original = stack.copy();

        if (index >= CRAFT_GRID_START && index < CRAFT_GRID_END) {
            // 合成格 -> 玩家背包；直接整叠写入普通槽位，避免 moveItemStackTo 按槽位上限拆成 64；
            // 玩家背包放不下的部分直接转入无限背包
            ItemStack remaining = this.putIntoPlayerSlotsDirect(stack);
            boolean movedToStorage = false;
            if (!remaining.isEmpty() && !this.clientSide && this.data != null) {
                ItemStack leftover = this.data.insertStack(remaining);
                if (leftover.getCount() != remaining.getCount()) {
                    remaining = leftover;
                    movedToStorage = true;
                }
            }
            if (remaining.getCount() == original.getCount()) {
                return ItemStack.EMPTY;
            }
            slot.set(remaining);
            if (movedToStorage) {
                this.viewDirty = true;
                this.broadcastChanges();
            }
            return original;
        }

        if (index < STORAGE_SLOTS) {
            // 无限背包 -> 玩家背包（直接写入槽位，不受槽位上限被意外限制为 64 的影响）
            ItemStack remaining = this.putIntoPlayerSlotsDirect(stack);
            if (remaining.getCount() == original.getCount()) {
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
        // 关界面时把左侧合成格里的物品退回无限背包（只有无限背包也塞不下时才掉到地上）
        if (this.clientSide) {
            this.craftSlots.clearContent();
        } else {
            for (int i = 0; i < this.craftSlots.getContainerSize(); i++) {
                ItemStack stack = this.craftSlots.removeItemNoUpdate(i);
                if (stack.isEmpty()) {
                    continue;
                }
                ItemStack leftover = this.data != null ? this.data.insertStack(stack) : stack;
                if (!leftover.isEmpty()) {
                    player.drop(leftover, false);
                }
            }
            this.resultSlots.setItem(0, ItemStack.EMPTY);
        }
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