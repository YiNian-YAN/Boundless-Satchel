# Infinite Inventory（无限背包）

Minecraft 1.20.1 Forge 模组：分页式无限背包 + 全局无限堆叠。

| Minecraft | 加载器 | 模组版本 |
| :---: | :---: | :---: |
| 1.20.1 | Forge 47+ | 1.0.0 |

## 下载与安装

1. 安装 Minecraft 1.20.1 和 Forge 47.x（开发与测试环境为 Forge 47.4.20）。
2. 前往 [Releases](../../releases/latest) 下载 `infiniteinventory-1.0.0-Forge-1.20.1.jar`，放入游戏目录的 `mods` 文件夹。
3. 启动游戏，进入世界后按 **K** 打开无限背包。联机时客户端和服务端都需要安装。

## 功能

- **分页式无限背包**：每页 54 格，翻到最后一页后继续点「下一页」会自动新建空白页，页数无上限。
- **全局无限堆叠**：玩家普通背包、箱子、大箱子、漏斗、熔炉以及模组容器的堆叠上限统一提升至约 10.7 亿；不可堆叠物品和只能放 1 个的特殊槽位保持原限制。自带超堆叠存档（BigCount）与网络同步。
- **搜索与分类**：按物品名称或 ID 搜索；分类包含方块、工具/武器、装备、食物、药水、其他。
- **整理全部**：一键跨页排序合并，同类且 NBT 相同的可堆叠物品合并到一格。
- **垃圾桶与快捷销毁**：把物品放进垃圾桶即可销毁，也可以在物品上按 Delete 或 Shift+右键 快速销毁。
- **拾取去向随时切换**：在「直接进入无限背包」和「普通背包优先，放不下再进入无限背包」之间切换；该设置按玩家存档单独保存，局内随时可改。

## 操作

| 操作 | 默认按键 |
| :--- | :--- |
| 打开 / 关闭无限背包 | K |
| 切换掉落物拾取去向 | M |
| 普通背包 ↔ 无限背包快速转移 | Shift + 左键 |
| 快捷销毁物品 | Delete 或 Shift + 右键 |
| 翻页 | 界面内的 首页 / 上一页 / 下一页 / 末页 按钮 |

所有按键都可在「选项 → 控制 → 按键绑定 → 无限背包」中修改。

## 配置

`config/infiniteinventory-common.toml` 中的 `pickupDestination` 仅作为新玩家的默认拾取去向；玩家在局内切换后，以各自的存档设置为准。

## 版本支持

- Minecraft 1.20.1 + Forge 47.x
- Fabric、NeoForge 及其他 Minecraft 版本暂未适配。

---

## English

**Infinite Inventory** is a Minecraft 1.20.1 Forge mod that adds a paginated, effectively unlimited backpack and global infinite item stacking.

- **Paginated infinite backpack**: 54 slots per page, unlimited pages.
- **Global infinite stacking**: item stacks up to ~1.07 billion in the player inventory, chests, hoppers, furnaces and modded containers.
- **Search, category filter, sort all, trash and quick destroy**.
- **Pickup destination toggle**: loot goes straight to the infinite backpack, or fills the normal inventory first.

Press **K** to open the backpack, **M** to toggle pickup destination, **Shift + Left Click** to transfer items, **Delete** / **Shift + Right Click** to destroy items.

Download the latest jar from [Releases](../../releases/latest) and put it in your `mods` folder. Requires Minecraft 1.20.1 and Forge 47+. 
