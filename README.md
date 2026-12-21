# LH Weapon Strengthen

模组 ID 为 `lhweaponstrengthen`。可独立开发和运行。包含强化台、重锤、强化和质变、粉末、异常、属性及附加效果、描边兼容、粒子和技能按键。无需安装 LH Miracle Road、Curios 或 Epic Fight。

## 本地开发

Minecraft 1.20.1，Forge 47.2.20，JDK 17。两个 Git 仓库在同一目录下，分支均为 `1.20.1`。升级时在两边分别创建对应版本的分支，切回旧版也要分别切换。

在本仓库根目录用 PowerShell 执行。开发运行与配置保存在当前项目的 `run` 中。

```powershell
.\gradlew.bat runClient
.\gradlew.bat runGameTestServer
.\gradlew.bat build
```

GameTest 使用默认配置。发布包在各自的 `build/libs`。先用新存档和新配置测试，旧版的物品、方块、属性等有部分已经换了命名空间，尚未提供旧存档迁移。请勿与原来的单体版同时安装。

## 配置入口

管理员执行 `/lh_weapon_strengthen config` 打开模组选择页。前置使用 `config/lhweaponstrengthen/` 和同名前缀的 common、client TOML。强化配置在 `normal_strengthen`，武器识别在 `strengthen/weapon_types.json`。默认模板位于 `src/main/resources/defaults/lhweaponstrengthen/`。

## 子模组接入

在子模组 mods.toml 声明双端必需依赖，并在前置之后加载。开发环境可参考同级 lh_miracle_road 的 settings.gradle 和 build.gradle。入口类位于 `dev.lhkongyu.lhweaponstrengthen.api`，注册在两端共同的模组构造阶段执行。

- `SkillRegistry.register(itemId, handler)` 按物品 ResourceLocation 绑定 WeaponSkillItem。也可以直接让物品实现该接口。canUseSkill 在两端校验，useSkill 由服务端执行。旧的技能按键 ID 保留，默认右键。
- `ConfigModules.register(MODID, "My Mod", MyEditorService::open)` 注册配置页。open 接收 ServerPlayer。选择器检查权限等级 2。子模组负责打开自己的编辑器、同步数据和再次检查写入权限。请使用独立的网络通道和配置目录。
- `PodiumApi.register(materialId, process)` 注册扩展材料。Process.validate 校验装备和锤子，cost 返回基础费用，hint 提供提示，roll 在服务端取出时处理装备副本。返回空栈可中止结算。canClean 和 clean 用于砥石清除扩展数据。内置材料请使用原生流程。
- `PodiumApi.registerCurrency(provider)` 替换强化台货币。默认每 1000 费用折算 1 级经验，正数向上取整。仅允许一个替代实现。price 计算显示与校验价格，pay 接收原始费用并在服务端扣款。
- 在客户端主线程调用 `dev.lhkongyu.lhweaponstrengthen.abnormal.PlayerAbnormalHud.show("mymod.notice.legendary")`。对应 lang 文件中有键就翻译，否则直接显示传入文字。也支持 Component 和带参数的翻译。服务端请通过自己的客户端数据包触发。
