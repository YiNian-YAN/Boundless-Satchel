# 无界行囊（Boundless Satchel）

Minecraft 1.20.1 Forge 模组：分页式无限背包 + 全局无限堆叠 + 内置 3×3 工作台，并适配 JEI 配方查询与一键转移材料。

> 模组展示名改为「无界行囊（Boundless Satchel）」，原名为 Infinite Inventory（无限背包）。内部 `modId` 仍保留 `infiniteinventory`，旧存档、配置和已有整合包可以直接升级。

| Minecraft | 加载器 | 模组版本 | 许可证 |
| :---: | :---: | :---: | :---: |
| 1.20.1 | Forge 47+ | 1.2.10 | GPL-3.0 |

## 下载与安装

1. 安装 Minecraft 1.20.1 和 Forge 47.x（开发与测试环境为 Forge 47.4.20）。
2. 前往 [Releases](../../releases/latest) 下载最新版 `Boundless Satchel` 的 Forge 1.20.1 模组 jar，放入游戏目录的 `mods` 文件夹。
3. 启动游戏，进入世界后按 **K** 打开无界行囊。联机时客户端和服务端都需要安装；JEI 配方材料转移需要客户端安装 JEI。

## 功能

- **分页式无限背包**：每页 54 格，翻到最后一页后继续点「下一页」会自动新建空白页，页数无上限。
- **全局无限堆叠**：玩家普通背包、箱子、大箱子、漏斗、熔炉以及模组容器的堆叠上限统一提升至约 10.7 亿；不可堆叠物品和只能放 1 个的特殊槽位保持原限制。自带超堆叠存档（BigCount）与网络同步。
- **内置 3×3 工作台**：无限背包界面左侧自带工作台和合成结果槽，可直接使用无限背包里的材料合成；关闭界面时合成格内的物品会退回无限背包，不会丢失。
- **可合成列表**：左侧列表同时统计普通背包与无限背包里的材料，缺少材料的配方不会显示为可合成。
- **配方只摆料，手动取成品**：点击左侧「可合成」列表中的配方，只会把材料摆进工作台，不会直接合成；点击结果槽才取出成品。Shift+左键点结果槽可一次合成尽可能多的份数。
- **JEI 适配**：在 JEI 查看配方时，点击配方旁的「+」可将材料一键摆进左侧工作台；缺少材料时不会显示可用的「+」；Shift+左键点「+」会一次摆入尽可能多份材料。
- **搜索与分类**：按物品名称或 ID 搜索；分类包含方块、工具/武器、装备、食物、药水、其他。
- **整理全部**：一键跨页排序合并，同类且 NBT 相同的可堆叠物品合并到一格。
- **垃圾桶与快捷销毁**：把物品放进垃圾桶即可销毁，也可以在物品上按 Delete 或 Shift+右键 快速销毁。
- **拾取去向随时切换**：默认「普通背包优先」（普通 36 格放满后才进入无限背包），也可切换为「直接进入无限背包」。选择按玩家存档保存，死亡后保持不变。
- **兼容「茉莉的随机效果 3.0」**：检测到 `random_lottery` 时，跳过它每个服务器 tick 对玩家背包的 64 堆叠截断与外置暂存逻辑，避免从无限背包取出超过 64 个物品后被拆成多组 64；未安装该模组时不生效。

## 操作

| 操作 | 默认按键 |
| :--- | :--- |
| 打开 / 关闭无限背包 | K |
| 切换掉落物拾取去向 | M |
| 普通背包 ↔ 无限背包快速转移 | Shift + 左键 |
| 左侧可合成配方：摆料 / 摆满 | 左键 / Shift + 左键 |
| 取出合成成品 / 批量合成 | 左键结果槽 / Shift + 左键结果槽 |
| JEI 配方一键摆料 / 摆满 | 「+」按钮 / Shift + 左键「+」 |
| 快捷销毁物品 | Delete 或 Shift + 右键 |
| 翻页 | 界面内的 首页 / 上一页 / 下一页 / 末页 按钮 |

所有按键都可在「选项 → 控制 → 按键绑定 → 无界行囊」中修改。

## 配置

`config/infiniteinventory-common.toml` 中的 `pickupDestination` 仅作为新玩家的初始拾取去向（默认 `PLAYER_INVENTORY`，即优先普通背包）；玩家在局内切换后以各自的存档设置为准，死亡后不会重置。

## 兼容性说明

- **JEI**：客户端安装 JEI 后，可在 JEI 配方界面查看配方并使用「+」将材料转移进无限背包内置工作台。
- **茉莉的随机效果（random_lottery）**：本模组会自动跳过它的玩家背包堆叠上限截断逻辑，其余随机效果不受影响。
- **MouseTweaks**：在无限背包界面内禁用滚轮批量移动物品，避免筛选视图下发生槽位错位。

## 版本支持

- Minecraft 1.20.1 + Forge 47.x
- Fabric、NeoForge 及其他 Minecraft 版本暂未适配。

## 从源码构建

需要 JDK 17：

```bash
git clone https://github.com/YiNian-YAN/InfiniteInventory.git
cd InfiniteInventory
./gradlew build        # Windows 使用 gradlew.bat build
```

构建产物位于 `build/libs/Boundless Satchel-<版本>-Forge-1.20.1.jar`。

## 开源许可

本项目基于 [GPL-3.0](LICENSE) 许可证开源。你可以自由查看、修改和分发源码；基于本项目的衍生作品同样需要以 GPL-3.0 许可证开源。

---

## English

**Boundless Satchel**（无界行囊，formerly Infinite Inventory）is a Minecraft 1.20.1 Forge mod that adds a paginated, effectively unlimited backpack, global infinite item stacking and a built-in 3×3 crafting grid, with JEI recipe support. The internal mod ID remains `infiniteinventory` for save and config compatibility.

- **Paginated infinite backpack**: 54 slots per page, unlimited pages.
- **Global infinite stacking**: item stacks up to ~1.07 billion in the player inventory, chests, hoppers, furnaces and modded containers.
- **Built-in 3×3 crafting grid**: craft directly from materials stored in the infinite backpack. Items left in the grid are returned to the infinite backpack when the screen closes.
- **Craftable recipe list**: counts materials from both the normal inventory and the infinite backpack; missing recipes are not shown as craftable.
- **Place ingredients first**: clicking a recipe only places ingredients in the grid; take the result manually from the output slot. Shift + Left Click the result to craft as many as possible.
- **JEI integration**: use the `+` button next to a JEI recipe to move its ingredients into the built-in crafting grid; missing materials hide the transfer button; Shift + Left Click `+` moves as many sets as possible.
- **Search, category filter, sort all, trash and quick destroy**.
- **Pickup destination toggle**: by default the normal inventory fills up first, then items overflow into the infinite backpack; it can be switched to send loot straight into the infinite backpack. The choice is saved per player and persists after death.
- **Molly's Random Effects (`random_lottery`) compatibility**: skips its per-tick 64-stack cap and overstack stash logic so stacks taken from the infinite backpack are not split into 64-sized stacks.

Press **K** to open the backpack, **M** to toggle pickup destination, **Shift + Left Click** to transfer items, **Delete** / **Shift + Right Click** to destroy items.

Download the latest jar from [Releases](../../releases/latest) and put it in your `mods` folder. Requires Minecraft 1.20.1 and Forge 47+.

Build from source with JDK 17: `./gradlew build`.

This project is open source under the [GPL-3.0](LICENSE) license.