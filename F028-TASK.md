# F028 · 地窖 0°C 保鲜档位倒退修复任务（tfcr-fixes 1.7.18）

本文件是外部执行者（Kimi）已用 `javap` 核实过的字节码证据和边界要求。请用 `javap` 自行复核关键签名后再写代码。交付代码版本号为 **1.7.18**（当前 `gradle.properties` 是 `1.7.17`）。本任务**不改 HardCore 的 JAR 本体**，全部修复放在本仓库 `tfcr-fixes` 的 Mixin 中。

## 1. 已核实的根因（javap 于包内 HardCore 修正 JAR）

被修模组 JAR（只读，禁止改动/覆盖）：
`E:/TFCR2 1.1/.minecraft/versions/tfcr211/mods/firmalifehardcore-neoforge-0.3.4-beta-tfc4.2.16-fix.jar`

配置 `config/firmalifehardcore-server.toml` 的注释写明设计意图：
- `tier1 = 16.0`（`≤ this = SHELVED`）
- `tier2 = 8.0`（`≤ this = SHELVED_2`）
- `tier3 = 0.0`（`≤ this = SHELVED_3`）

`FirmaLifeHardCoreConfig$ServerConfig` 中字段名为 `tier1Temperature` / `tier2Temperature` / `tier3Temperature`（`ModConfigSpec$DoubleValue`）。

`com.yukimods.firmalifehardcore.util.CellarInventoryHelper`：
- `static int tierFromTemperature(float)`（包私有 static）：
  `t <= tier3Temperature` → 返回 `3`；否则 `t <= tier2Temperature` → `2`；否则 `t <= tier1Temperature` → `1`；否则 `0`。
- `public static net.minecraft.core.Holder traitForTier(int)`（描述符 `(I)Lnet/minecraft/core/Holder;`）当前 `lookupswitch`：
  - `case 2` → `FLFoodTraits.SHELVED_3`
  - `case 1` → `FLFoodTraits.SHELVED_2`
  - `default` → `FLFoodTraits.SHELVED`（**`3` 也掉进了这里**）
- `CellarTracker.broadcastToContainers` 计算 `tier = tierFromTemperature(effectiveTemp)`，`boolean valid = space.valid && tier > 0`，然后对 `cellarReceiverPositions` 调 `ClimateReceiver.setValid(level, pos, valid, tier, type)`。因此**硬件方块拿到的档位就是 1/2/3**（>16°C 时 `valid=false`）。
- `CellarInventoryHelper` 里还有 `ALL_SHELVED`（`Set<Holder<FoodTrait>>`）、`clearCellarTraits(ItemStack)`（遍历 `ALL_SHELVED` 调 `FoodCapability.removeTrait`）、`normalizeTraits(ItemStack, Holder<FoodTrait>)` 等方法，请用 javap 读完整实现以理解特质切换/互斥清理流程。

三处消费端当前 `switch` 映射（与配置注释错位一档）：
1. `CellarInventoryHelper.traitForTier(int)`：`1 → SHELVED_2`、`2 → SHELVED_3`、`default(含3) → SHELVED`。
2. `com.yukimods.firmalifehardcore.mixin.FoodShelfBlockEntityMixin`（目标 `com.eerussianguy.firmalife.common.blockentities.FoodShelfBlockEntity`）的私有 handler `onGetFoodTrait(CallbackInfoReturnable)`：先判 `isClimateValid()` 否则原样返回；再按字段 `firmalifehardcore$cellarTier` 做 `1 → SHELVED_2`、`2 → SHELVED_3`、`default → SHELVED`。该类实现了 `com.yukimods.firmalifehardcore.util.CellarTierAccessor`（含 `int firmalifehardcore$getCellarTier()`），字段 `protected int firmalifehardcore$cellarTier`。
3. `com.yukimods.firmalifehardcore.mixin.HangerBlockEntityMixin`（目标 `com.eerussianguy.firmalife.common.blockentities.HangerBlockEntity`）的 `onGetFoodTrait(CallbackInfoReturnable)`：通过 `((CellarTierAccessor)this).firmalifehardcore$getCellarTier()` 取档位，`1 → HUNG_2`、`2 → HUNG_3`、`default → HUNG`。该类同样实现 `CellarTierAccessor`。
- `LargeVesselBlockEntityMixin.applyCellarTraitOnSeal` 在 `firmalifehardcore$climateValid` 为真时调 `CellarInventoryHelper.traitForTier(firmalifehardcore$cellarTier)` —— 修好 `traitForTier` 会自动修好大缸路径。

Firmalife `FLFoodTraits` 的 `decay_modifier`（越小越慢腐）已核实：
- `SHELVED = 0.40`、`SHELVED_2 = 0.35`、`SHELVED_3 = 0.25`
- `HUNG = 0.35`、`HUNG_2 = 0.30`、`HUNG_3 = 0.25`

## 2. 目标行为

在 `tierFromTemperature` 语义不变的前提下，让 `tier=1/2/3` 与配置注释严格对齐：
- `tier=1`（≤16°C）→ `SHELVED`（食品架/容器）/ `HUNG`（挂架）
- `tier=2`（≤8°C）→ `SHELVED_2` / `HUNG_2`
- `tier=3`（≤0°C）→ `SHELVED_3` / `HUNG_3`
- 非法/0 档保持原有兜底行为（FoodShelf/Hanger 在 `!isClimateValid()` 时不强行覆盖；`traitForTier` 默认分支仍返回非空 `SHELVED`/`Holder` 以免破坏返回非空调用方——但请顺便检查 `CellarInventoryHelper.getCellarTrait` 的所有调用方，确认 `tier=0` 不会绕过 `tier>0` 检查误给 `SHELVED`，如有则在报告中写明并按最小风险修正）。

## 3. 实现与工程要求

1. 所有新 Mixin 放在 `com.tfcr.tfcrfixes.mixin` 包下（`src/main/java/com/tfcr/tfcrfixes/mixin/`），`remap = false`（HardCore/Firmalife 类与 `FLFoodTraits` 字段均非混淆名），登记到 `src/main/resources/tfcr_fixes.mixins.json` 合适位置。注意 `mixins.json` 的 `defaultRequire: 1`：任何目标方法/字段名写错都会导致启动直接 `InjectionError`，所以必须用 javap 精确核实**合并后目标类上的真实方法名与描述符**。
2. **不要直接把另一个 Mixin 的 handler 方法名当成最稳妥注入点而不验证**。请先用 `javap -v` 读 HardCore 两个 `*Mixin` 类里 `onGetFoodTrait` 上的 `@Inject(method=..., at=...)` 看它原本 hook 的是 Firmalife 的哪个真实方法（以及 HardCore 是否还有其它 mixin 改 `getFoodTrait`/`updatePreservation`）。更稳的做法通常是直接注入到目标方块实体类的真实方法返回值处（注意与 HardCore 注入的先后顺序/`priority` 或 MixinExtras 可用性，并在结果里证明运行顺序正确），或经 `javap` 确认 handler 方法合并进目标类后的确切名称再注入。读取档位优先用接口转换 `((CellarTierAccessor)(Object)this).firmalifehardcore$getCellarTier()`（HardCore 自己的 mixin 也这么写，目标类合并后必实现该接口）而非 `@Shadow` 字段。
3. **重点检查旧特质残留与互斥**：切换温度档位（如 −1°C → 1°C → 10°C）时，旧 trait（如 `SHELVED_3`）必须被移除、只保留当前档位对应的一个保鲜 trait，不能三个 `SHELVED*` 同时挂在一份食物上。请 javap 检查 Firmalife `FoodShelfBlockEntity` / `HangerBlockEntity` 的 `updatePreservation`、`getPossibleTraits` 以及 HardCore 的 `normalizeTraits`/`clearCellarTraits`/`CellarEventHandler` 逻辑；如果原版/HardCore 的清理集合只包含部分特质，需在你的 Mixin 中一并处理移除或调用 `CellarInventoryHelper` 的清理方法。`LargeVessel` 路径若也会残留旧 `SHELVED*` 特质请一并核查说明。
4. `gradle.properties` 的 `mod_version` 改为 `1.7.18`；`build.gradle` 已由外部加好 `compileOnly files("libs/firmalifehardcore-neoforge-0.3.4-beta-tfc4.2.16-fix.jar")`（`libs/` 下有该 JAR 与 Firmalife 3.0.16 JAR，均 gitignored，不要提交任何 `.jar` 或 `build/`）。已有 1.7.17 的 `JeilegacyTransferCleanupGuardMixin` 必须原样保留。
5. `build.gradle` 里如需其它 compileOnly 引用目标类而不存在类，可补充本地 `libs/` JAR 引用（不要提交 JAR）。尽量不在 Mixin 字段/签名中硬引用客户端专属类以免服务端加载问题（这两个方块实体双端都有）。

## 4. 验证要求（必须真实执行，不许只写静态推断）

1. 编译：`jar` 任务离线构建成功，产出 `build/libs/tfcr-fixes-1.7.18.jar`。核对 JAR 内 `mixins.json` 包含新 Mixin 类文件，`neoforge.mods.toml` 版本为 `1.7.18`。
2. **隔离 JVM / Mixin 转换验证**：仿照主仓库 `docs/astra/2026-12-24-static-snow/RESULT-MEMORY-NOT-ROTTEN.md` 第 1 节用过的隔离 JVM 方法（该报告在 `E:/KimiData/kimi/tasks/2026-12-23/22-45-38-2921d7b7/repo/docs/astra/2026-12-24-static-snow/RESULT-MEMORY-NOT-ROTTEN.md`，可读取参考），或直接写一个不依赖整包的小测试：用 Mixin 或等效转换加载合并后的目标类，断言 `traitForTier(1/2/3)` 返回的 Holder 分别对应 `SHELVED`/`SHELVED_2`/`SHELVED_3`，食品架和挂架 `onGetFoodTrait`（或真实目标方法）在 tier `1/2/3` 分别返回 `SHELVED/HUNG`、`SHELVED_2/HUNG_2`、`SHELVED_3/HUNG_3`，并且 `isClimateValid=false` 不被误改。若隔离 JVM 运行 Mixin 太重，可在沙盒真实客户端里通过临时代码/指令触发并在日志打印断言结果（测完删除临时测试脚本，不要把临时测试脚本留在沙盒或仓库里）。明确写出用了哪种方式、断言输出是什么。
3. **沙盒整包启动验证**（隔离沙盒，绝不动正式实例 `tfcr211`）：
   - 沙盒目录 `E:/TFCR2 1.1/KIMI/sandbox1` 已备好（含动物车替代模组、蜂箱温室、玩家 `tfcnotrottenfix` 等，当前 mods 里是 `tfcr-fixes-1.7.17.jar`）。测试时把沙盒 `mods/` 里旧 `tfcr-fixes-*.jar` 换成你构建出的 `tfcr-fixes-1.7.18.jar`，测完保持 1.7.18 在里面即可（不用换回 1.7.17）。
   - 保持沙盒 `config/voxy-config.json` 为 `enabled: false`（避免小堆内存触发 Voxy 几何缓冲 OOM）。
   - 启动命令（在 `E:/KimiData/kimi/tasks/2026-12-23/22-45-38-2921d7b7` 下运行；也可直接 `python -u build_mc_launch.py ...` 传完整路径）：
     `python -u build_mc_launch.py --game-dir "E:/TFCR2 1.1/KIMI/sandbox1" --mode client --quickplay sandboxworld --run-seconds 175 --settle-seconds 30 --xmx 4G`
     单次 bash 工具超时上限 240 秒，此命令正常总耗时约 155~195 秒，`timeout_seconds` 传 **240**（不要更小）。若前台担心超时可用 `run-seconds 160 --settle-seconds 25` 但必须确保进世界且覆盖你的测试触发点。
   - 通过标准：日志出现 `AstraTester joined the game`、正常 `Stopping server`、launcher 末尾 `Closed cleanly, final poll rc= 0`（或干净退出码 0）；0 新增崩溃报告（`crash-reports` 里原有那份 `crash-2026-12-24_17.35.17-client.txt` 是旧文件，不算新增）；`kubejs/logs` 或 `logs/kubejs/server.log`、`client.log` 无新 `[ERROR]`；`debug.log`/`latest.log` 中无 `tfcr_fixes` 相关 `MixinApplyError` / `InjectionError` / `InvalidMixinException`；你的新 Mixin 目标全部成功应用。

## 5. Git 交付规则

- 当前 worktree 已在分支 `astra/f028-cellar-1.7.18-20261224`。只在此分支 commit 和 push，**绝不 checkout/switch/merge/push `main`，绝不 force-push，不修改 git remote**。
- push 命令（单独一行，**同一行命令里绝不能同时出现 `git push` 和 `main` 字样，否则被 runner 安全正则拦截**）：
  `git -c http.proxy=http://127.0.0.1:12000 push -u origin astra/f028-cellar-1.7.18-20261224`
- 完成后确认 `git status` 干净（除 gitignored 的 `libs/`、`build/`、`.gradle/`），并用单独一条不含 `push` 的命令 `git -c http.proxy=http://127.0.0.1:12000 ls-remote origin astra/f028-cellar-1.7.18-20261224` 核对远端 SHA 与本地 `HEAD` 一致。
- 把详细结果报告写到 worktree 根的 `RESULT-F028-1.7.18.md` 并一并提交推送（报告里写清实现方案、每个注入点与 priority/顺序依据、互斥/旧特质清理逻辑、编译与运行时断言/沙盒结果、commit SHA、仍待实机验证项）。
- 不要修改 `feedback-ledger.json`（由外部执行者合并后统一维护），不要动 `repo/` 主仓库工作树。
