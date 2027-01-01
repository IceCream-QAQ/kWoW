# 构建与验证范围

[项目首页](../README.md) · [NuGet 安装](nuget.md) · [开发指南](guide.md)

## 公开包验证

[`0.1.0-preview.2`](https://github.com/IceCream-QAQ/kWoW/tree/v0.1.0-preview.2) 对应提交 [`147bebf`](https://github.com/IceCream-QAQ/kWoW/commit/147bebf9e2e4bda12c67f7177995751424c20a2a)。[发布工作流](https://github.com/IceCream-QAQ/kWoW/actions/runs/53008685236)通过了 78 组 shadcn 和 102 组 Ant Design 的挂载与交互检查。发布后，C# 和 Kotlin 分别从空包缓存及空 HTTP 缓存开始，只使用 NuGet.org 还原。8 个公开包中的 10 个 DLL 与工作流产物逐字节一致。

| 验证项目 | 直接引用 | 结果 |
| --- | --- | --- |
| [C# 原生控件](nuget.md#c-使用原生控件) | `WowUI.Shadcn` | 可实例化 78 个控件。开关点击、派生类重写和可空委托通过。自动还原 `DotKt.Stdlib` 0.9.44，无需 DotKt 编译工具和 kWoW DSL。 |
| [C# 调用绑定](nuget.md#c-调用-kotlin-绑定) | `WowUI.Kotlin.Shadcn` | `ProgressScope.percent` 返回 `25`，示例输出 `25%`。 |
| [Kotlin 提醒设置](nuget.md#kotlin-桌面应用) | `WowUI.Kotlin.Hosting`、`WowUI.Kotlin.Shadcn` | 传递引入核心 DSL 和原生控件，无窗口运行三帧后正常退出。 |
| Kotlin 组件图鉴 | Hosting、Shadcn 绑定、AntDesign、Icons、Router、Localization | 还原全部 8 个包，shadcn 图鉴、浮层页及 Ant Design 日期页均通过无窗口检查。 |

复测公开包时请使用[独立项目示例](nuget.md)。`dotnet run --project tools/Build -- verify --nuget-org` 用于发布前验证，kWoW 的包来自本地构建，第三方依赖来自 NuGet.org。

## 实现边界

`View` 继承 [WowUI 的 DeclarativeComponent](https://github.com/joesdu/wow-ui/blob/c75cf9f8facfec4cf363bb0f5d126acf7ec26062/src/WowUI.Controls/DeclarativeUi.cs)。每个构建块收集原生描述对象，挂载后由 WowUI 的 `NodeArena`、响应式调度器、布局引擎和桌面会话管理。DSL、示例与检查程序用 Kotlin 编写。构建无需另行下载两个参考仓库。

- **版本**　WowUI 0.2.1 的 NuGet 元数据对应 [c75cf9f](https://github.com/joesdu/wow-ui/tree/c75cf9f8facfec4cf363bb0f5d126acf7ec26062)。[DotKt 0.9.44](https://github.com/tmyt/dotkt/releases/tag/v0.9.44) 的 SDK、工具链和运行时标准库都来自 NuGet.org。升级时需用同一版本重编 Kotlin 类库、示例和测试。
- **范围回调**　日期和时间范围控件通过 [RangeBinding.cs](../src/WowUI.Kotlin.AntDesign.Interop/RangeBinding.cs) 把原生回调中的 CLR 元组分成两个可空参数，避免依赖嵌套可空类型的投影方式。适配程序集随 Ant Design 包一起分发。
- **编译兼容**　实测 DotKt 0.9.44 的 `dll2klib` 处理 Sdcb.SimdCodecs.Abstractions 2.1.0 的 C# 14 扩展块时仍报 `malformed C# 14 static extension graph`。仅过滤 Abstractions 会导致其他编解码器无法解析 `IStreamingImageDecoder`。[构建目标](../src/WowUI.Kotlin/buildTransitive/WowUI.Kotlin.targets) 针对此版本组合跳过 `Sdcb.SimdCodecs.*` 的 Kotlin 元数据投影。Kotlin 代码无法直接导入这些编解码类型，CLR 编译引用和运行时 DLL 均保留。升级后需复测这条规则。
- **桌面根节点**　WowUI 0.2.1 在同步视口时会用窗口尺寸替换根节点内联样式。kWoW 宿主默认关闭 `StretchRootToWindow`，让根节点保留背景、间距等设置。应用可通过 `options { ... }` 显式覆盖。
- **扩展布局**　原生布局回调提供布局表和节点 ID，编辑接口还需要对应的 arena。宿主按窗口用弱表关联两者，支持同线程多窗口。原生宿主嵌入时见[开发指南](guide.md)。
- **工程配置**　[设计时目标](../scripts/DotKt.DesignTime.targets) 在 IDE 加载项目模型时跳过代码生成。还原后可运行 `dotnet msbuild src/WowUI.Kotlin/WowUI.Kotlin.csproj -getTargetResult:DotKtResolveFrontendClasspath` 检查前端类路径。首项为当前目标框架的 Kotlin 标准库。

## 升级到 WowUI 0.2.1

- **渲染器**　[上游 0.2.1](https://github.com/joesdu/wow-ui/blob/v0.2.1/CHANGELOG.md) 修复了 macOS 上 CoreText 在窄列测量中文时越界、缩放后字形错误和 Metal 截图读回的问题。kWoW 在所有桌面平台上默认注册 WowUI.Gpu，保留 `impeller()` 供应用选择。图鉴的中文控件标签恢复正常换行，网格测量会经过此前出错的代码路径。
- **浮层**　kWoW 为控件指定当前窗口的浮层管理器，由 [Ant Design](https://github.com/joesdu/wow-ui/blob/v0.2.1/src/WowUI.AntDesign/Components/Basic/AntComponentBase.cs#L230-L265) 在打开浮层时读取根节点尺寸。回归测试将窗口从 1184 × 824 放大到 1240 × 872，再打开右侧抽屉。抽屉右边缘和高度均与新窗口一致。
- **视口单位**　在同时使用动态样式的节点上，内联样式重算会把 `50vw` 解析为 0。kWoW 把依赖视口的宽高交给 `LayoutLength.FromCss`，在实际布局阶段求值。测试窗口由 480 调整为 600 逻辑像素后，面板宽度由 240 跟随变为 300。
- **首帧和焦点**　单窗口应用默认开启 `DeferShow`，等首帧提交后再显示窗口。多窗口启动保留原有顺序，用 `activateOnShow` 控制次窗口是否获得焦点。

## 复现

在项目根目录运行 `dotnet run --project tools/Build -- test` 做无窗口回归，或运行 `dotnet run --project tools/Build -- verify` 加上本地打包和隔离安装。首次还原只需要访问 NuGet.org。NuGet 工作流在 Ubuntu 上只运行无窗口检查，验证组件声明、挂载后的数据和交互状态，以及打包和隔离安装。指定版本、隔离输出目录和标签发布演练见 [NuGet 发布指南](releasing.md)。

在有图形桌面和 GPU 的机器上，使用 `dotnet run --project tools/Build -- verify --desktop` 同时检查真实窗口。完成 Release 构建后可以分别复测两种后端。

```sh
dotnet tests/bin/Release/net11.0/Tests.dll --desktop --renderer gpu
dotnet tests/bin/Release/net11.0/Tests.dll --desktop --renderer impeller
```

只想验证一个页面并保存图像时，可使用以下命令。

```sh
dotnet run --project tools/Build -- run catalog --smoke-test 4 --screenshot artifacts/light.bmp
dotnet run --project tools/Build -- run catalog --dark --smoke-test 4 --screenshot artifacts/dark.bmp
dotnet run --project tools/Build -- run catalog --route=/choices --smoke-test 4 --screenshot artifacts/choices.bmp
dotnet run --project tools/Build -- run catalog --route=/navigation --smoke-test 4 --screenshot artifacts/navigation.bmp
dotnet run --project tools/Build -- run shadcn --smoke-test 4 --screenshot artifacts/shadcn.bmp
dotnet run --project tools/Build -- run shadcn --route=/themes --dark --smoke-test 4 --screenshot artifacts/shadcn-themes.bmp
dotnet run --project tools/Build -- run shadcn --route=/components --smoke-test 4 --screenshot artifacts/shadcn-components.bmp
dotnet run --project tools/Build -- run shadcn --route=/components/tables --dark --smoke-test 4 --screenshot artifacts/shadcn-tables.bmp
```

以上命令使用 [WowUI 的渲染表面读取接口](https://github.com/joesdu/wow-ui/blob/v0.2.1/src/WowUI.Desktop/WowUIDesktopSession.cs#L883-L956)。后端须支持取帧，无窗口模式无法导出 BMP。请求截图会再渲染一帧，故指定 4 帧时本次实际显示了 5 帧。README 使用这些渲染帧转存的 PNG。

| 检查入口 | 覆盖范围 |
| --- | --- |
| [Checks.kt](../tests/Checks.kt) | 鼠标命中、键盘输入、回车提交、负数样式、原地更新、按稳定键保留行状态、分支删除 |
| [ComponentChecks.kt](../tests/ComponentChecks.kt) | 默认与命名插槽、原生节点、叠层布局、批量写入、动态重建、取消订阅、双窗口调度器 |
| [LayoutChecks.kt](../tests/LayoutChecks.kt) | 视口尺寸、扩展 CSS、字体继承、动态背景模糊、滚动范围和内容收缩后的偏移修正 |
| [DesktopGalleryChecks.kt](../tests/DesktopGalleryChecks.kt) | 可选原生 GPU 测试，检查实际启用的渲染器，在同一窗口逐页切换并核对挂载页面与绘制命令 |
| [CatalogChecks.kt](../tests/CatalogChecks.kt) | SVG 图层、Ant 输入和开关、样式绑定、语言切换、路由往返、图标筛选与翻页 |
| [ModuleChecks.kt](../tests/ModuleChecks.kt) | Ant 表单与进度联动、语言回退和复数、路由类型约束、查询参数、重定向和未找到页面 |
| [ShadcnGalleryChecks.kt](../tests/ShadcnGalleryChecks.kt) | 按 Vue 0.7.1 的 78 组名称检查原生类型、Kotlin 入口和实际挂载集合。逐页验证选择、校验、翻月、排序、筛选、浮层、文件和问卷。检查 Lucide 名称、向量路径、图标位置、点击命中和状态切换。桌面测试再遍历 10 页 |
| [ShadcnChecks.kt](../tests/ShadcnChecks.kt) | 8 种风格和 24 套配色的明暗组合、输入法、键盘与拖动、插槽卸载和主题切换时保留输入 |
| [ShadcnApiChecks.kt](../tests/ShadcnApiChecks.kt) | 精确导入与别名、属性和插槽优先级、父级拒绝更新、组件自管理状态、清空输入框、按值选择与跳过禁用项 |
| [ShadcnAdapterChecks.kt](../tests/ShadcnAdapterChecks.kt) | 混合单位约束和折叠、容器断点、消息定位、年份跳转、外部答题状态、校验失效、图表标记、菜单和通知更新 |
| [ShadcnParityChecks.kt](../tests/ShadcnParityChecks.kt) | [341 项组件专属差异](shadcn-341.md)中的代表性路径。属性比较、插槽刷新、菜单单选、命令弹窗、问卷答案、表单字段保留、异步拒绝、日期快捷项、图表悬停、表头分组、多面板和消息锚点 |
| [ShadcnMemberChecks.kt](../tests/ShadcnMemberChecks.kt) | 范围滑块、表单校验、取消清空、标签粘贴、浮层首帧定位、问卷回退和重置、跨月、合并单元格、图表悬停、异步上传重试与取消 |
| [ShadcnRender.kt](../tests/ShadcnRender.kt) | 按[复测说明](../scripts/shadcn/README.md)另行取帧。与实际 Vue 组件做 156 对[明暗画面对比](shadcn-render.md)，并验证浮层尺寸和图片解码 |
| [AntDesignChecks.kt](../tests/AntDesignChecks.kt) | 从已安装程序集枚举原生类型和 Kotlin 入口，逐页记录挂载类型，核对 102 个用法入口。覆盖搜索、历史、重置、主题、窗口缩放后打开浮层、表单、时间范围、图片解码、预览与表格排序等交互。 |
| [隔离安装验证](../tools/Build/Consumers.kt) | 用标准 C# 工程分别验证原生包 README、文档示例与绑定包，检查依赖并调用公开类型，再验证 Kotlin 的 Hosting、shadcn 绑定、图鉴和主题面板。默认复用本机包源，传入 `--nuget-org` 可使用空缓存从 NuGet.org 还原外部依赖。 |
| [包清单检查](../tools/Build/Packages.kt) 和 [发布测试](../tools/Build/PackageTests.kt) | 校验包 ID、元数据、依赖、程序集版本、提交号、文档、图标、许可证及 SHA-256。覆盖无效标签、同版本冲突、索引错误、缺包、混入旧包及文件被替换。 |

## shadcn 本地打包回归

从仓库根目录运行 `dotnet run --project tools/Build -- verify`。默认流程只跑无窗口验证，并在本机打包、从空缓存还原消费项目。`WowUI.Shadcn` 应包含 `shadcn.dll` 和 `shadcn.interop.dll`，自动还原 `DotKt.Stdlib` 0.9.44。C# 工程使用 `Microsoft.NET.Sdk`，检查全部 78 个 Kotlin 控件的反射发现和实例化、派生类重写、可空值委托、主题修改、变更拦截和重复挂载。绑定包仍由同一套图鉴及交互测试覆盖。

## 历史桌面验证记录（Kotlin 直接导出前）

macOS 15.4 arm64，.NET SDK 11.0.101，应用运行时 11.0.1，编译工具运行时 10.0.16，Java 21。11 份锁文件中涉及的 17 个上游 WowUI 包均为 0.2.1，NuGet 元数据都指向同一提交。本仓库的 8 个包单独管理版本。

下表记录迁移前的桌面渲染结果。当前预览版的发布验证范围见[公开包验证](#公开包验证)。

| 示例 | 无窗口后端 | WowUI.Gpu Metal 双线程 | 首帧节点数 |
| --- | --- | --- | ---: |
| counter | 3 帧通过 | 4 帧提交并显示 | 14 |
| todo | 3 帧通过 | 4 帧提交并显示 | 31 |
| postcard | 3 帧通过 | 4 帧提交并显示 | 52 |
| shadcn | 默认页和深色主题面板 | 默认页和深色主题面板各 5 帧提交并显示，含截图帧 | 89 和 163 |
| shadcn --route=/components | 图鉴 10 页及交互测试通过 | 10 页各 3 帧，共 30 帧提交并显示 | 137 |
| catalog | 首页 3 帧通过，测试遍历 16 页 | 16 页各 3 帧，共 48 帧提交并显示 | 235 |

[周报示例](examples/WeeklyReport.kt)另行编译并在 900 × 772 的窗口中运行。WowUI.Gpu Metal 提交并显示 6 帧，含一帧[组合组件截图](gallery/shadcn-bindings.png)。[成员复核](shadcn-341.md)的默认用例和新增配置分别由 156 对截图及交互测试验证，默认截图不覆盖所有可选参数。

默认启动、显式选择 WowUI.Gpu 和显式选择 Impeller 三轮测试均遍历了图鉴的 16 页，每轮 48 帧全部显示。选择页和日期页的绘制命令数在不同轮次间有 2 条的波动。直接打开这两页对照截图，两种后端的字重和行高略有差异，控件均正常显示。帧数取自 WowUI 后端报告。

真实窗口的验证记录仅覆盖 macOS，尚未验证 Windows 和 Linux 的桌面渲染、移动端、WebAssembly 或 Native AOT。[完整控件清单](ant-design.md)对应桌面包 `WowUI.AntDesign`。控件挂载和用法索引全部覆盖，交互测试选择代表性路径，没有穷举每个原生参数组合。
