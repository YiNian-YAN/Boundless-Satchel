package com.yinian.infiniteinventory.menu;

import com.yinian.infiniteinventory.ItemCategory;
import com.yinian.infiniteinventory.network.DestroyItemPacket;
import com.yinian.infiniteinventory.network.InsertCarriedPacket;
import com.yinian.infiniteinventory.network.ModNetwork;
import com.yinian.infiniteinventory.network.UpdateFilterPacket;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import org.lwjgl.glfw.GLFW;
import yalter.mousetweaks.api.MouseTweaksDisableWheelTweak;

/**
 * 无限背包界面：自绘深色面板（不依赖额外贴图，也不会和整合包里的 UI 材质包冲突）。
 * 顶部提供搜索框和分类按钮，右侧提供垃圾桶槽位。
 */
@MouseTweaksDisableWheelTweak
public class InfiniteInventoryScreen extends AbstractContainerScreen<InfiniteInventoryMenu> {
    private EditBox searchBox;
    private Button categoryButton;
    private Button pickupButton;
    /** 搜索框当前文本（重开/缩放界面时保留）。 */
    private String query = "";
    /** 客户端当前选中的分类，随点击本地切换并通知服务端。 */
    private int clientCategory = ItemCategory.ALL.id();

    public InfiniteInventoryScreen(InfiniteInventoryMenu menu, Inventory playerInventory, Component title) {
        super(menu, playerInventory, title);
        this.imageWidth = InfiniteInventoryMenu.IMAGE_WIDTH;
        this.imageHeight = InfiniteInventoryMenu.IMAGE_HEIGHT;
    }

    @Override
    protected void init() {
        super.init();
        this.clientCategory = this.menu.category;

        int x = this.leftPos;
        int y = this.topPos;

        // 搜索框
        this.searchBox = new EditBox(this.font,
                x + InfiniteInventoryMenu.SEARCH_X, y + InfiniteInventoryMenu.SEARCH_Y,
                InfiniteInventoryMenu.SEARCH_W, InfiniteInventoryMenu.SEARCH_H,
                Component.translatable("gui.infiniteinventory.search_hint"));
        this.searchBox.setMaxLength(50);
        this.searchBox.setBordered(true);
        this.searchBox.setValue(this.query);
        this.searchBox.setHint(Component.translatable("gui.infiniteinventory.search_hint")
                .withStyle(ChatFormatting.DARK_GRAY));
        this.searchBox.setResponder(this::onQueryChanged);
        this.addRenderableWidget(this.searchBox);

        // 分类按钮（左键下一个分类，Shift+左键上一个分类）
        this.categoryButton = Button.builder(categoryLabel(this.clientCategory), b -> cycleCategory())
                .bounds(x + InfiniteInventoryMenu.CATEGORY_X, y + InfiniteInventoryMenu.CATEGORY_Y,
                        InfiniteInventoryMenu.CATEGORY_W, InfiniteInventoryMenu.CATEGORY_H)
                .build();
        this.addRenderableWidget(this.categoryButton);

        // 翻页按钮 + 一键整理全部
        this.addNavButton(x, y, 16, 28, "gui.infiniteinventory.first", InfiniteInventoryMenu.BUTTON_FIRST);
        this.addNavButton(x, y, 47, 36, "gui.infiniteinventory.prev", InfiniteInventoryMenu.BUTTON_PREV);
        this.addNavButton(x, y, 86, 36, "gui.infiniteinventory.next", InfiniteInventoryMenu.BUTTON_NEXT);
        this.addNavButton(x, y, 125, 28, "gui.infiniteinventory.last", InfiniteInventoryMenu.BUTTON_LAST);
        this.addNavButton(x, y, 158, 48, "gui.infiniteinventory.sort_all", InfiniteInventoryMenu.BUTTON_SORT);

        // 掉落物拾取去向切换按钮（直接进无限背包 / 普通背包优先，满了再进无限背包）
        this.pickupButton = Button.builder(pickupLabel(this.menu.pickupToInfinite),
                        b -> sendButton(InfiniteInventoryMenu.BUTTON_TOGGLE_PICKUP))
                .bounds(x + InfiniteInventoryMenu.PICKUP_X, y + InfiniteInventoryMenu.PICKUP_Y,
                        InfiniteInventoryMenu.PICKUP_W, InfiniteInventoryMenu.PICKUP_H)
                .build();
        this.addRenderableWidget(this.pickupButton);
    }

    private static Component pickupLabel(int pickupToInfinite) {
        return Component.translatable(pickupToInfinite != 0
                ? "gui.infiniteinventory.pickup_infinite"
                : "gui.infiniteinventory.pickup_player");
    }

    private void addNavButton(int x, int y, int buttonX, int buttonW, String translationKey, int buttonId) {
        this.addRenderableWidget(Button.builder(Component.translatable(translationKey), b -> sendButton(buttonId))
                .bounds(x + buttonX, y + InfiniteInventoryMenu.NAV_Y, buttonW, 16)
                .build());
    }

    private static Component categoryLabel(int categoryId) {
        return Component.translatable("gui.infiniteinventory.category",
                Component.translatable(ItemCategory.byId(categoryId).translationKey()));
    }

    private void onQueryChanged(String text) {
        this.query = text;
        sendFilter();
    }

    private void cycleCategory() {
        int count = ItemCategory.count();
        if (Screen.hasShiftDown()) {
            this.clientCategory = (this.clientCategory + count - 1) % count;
        } else {
            this.clientCategory = (this.clientCategory + 1) % count;
        }
        if (this.categoryButton != null) {
            this.categoryButton.setMessage(categoryLabel(this.clientCategory));
        }
        sendFilter();
    }

    private void sendFilter() {
        if (this.minecraft != null && this.minecraft.player != null) {
            ModNetwork.CHANNEL.sendToServer(new UpdateFilterPacket(this.query, this.clientCategory));
        }
    }

    private void sendButton(int buttonId) {
        if (this.minecraft != null && this.minecraft.gameMode != null) {
            this.minecraft.gameMode.handleInventoryButtonClick(this.menu.containerId, buttonId);
        }
    }

    private void sendDestroy(int slotIndex) {
        if (this.minecraft != null && this.minecraft.player != null) {
            ModNetwork.CHANNEL.sendToServer(new DestroyItemPacket(slotIndex));
        }
    }

    /** 按屏幕坐标查找当前鼠标下的槽位。 */
    private Slot slotAt(double mouseX, double mouseY) {
        for (Slot slot : this.menu.slots) {
            if (slot.isActive()
                    && mouseX >= this.leftPos + slot.x - 1 && mouseX < this.leftPos + slot.x + 17
                    && mouseY >= this.topPos + slot.y - 1 && mouseY < this.topPos + slot.y + 17) {
                return slot;
            }
        }
        return null;
    }

    /** 筛选视图当前页里，前多少个显示槽位有对应的筛选结果。 */
    private int mappedSlotsOnPage() {
        if (this.menu.filtered == 0) {
            return InfiniteInventoryMenu.STORAGE_SLOTS;
        }
        return Math.max(0, Math.min(InfiniteInventoryMenu.STORAGE_SLOTS,
                this.menu.resultCount - this.menu.page * InfiniteInventoryMenu.STORAGE_SLOTS));
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        Slot slot = this.slotAt(mouseX, mouseY);
        // Shift + 右键：快捷销毁鼠标所在槽位的整叠物品
        if (button == 1 && Screen.hasShiftDown() && this.menu.getCarried().isEmpty()) {
            if (slot != null && slot.hasItem() && slot.index != InfiniteInventoryMenu.TRASH_SLOT_INDEX) {
                sendDestroy(slot.index);
                return true;
            }
        }
        // 筛选视图里没有对应结果的空槽位：左键把整叠、右键 1 个直接存进无限背包
        if ((button == 0 || button == 1) && !this.menu.getCarried().isEmpty()
                && slot != null && slot.index >= 0 && slot.index < InfiniteInventoryMenu.STORAGE_SLOTS
                && slot.index >= mappedSlotsOnPage()) {
            ModNetwork.CHANNEL.sendToServer(new InsertCarriedPacket(button == 1));
            return true;
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollDelta) {
        // 滚轮不做任何事：禁止像原版/鼠标手势模组那样滚动移动物品
        return true;
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        // 鼠标停在物品上按 Delete：快捷销毁（搜索框聚焦时 Delete 仍然用于删除输入的文字）
        if (keyCode == GLFW.GLFW_KEY_DELETE
                && this.getFocused() != this.searchBox
                && this.menu.getCarried().isEmpty()
                && this.hoveredSlot != null
                && this.hoveredSlot.hasItem()
                && this.hoveredSlot.index != InfiniteInventoryMenu.TRASH_SLOT_INDEX) {
            sendDestroy(this.hoveredSlot.index);
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    @Override
    public void render(GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTick) {
        if (this.pickupButton != null) {
            this.pickupButton.setMessage(pickupLabel(this.menu.pickupToInfinite));
        }
        // 与原生箱子界面一致：先画暗化背景，再画界面，最后画悬浮物品详情（tooltip）
        this.renderBackground(guiGraphics);
        super.render(guiGraphics, mouseX, mouseY, partialTick);
        this.renderTooltip(guiGraphics, mouseX, mouseY);

        // 空的垃圾桶悬停提示
        if (this.hoveredSlot != null
                && this.hoveredSlot.index == InfiniteInventoryMenu.TRASH_SLOT_INDEX
                && !this.hoveredSlot.hasItem()
                && this.menu.getCarried().isEmpty()) {
            guiGraphics.renderTooltip(this.font,
                    Component.translatable("gui.infiniteinventory.trash_hint"), mouseX, mouseY);
        }
    }

    @Override
    protected void renderBg(GuiGraphics guiGraphics, float partialTick, int mouseX, int mouseY) {
        int x0 = this.leftPos;
        int y0 = this.topPos;
        int x1 = x0 + this.imageWidth;
        int y1 = y0 + this.imageHeight;

        // 面板底色（上浅下深的淡紫黑渐变）
        guiGraphics.fillGradient(x0, y0, x1, y1, 0xF01A1622, 0xF0262033);
        // 外边框
        guiGraphics.fill(x0, y0, x1, y0 + 1, 0xFF6B5C8A);
        guiGraphics.fill(x0, y1 - 1, x1, y1, 0xFF3A324C);
        guiGraphics.fill(x0, y0, x0 + 1, y1, 0xFF6B5C8A);
        guiGraphics.fill(x1 - 1, y0, x1, y1, 0xFF3A324C);
        // 标题下的分隔线
        guiGraphics.fill(x0 + 8, y0 + 17, x1 - 8, y0 + 18, 0x668877AA);

        // 每个槽位的凹陷方块（物品格本身由原版 renderSlot 绘制）
        for (Slot slot : this.menu.slots) {
            int sx = x0 + slot.x - 1;
            int sy = y0 + slot.y - 1;
            if (slot.index == InfiniteInventoryMenu.TRASH_SLOT_INDEX) {
                // 垃圾桶：暗红色槽位
                guiGraphics.fill(sx, sy, sx + 18, sy + 18, 0xFF8A3B3B);
                guiGraphics.fill(sx + 1, sy + 1, sx + 17, sy + 17, 0xFF2A1212);
            } else {
                guiGraphics.fill(sx, sy, sx + 18, sy + 18, 0xFF4B4166);
                guiGraphics.fill(sx + 1, sy + 1, sx + 17, sy + 17, 0xFF14101D);
            }
        }
    }

    @Override
    protected void renderLabels(GuiGraphics guiGraphics, int mouseX, int mouseY) {
        guiGraphics.drawString(this.font, this.title, 10, 7, 0xFFF2E9FF, false);

        Component pageText;
        if (this.menu.filtered != 0) {
            pageText = Component.translatable("gui.infiniteinventory.page_filtered",
                    this.menu.resultCount, this.menu.page + 1, this.menu.pages);
        } else {
            pageText = Component.translatable("gui.infiniteinventory.page",
                    this.menu.page + 1, this.menu.pages);
        }
        int pageWidth = this.font.width(pageText);
        guiGraphics.drawString(this.font, pageText, this.imageWidth - 10 - pageWidth, 7, 0xFFC9B6EC, false);

        // 玩家背包标题
        guiGraphics.drawString(this.font, Component.translatable("gui.infiniteinventory.inventory"),
                InfiniteInventoryMenu.INV_X, InfiniteInventoryMenu.INV_Y - 11, 0xFFC9B6EC, false);
        // 快捷销毁提示（与背包标题同一行，右对齐）
        Component destroyHint = Component.translatable("gui.infiniteinventory.destroy_hint");
        guiGraphics.drawString(this.font, destroyHint,
                this.imageWidth - 10 - this.font.width(destroyHint),
                InfiniteInventoryMenu.INV_Y - 11, 0xFF8F82B0, false);

        // 垃圾桶标题与提示
        Component trashTitle = Component.translatable("gui.infiniteinventory.trash");
        int trashX = InfiniteInventoryMenu.TRASH_X + 8 - this.font.width(trashTitle) / 2;
        guiGraphics.drawString(this.font, trashTitle, trashX, InfiniteInventoryMenu.TRASH_Y - 12, 0xFFFF9A9A, false);
        Component trashShort = Component.translatable("gui.infiniteinventory.trash_short");
        int trashShortX = InfiniteInventoryMenu.TRASH_X + 8 - this.font.width(trashShort) / 2;
        guiGraphics.drawString(this.font, trashShort, trashShortX,
                InfiniteInventoryMenu.TRASH_Y + 20, 0xFFB08C8C, false);
    }
}