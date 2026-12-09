# Deeper And Darker Legacy

Deeper and Darker 的 Minecraft 1.12.2 / Forge 移植，以 Farmer's Future Delight 和 Sculk Core 为必需前置。
版本号为 `1.0.0`，模组 ID 保留为 `deeperdarker`。

当前为主体移植测试版。注册、地形、结构、主要实体和交互已有实现及自动化检查；
这些检查不等同于整合包内的完整游玩验收，尤其不能代替动画、光影和战斗的目视检查。

## 前置与共同维度

地下的 DAD 群系使用上游 Otherside 密度图，按原始高度平移，不使用 Core 的通用大型洞穴代替。
`sculk_core.cfg` 中的 `world.largeUndergroundCaverns` 默认关闭；该选项仅影响没有自带噪声的区域。
FFD 的繁茂洞穴、溶洞、深暗之域不导入幽匿之域，FFD 仍提供底层 API 和立体群系存储。
此配置需要重启，且仅影响新生成区块。Core 与 DADL 必须同时更新，版本号仍为 1.0.0。

地下群系由 Core 按独立群系等权分配；DADL 单装时八个地下群系各有 1/8 的理论概率。
同装 ASL 时，其地下群系参与同一分配，噪声只在附属区域边界做平滑衔接。
Darklands 恢复上游的空气替换规则，Core 仍保留最底部封底。
树木、晶锥等按跨区块计划写入，植被按源配置的放置过滤器和生成步骤处理。
地下建筑寻找可支撑的位置，最多补齐 12 格地基；无法支撑或超出地下高度范围的候选不生成。
原版矿井、要塞等结构在幽匿之域始终禁用，与大洞穴设置无关。
这些地形修改仅作用于新生成区块，旧区块中的薄壳和边界不会被自动重建。

- Forge 1.12.2，14.23.5.2859 或更新版本。
- Farmer's Future Delight 1.7.2+；开发验证使用 1.7.3。
- **本次更新后的** Sculk Core 1.0.0（包含 `SculkPortalActivators` 和 `SculkCavernNoise` API）。
- Sculk Core 的 MixinBooter 前置。ASL 可选，同装时还需要 ASL 自身的前置。

DADL 不注册独立的 Otherside 维度，而是向 Core 的 `sculk_world` 注册地下群系及生成内容。
高度模式由 `config/sculk_core.cfg` 中 `world.legacyHeightMode` 统一控制。

| 安装组合 | 地表 | 地下 | 顶部封层 |
| --- | --- | --- | --- |
| 仅提供地下群系的附属，例如 DADL | 原版 Void 群系，封层以上为空气 | 附属地下内容 | 兼容高度模式 Y=128；现代高度模式 Y=65，连续单层基岩 |
| 同时安装 ASL 等提供地表群系的附属 | 各附属共享地表群系选择器 | 各附属共享地下群系选择器 | 不增加地下独装封层 |

兼容高度模式为 0..255，现代高度模式为 -64..319；地表/地下群系的分界为 Y=129 / Y=65。
分界不是海洋填充高度。地下独装的传送门出口在基岩封层下方。
地下群系表层和植被只生成至兼容高度 Y=110（现代高度 Y=46）。同装地表附属时，
上方保留其地表方块；地下独装时仍保留顶部岩体与基岩封层。此修改仅影响新生成区块。
这些生成规则作用于新区块，不重写旧区块。

Core 是传送门方块的唯一注册者。DADL 注册 `heart_of_the_deep` 和
`otherside_fire_striker` 两种激活物品；新版 ASL 的激活物品也使用同一接口。
激活成功才消耗物品或耐久，创造模式免费，已完整激活的门不重复收费。
ASL 的旧传送门注册名会映射到 Core 方块。

## 内容与范围

上游基线为本地 DeeperAndDarker 的 `fabric-1.20.x-2.0.0s` 分支，Minecraft 1.20.1 / D&D 2.0.0，
提交 `4a7ed88290f02dec11a98867b1f1ef7ef7924e1e`。清单见
[`porting/source-inventory.json`](porting/source-inventory.json)。

- 215 个源方块定义、308 个最终注册物品、26 种实体注册以及 8 个地下群系。
- 地下密度、表层材料、洞穴植被和结构接入 Core；结构方块、容器数据和实体在区块发布前安装。
- 合成、烧炼及特殊 NBT 配方；切石、熔炼炉及锻造配方接入 FFD 工作站 API。
- 实体 AI、Boss 阶段、模型网格和关键帧的 1.12.2 实现。
- 琥珀内容保存/释放、精准采集，亡者箱取回自然消失的物品，幽匿浆果种植及间歇泉弹射。
- 暗黑喷泉的喷发、遮挡检测、伤害击退、存档/客户端同步和双层光束渲染；光束扫描遵守实际维度高度，不加载邻区块。
- 五种灵魂火独立于普通火焰，放置后不会伤害或点燃实体，失去支撑时返还灵魂物品；幽匿灯按上游默认常亮。
- 幽匿火把的落地/挂墙放置与掉落、矿石经验及红石矿明暗状态、幽匿块茎的支撑检测与积雪外观。
- 保留上游资源和翻译，转换为 1.12.2 模型与语言文件格式。

相似物品不自动合并，留给整合包作者决定。
Create / Farmer's Delight 的可选配方保存在 `LegacyRecipes.DEFERRED`，不加载对应机器配方。
被 FFD 配置关闭或缺少原料的配方也会保留记录；熔炼炉禁用时对应烧炼退回原版熔炉。
部分特殊方块仍使用通用方块状态实现；完整的上游行为逐项对照、进度触发及跨模组可选联动仍需后续完善。

## 构建

使用 JDK 25 运行 Gradle；输出为 Java 8 字节码。先在独立的 Sculk-Core 仓库构建新版 Core，再执行：

```powershell
.\gradlew.bat build '-PffdJar=D:/path/to/farmers-future-delight-1.7.3.jar'
```

默认读取同级 `../Sculk-Core/build/libs/sculk_core-1.0.0.jar`，也可通过
`-PsculkCoreJar=D:/path/to/sculk_core-1.0.0.jar` 指定。
游戏使用 `build/libs/deeper_and_darker_legacy-1.0.0.jar`；不要使用 `-dev` 或 `-sources` 包。

## 验证

```powershell
# 真实开发服务端：现代高度、DADL 独装
.\gradlew.bat runServer -PportSmoke '-PffdJar=D:/path/to/ffd.jar'
# 0..255 高度
.\gradlew.bat runServer -PportSmoke -PlegacyHeightMode=true '-PffdJar=D:/path/to/ffd.jar'
# 与新版 ASL 同装；去掉 legacyHeightMode 可验证现代高度
.\gradlew.bat runServer -PportSmoke -PlegacyHeightMode=true '-PaslJar=D:/path/to/sculks_of_arda-1.0.0.jar' '-PffdJar=D:/path/to/ffd.jar'
# 开发客户端：模型烘焙、纹理引用、实体渲染器注册
.\gradlew.bat runClient -PportClient '-PffdJar=D:/path/to/ffd.jar'
```

测试位于 `src/testPort` / `src/testClient`，不打入发布 JAR。
服务端检查注册和存档、方块元数据、基岩封层及上部虚空、共享传送门、结构/容器/Boss 和关键物品交互。
客户端检查缺失模型与纹理，并实际调用喷泉光束渲染器检查 OpenGL 错误及渲染状态恢复；不宣称覆盖整合包实际战斗或光影效果。
测试报告位于 `build/integration/<场景>/report.json`。
测试服务器只监听本机，使用 `build/integration` 下的临时存档；运行前须接受 Minecraft EULA。

## 上游资源与许可

[`NOTICE.md`](NOTICE.md)、[`AUTHORS`](AUTHORS) 和 [`LICENSE`](LICENSE) 保留原作者信息及 AGPL-3.0。
FFD、Sculk Core 和 Minecraft 的代码/资源均不打包进本模组。
`scripts/import_upstream.py`、`convert_resources.py`、`convert_models.py` 是可复现的导入/转换脚本，
应纳入源码管理；`build`、`run`、`tool(s)`、日志和性能转储已忽略。
