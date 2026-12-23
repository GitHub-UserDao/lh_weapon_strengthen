## 配置入口

管理员执行 `/lh_weapon_strengthen config` 打开模组选择页。前置使用 `config/lhweaponstrengthen/` 和同名前缀的 common、client TOML。强化配置在 `normal_strengthen`，武器识别在 `strengthen/weapon_types.json`。默认模板位于 `src/main/resources/defaults/lhweaponstrengthen/`。

## 子模组接入

在子模组 mods.toml 声明双端必需依赖，并在前置之后加载。开发环境可参考同级 lh_miracle_road 的 settings.gradle 和 build.gradle。入口类位于 `dev.lhkongyu.lhweaponstrengthen.api`，注册在两端共同的模组构造阶段执行。

- `SkillRegistry.register(itemId, handler)` 按物品 ResourceLocation 绑定 WeaponSkillItem。也可以直接让物品实现该接口。canUseSkill 在两端校验，useSkill 由服务端执行。旧的技能按键 ID 保留，默认右键。
- `ConfigModules.register(MODID, "My Mod", MyEditorService::open)` 注册配置页。open 接收 ServerPlayer。选择器检查权限等级 2。子模组负责打开自己的编辑器、同步数据和再次检查写入权限。请使用独立的网络通道和配置目录。
- `PodiumApi.register(materialId, process)` 注册扩展材料。Process.validate 校验装备和锤子，cost 返回基础费用，hint 提供提示，roll 在服务端取出时处理装备副本。返回空栈可中止结算。canClean 和 clean 用于砥石清除扩展数据。内置材料请使用原生流程。
- `PodiumApi.registerCurrency(provider)` 替换强化台货币。普通强化的经验等级由 normal_strengthen/experience_costs.json 逐级设置，默认每 500 灵魂向上取整为 1 级。质变消耗 10 级，砥石清除消耗 5 级，其他操作沿用每 1000 费用折算 1 级。关闭基础设置中的 auto_switch_souls 可始终使用经验等级，灵魂伤害和攻击奖励不受此开关影响。仅允许一个替代实现。price 计算显示与校验价格，pay 接收原始费用并在服务端扣款。
- 在客户端主线程调用 `dev.lhkongyu.lhweaponstrengthen.abnormal.PlayerAbnormalHud.show("mymod.notice.legendary")`。对应 lang 文件中有键就翻译，否则直接显示传入文字。也支持 Component 和带参数的翻译。服务端请通过自己的客户端数据包触发。
