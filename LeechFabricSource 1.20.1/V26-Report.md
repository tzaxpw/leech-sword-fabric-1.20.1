# Leech Sword V26｜重构与回归报告

Minecraft Java 1.20.1 · Fabric Loader 0.19.2 · Fabric API 0.92.8+1.20.1 · 2026-12-14

**基准**：本次提供的 LeechFabricSource 1.20.1(9).rar 中的 src 与构建配置。版本标识 1.0.0+v26；物品仍为 leech:leech。正式 JAR 已在临时 GameTest 世界运行。未用真人客户端进服，未修改用户存档。

## 1. 行为与生命值

**背包有剑即生效**，沿用玩家物品栏扫描范围，包含副手；不检查私人仓库、容器内的剑。主手要求仍用于距离、空中跳跃、蜘蛛网速破和打开仓库。多把不叠加。原包没有独立的命中吸血或自定义生命值提示文字，未新增这些行为。英文物品名称、按键、复活字幕、音效及冷却提示保持原样。

原有最大生命值 | 10 | 15 | 20 | 30 | 50 | 100 | 200
---|---:|---:|---:|---:|---:|---:|---:
实际测试结果（HP） | 40 | 40 | 40 | 60 | 100 | 200 | 400

- 服务端在玩家携带第一把剑时添加一个临时 MULTIPLY_TOTAL +1 修改器。原版先算基础和加法，再算基础倍率、总倍率；Leech 的 ×2 与其他总倍率相乘。没有从已加成的血量反推，也不遍历来源。吸收盾不在最大生命属性里。
- 单个倍率无法保证低于 20 时补到 40，特别是外部倍率为零时。HealthFloorMixin 只在原生属性重新计算时、最终 clamp 之前，对带专属倍率的最大生命值补足下限。原版或模组设定的上限仍然有效。服务器负责增删，客户端只按同步来的属性计算显示。
- 沿用 UUID 8f6c8c4a-0b7d-4e6b-9f11-9a6d2c4e1f77。旧版同 ID 加法项会被替换。最后一把离开物品栏时只移除本剑项；若当前 HP 超过新上限才向下截断。读档仅恢复原版在物品栏加载前过早截掉的已保存 HP。
- 右键恢复 max(1, 最终上限 × 2.5%)；真伤 max(6, 攻击者最终上限 × 15%, 目标最终上限 ÷ 40)；复活恢复至最终上限。仍为先普通命中，再缓慢 II 120 tick，再按存活和复活保护判断追加伤害，保留原伤害来源和受击间隔记账。格挡全向减伤 65%。
- 复活共享冷却 3600 在线 tick，保护 100 tick，按 20 TPS 为 180 秒和 5 秒；保护和冷却同时开始。保护只在本次玩家会话内有效，冷却持久化。倒计时优先于冷却，冷却只在主手持剑时显示。未改变原版图腾回退逻辑。

## 2. 规模与目录

统计仅含 src/main、src/client 下生产 Java。排除空行及行注释、块注释和 Javadoc；保留花括号。测试资料、Gradle、JSON、缓存、构建输出均不计。

指标 | 上传基准 | V26 | 变化
---|---:|---:|---:
Java 文件 | 32 | 28 | −4
非空非注释行（含包与导入） | 1179 | 1050 | −129（10.9%）
有效行（再去掉包与导入） | 902 | 787 | −115（12.7%）
登记的 Mixin（含条件分支） | 13 | 13 | 旧访问器换成下限注入

目录以 com/yuheng/leech 为根；平台代码由入口、网络和各自所属的适配文件承担。

位置 | 职责
---|---
main / core / LeechRules | 无 Minecraft 或 Fabric 引用。数值、恢复、真伤、空中加速和读秒换算
main / LeechMod、net / LeechPackets | 注册、单一服务端 tick、四个原有网络频道及服务端校验
main / item、handler | 原生工具属性和交互、战斗、生命、格挡、复活及玩家判定
main / storage | 54 格私人仓库、按 UUID 持久化的复活冷却
main / reach、两端 mixin / reach | 1.20.1 距离兼容模块及条件插件
client / client / LeechClient、client / mixin | N、G、跳跃输入、客户端预测、格挡模型和移动修正
main / resources | 模组元数据、两份有效的 Mixin 配置、物品模型、语言、伤害类型与标签
verification | 非生产测试源和 GameTest XML，不进入正式 JAR

## 3. 清理与合并

- 删除未注册的 LeechSword、LeechSwordClient、ExampleMixin、ExampleClientMixin、两份未引用的 leech-sword 示例 Mixin 配置及 assets/leech-sword/icon.png。保留真正引用的剑贴图、两套模型、镐和铲标签及四份伤害绕过标签。
- 移除 EntityAttributeInstanceAccessor、临时属性副本、持久修饰符集合读取和状态效果逐项匹配。稳定持剑时复用同一对象。仍每 tick 检查玩家物品栏，避免模组直接改槽位时漏检；命中、使用、复活、读档时也即时确认。
- 合并生命和冷却的在线玩家循环；空服直接返回。LeechPlayer 统一背包判定和双端竖直速度，原 LeechAirMovement 公式迁到核心。客户端继续校验迟到确认包，避免覆盖水平速度。
- 原 LeechDamageSources 与命中业务合为 LeechCombat；主手四项加法共用构造方法。不可破坏 NBT 已存在时跳过重复写入。仓库使用原版 Inventories 读写 Items/Slot，倒计时递减共用更新方法。
- 保留 leech_storage、Players、Items、Slot、ReviveCooldowns 和四个频道 air_jump、air_jump_applied、summon_sword、open_storage。保留原 N/G 键、无冷却连续空跳、九种净化、无横扫和耐久行为。未对每 tick 耗时做基准测试，行数变化不代表帧率变化。

## 4. Fabric API 变化

原工程编译和元数据要求整个 fabric-api；现在 Gradle 从同版本选取 9 个模块，通用依赖 8 个，客户端另需按键模块。普通用户直接保留完整 Fabric API 即可。没有将 API 或测试工具打入成品。Loader 构建版本不变，声明下限由 0.15.0 改成 0.16.10；只在 0.19.2 上验证。

模块 | 原因
---|---
fabric-api-base、fabric-lifecycle-events-v1 | 事件基础和双端 tick
fabric-entity-events-v1 | ALLOW_DAMAGE 保持原拦截顺序和 35% 重入处理
fabric-item-group-api-v1 | 战斗物品组及其访问权限
fabric-networking-api-v1 | 原有包格式、接收和发送
fabric-key-binding-api-v1 | 客户端按键必需；专服不加载，元数据用 recommends，手动裁剪客户端时不可省略
fabric-registry-sync-v0、fabric-resource-loader-v0 | 注册表和资源、数据包支持
fabric-transitive-access-wideners-v1 | 开放 1.20.1 模型谓词注册方法，改用原生 ModelPredicateProviderRegistry，去掉已弃用的 Fabric 模型注册包装及直接 object-builder 依赖

保留 Loader 提供的 MixinExtras。Reach Entity Attributes（REA）仍为可选项。Gradle 固定使用原包产物对应的 Loom 1.16.3，版本号由 gradle.properties 展开。Gradle 可能解析传递依赖，模块数指直接选择项。

## 5. 保留的注入与迁移重点

注入类 | 作用和迁移时要核对的入口
---|---
HealthFloorMixin | EntityAttributeInstance.computeValue → clamp 参数；原生倍率没有最终下限操作
ServerPlayerHealthLoadMixin | readCustomDataFromNbt 尾部，防止背包恢复晚于 HP
LivingEntityAccessor | lastDamageTaken 读写，保留真伤后的受击间隔
LivingEntityBlockingMixin | isBlocking 只排除正在使用的本剑，保留 BLOCK 姿势
LivingEntityReviveMixin | tryUseTotem 入口，死亡前优先复活且不消耗图腾
ServerPlayerReviveProtectionMixin | damage 入口，保护期拦截含虚空和 /kill 的伤害
CobwebBlockMixin | calcBlockBreakingDelta，只改主手本剑对蜘蛛网的进度为每 tick 0.5
ClientPlayerEntityMovementMixin | 两处 isUsingItem 改用可组合的 ModifyExpressionValue，替换独占 Redirect，保留姿势及冲刺条件
PlayerEntityAirMovementMixin | getOffGroundSpeed，仅本地有效空跳时校准水平速度
GameRendererReachMixin | 无 REA 时延长客户端方块射线及生存、创造实体选取
ServerBlockBreakingReachMixin | 无 REA 时修改服务端破坏距离平方阈值
ServerInteractionReachMixin | 无 REA 时调整实体与方块交互服务端校验
ReachEntityAttributesMixin | 有 REA 时只对其线性结果 +1；插件关闭前三项距离注入，避免平方距离重复加成

**移植顺序**：先改 gradle.properties、build.gradle、fabric.mod.json 和映射，再检查 LeechSwordItem、LeechToolMaterial、LeechInventoryHealthHandler 的物品组件、属性标识与运算。接着检查 LeechMod、LeechPackets、LeechClient 的事件、网络和模型注册，以及 LeechStorageState、LeechPersistentInventory 的物品序列化。最后逐项对照两份 mixins.json、LeechCombat、LeechReviveHandler 和伤害标签，回放测试。升级到支持原生交互距离属性的版本时，优先用两项主手 +1 属性替代整个 reach 包、四个距离注入、插件和 leech-reach.mixins.json 的登记；不要两套并用。

## 6. 验证结果与边界

项目 | 结果与证据
---|---
构建 | 28 个生产文件用 OpenJDK 21 编译到 Java 17 字节码；用 Yarn build.10 和 Tiny Remapper 的 Mixin 扩展生成 intermediary JAR。13 个登记类、JSON 和包完整性检查通过。Gradle 已解析 Loom 1.16.3，但本机限制 Unix 域套接字，Loom 在 CurrentPlatform 初始化时中止；没有声称 gradlew build 成功。建议本地用 JDK 21 运行 gradlew.bat clean build 复核。
干净原版启动阶段 | 原版 1.20.1 客户端、服务端文件经官方清单 SHA-1 校验。用 Loader 0.19.2、精简 API 模块及交付 JAR，分别在 preLaunch 加载目标类及引导注册表。两端各通过同一组 86 项断言。没有打开客户端游戏界面。
属性与 NBT | 7 个目标样例及零值、负值、小数、1024 上限；每组连续同步 100 次无重复属性写入。临时加法、持久基础倍率、总倍率和零倍率混合，外部项移除后重算，旧同 UUID 加法迁移通过。验证仓库第 54 格 37 个钻石读写、旧冷却 5900→3600、2210 保留及按 UUID 独立递减。
真实测试世界 | 完整 Fabric API + 独立 GameTest 模块，1 个组合 GameTest 通过并正常关服。测试角色是接受伤害的 FakePlayer 子类。核对背包/多把、吸收盾、生命提升 II（60→76→60）、52/60 HP 的 NBT 往返、20 轮取放无回血、移除时夹至 30 HP。右键从 30 回到 31.5，清除九种负面效果及摔落距离；格挡时 10 点 genericKill 伤害实扣 3.5。命中 400 HP 僵尸实扣 10 点额外真伤，缓慢 II 与受击间隔正确。kill() 复活满血后再 kill() 和虚空伤害未扣血。另测蜘蛛网进度、石头采速、空跳 Y 速度、线性及平方距离辅助函数。
计时模拟 | 实际复活处理器配模拟玩家、服务器、消息和存储，228 项断言通过。验证 0–99 tick 保护、100 tick 结束、5→1 秒提示去重、切换主手、无剑、共享冷却及离线暂停。未以真人等待完整 180 秒。
可选 REA | 另在从项目缓存重映射的客户端类上，以完整 API 和 REA 2.4.0 加载条件分支，通过同组启动探针。没有实测跨模组射程或玩家点击命中边界。

**未验证与风险**：没有加载用户原存档，没有真人联机或图形界面实测。仍需手测格挡姿势和全方向伤害来源、空跳水平手感和延迟、N/G 交互和跨维度仓库、死亡重生与重新连接、声音和 HUD。生命修改依赖标准最大生命属性；绕开属性直接改最终值、绕开 damage 直接写 HP、重写 computeValue 或射线流程的模组可能改变结果。原有格挡会再次调用 damage，其他监听器可能看到两次调用，故未改写原有事件顺序。距离兼容注入允许目标缺失，其他模组大幅重写时可能失效。没有对大型整合包作兼容保证。

**建议验收**：用存档副本确认原剑、原仓库及剩余冷却；再用生命提升与装备切换验证上限。跨维度并回登录，检查当前血量没有被截低。最后验证主手近战与采集各增加一格、复活倒计时、格挡冲刺和空中跳跃。

正式包 SHA-256：`f409386236573da85e2e1bf9acf2f8b4656ece0766e8db5e881d911a503cdecd`。
