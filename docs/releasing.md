# kWoW 的 NuGet 发布流程

[项目首页](../README.md) · [从 NuGet.org 安装](nuget.md) · [发布工作流](../.github/workflows/publish.yml) · [包元数据](../Directory.Build.props) · [发布说明](../packaging/RELEASE_NOTES.md)

[`0.1.0-preview.2` 的 8 个包](nuget.md)已在 NuGet.org 上架。可查看[本次发布工作流](https://github.com/IceCream-QAQ/kWoW/actions/runs/53008685236)和[公开包验证](verification.md#公开包验证)。下面的流程供维护者构建、验证和发布新版本。

[Kotlin 构建工具](../tools/Build/README.md)只提供本地构建、验证与只读查询。GitHub Actions 手动运行也只构建、测试和保存 GitHub 构建产物。只有向原仓库推送新的版本标签，并且管理员已显式启用对应发布模式，才会进入 NuGet 上传任务。

## 八个包共用一个版本

| 顺序 | 包 | 直接依赖的本仓库包 |
|---|---|---|
| 1 | `WowUI.Kotlin` | 无 |
| 2 | `WowUI.Shadcn` | 无 |
| 3 | `WowUI.Kotlin.Hosting` | `WowUI.Kotlin` |
| 4 | `WowUI.Kotlin.Icons` | `WowUI.Kotlin` |
| 5 | `WowUI.Kotlin.Localization` | `WowUI.Kotlin` |
| 6 | `WowUI.Kotlin.Router` | `WowUI.Kotlin` |
| 7 | `WowUI.Kotlin.AntDesign` | `WowUI.Kotlin` |
| 8 | `WowUI.Kotlin.Shadcn` | `WowUI.Kotlin`、`WowUI.Shadcn` |

[包清单和校验器](../tools/Build/Packages.kt)定义批次内容及上传顺序。目标框架为 `net11.0`。上游 WowUI 依赖固定为 `[0.2.1]`。源码构建的 8 个包都依赖 `DotKt.Stdlib` 0.9.44，编译工具不会传给使用者。`WowUI.Shadcn` 包含由 Kotlin 直接导出的 `shadcn.dll` 和 CLR 互操作程序集 `shadcn.interop.dll`。这两个程序集随同一个包交付。

- 日常构建使用 `Directory.Build.props` 中的 `VersionPrefix` 和 `VersionSuffix`，当前组合为 `0.1.0-dev`。进入新的开发周期时更新前缀，并重新生成和检查依赖锁文件。
- 本地演练和 Actions 手动演练可指定完整版本，例如 `0.1.0-preview.2`。不加 `v`。工具把同一 `Version` 传给还原、构建、打包和隔离安装，避免只改包文件名。
- 发布版本由 Git 标签决定。工作流从 `v0.1.0-preview.2` 得到 `0.1.0-preview.2`，从 `v0.1.0` 得到 `0.1.0`。使用三段数字和可选的小写预发布后缀。拒绝开发版标签、前导零、构建元数据和含路径的输入，避免多个标签落在同一 NuGet 版本上。
- 先更新 [RELEASE_NOTES.md](../packaging/RELEASE_NOTES.md) 和受影响模块的 README，再将改动合入 `master`。包内链接和程序集版本会记录实际构建的 Git 提交。带有本地未提交修改的产物只适合演练。

## 本地演练

在仓库根目录运行。准备 .NET 11 SDK、.NET 10 运行时（10.0.12 或更新的 10.0 补丁）、JDK 21+ 和 Git。工具直接用 .NET 读取 ZIP、XML 和 JSON，并计算 SHA-256。下面的命令不会上传包。

```sh
# 开发版，包括新缓存中的本地安装检查
dotnet run --project tools/Build -- verify

# 预览版，从 NuGet.org 还原第三方依赖。可在图形桌面另加 --desktop
dotnet run --project tools/Build -- verify --version 0.1.0-preview.2 --nuget-org

# 校验之前生成的预览包，复测隔离安装
dotnet run --project tools/Build -- verify-package --version 0.1.0-preview.2 --nuget-org

# 检查版本规则，模拟缺包、混版、内容变化及校验失败
dotnet run --project tools/Build -- test-packages --version 0.1.0-preview.2

# 只读冲突检查。此版本已发布，预期会报告冲突并以非零状态退出
dotnet run --project tools/Build -- availability --version 0.1.0-preview.2
```

`pack`、`verify` 和 `verify-package` 默认使用 `artifacts/packages/`。显式传入版本时使用 `artifacts/releases/<版本>/`。这些命令都接受 `--packages <目录>` 选择同一个独立目录。每个目录只装一批包。工具会拒绝多余的包，不会清空输出目录。

检查覆盖 SDK 包验证、8 个文件名和包 ID、10 个程序集、内部依赖版本、README、图标、许可证、上游 MIT 声明、MSBuild 目标、仓库地址和提交号。工具按批次生成 `SHA256SUMS`，重新安装时会检查文件内容。C# 工程分别验证原生组件和 Kotlin 绑定，Kotlin 工程编译包内示例并运行完整图鉴。

本轮只发布主包。DotKt 0.9.44 生成的 Kotlin 调试符号仍存在源路径及 PDB 校验和兼容问题。启用符号包前先核对 [NuGet.org 符号包要求](https://learn.microsoft.com/en-us/nuget/create-packages/symbol-packages-snupkg#nugetorg-symbol-package-constraints)，再同步调整校验器和工作流。

## 使用本地开发包

`dotnet run --project tools/Build -- verify` 默认生成 `0.1.0-dev`。使用 `--nuget-org` 时，隔离项目仍从本地目录读取 kWoW 包，只有第三方依赖从 NuGet.org 还原。要验证已上架的包，直接按[公开安装指南](nuget.md)创建独立项目。

将仓库的 [NuGet.Config](../NuGet.Config) 复制到独立的测试项目目录，在 `packageSources` 中加入本地包目录，并在 `packageSourceMapping` 中加入以下规则。只将本项目的包映射到本地目录，让 `WowUI.Controls` 等上游依赖继续从 NuGet.org 还原。将示例路径替换为实际的绝对路径。

```xml
<!-- packageSources -->
<add key="kwow" value="/path/to/kWoW/artifacts/packages" />

<!-- packageSourceMapping -->
<packageSource key="kwow">
  <package pattern="WowUI.Kotlin" />
  <package pattern="WowUI.Kotlin.*" />
  <package pattern="WowUI.Shadcn" />
</packageSource>
```

例如，运行 [Kotlin 计数器](../README.md#写一个计数器) 时，将 `CounterApp.csproj` 中的 Hosting 引用改为下面的开发版本。

```xml
<PackageReference Include="WowUI.Kotlin.Hosting" Version="[0.1.0-dev]" />
```

## GitHub Actions 模式

工作流文件为 `.github/workflows/publish.yml`。将它合入默认分支后，可以在 Actions → NuGet packages → Run workflow 手动演练。[手动运行说明](https://docs.github.com/en/actions/how-tos/manage-workflow-runs/manually-run-a-workflow)

| 触发条件 | 仓库 Actions 变量 `NUGET_MODE` | 结果 |
|---|---|---|
| 手动运行，任意分支或标签 | 任意值 | 只验证并保存 GitHub 构建产物 |
| 新建 `v*` 标签 | 未设置或 `check` | 只验证并保存 GitHub 构建产物 |
| 新建 `v*` 标签 | `stage` | 通过 `nuget-stage` 环境后，上传至 NuGet.org 私有暂存组 |
| 新建 `v*` 标签 | `publish` | 通过 `nuget-publish` 环境后，直接公开推送 |
| 新建 `v*` 标签 | 其他值 | 报错停止 |

常规分支推送、修改或删除已有标签均不执行交付。标签必须指向 `master` 历史中的提交。只允许 `IceCream-QAQ/kWoW` 执行交付。手动演练没有发布凭据，也不会自动提升成发布任务。

构建任务使用 Ubuntu 24.04、.NET 10 和 11、Temurin 21。先按锁文件还原独立的 `tools/Build`，再运行 `ci` 子命令。它检查标签所属的提交、解析版本和交付模式，按需查询公开版本，然后执行完整验证，向 Actions 输出版本、模式与校验清单摘要。组件测试和示例以无窗口模式验证 DSL 声明、节点挂载、数据绑定、状态和事件。真实窗口、GPU 渲染与截图对比仅供本地按需检查。工作流还会用空缓存验证 C# 和 Kotlin 工程能安装并使用这些包。

验证成功后，GitHub 保存 8 个主包和校验清单，保留 14 天。交付任务在独立的 Ubuntu 执行器上运行，按构建产物 ID 下载并复核校验清单及每个包的 SHA-256。该任务不签出仓库、不执行仓库构建工具，也不重新打包。工作流内只保留凭据隔离所需的清单复核和按顺序上传命令，复核完成后才使用 GitHub OIDC 换取短期凭据。

## 首次启用交付

1. 使用开启双重验证的 [NuGet.org 账号](https://learn.microsoft.com/en-us/nuget/nuget-org/individual-accounts)，确认包归属的个人或组织。作者字段 `IceCream` 不决定包所有权。检查 [ID 前缀授权](https://learn.microsoft.com/en-us/nuget/nuget-org/id-prefix-reservation)。公开索引查不到同名版本也不能证明拥有前缀。
2. 在 GitHub 仓库 Settings → Environments 创建目标环境。建议先只创建 `nuget-stage`，配置版本标签限制 `v*` 和 Required reviewers，并添加环境变量 `NUGET_USER`，填写有发布权限的 NuGet 个人用户名。若需要正式自动推送，另建 `nuget-publish` 并单独设置审批人。审批规则在 [GitHub 环境设置](https://docs.github.com/en/actions/how-tos/deploy/configure-and-manage-deployments/manage-environments)生效，工作流文件本身不会替管理员设置审批人。
3. 在 NuGet.org → Trusted Publishing 建立对应策略，选择正确的包所有者。Repository Owner 填 `IceCream-QAQ`，Repository 填 `kWoW`，Workflow File 填 `publish.yml`，Environment 与上一步严格一致。首次需要允许创建新包。将范围限制在上述包名，授权 `nuget-stage` 时只给暂存权限。按需单独为正式环境建策略。[NuGet Trusted Publishing](https://learn.microsoft.com/en-us/nuget/nuget-org/trusted-publishing)
4. 在 Settings → Secrets and variables → Actions → Variables 设置仓库变量 `NUGET_MODE`。准备期保持未设置或 `check`。启用暂存选择 `stage`。**只有允许正式公开推送时才选 `publish`。** 不需要保存长期 NuGet API Key。
5. 限制谁能创建、修改和删除 `v*` 标签，并保护默认分支和工作流文件。正式操作前先手动演练，核对 Actions 摘要中的版本、提交和八个文件的校验值。

## 放行与恢复

- 本次发布使用 [NuGet 暂存组](https://devblogs.microsoft.com/dotnet/nuget-staged-publishing/)。例如 `0.1.0-preview.2` 对应组名 `kwow-0-1-0-preview-2`。在网站核对 8 个包的验证状态后，由有权限的维护者点 Promote group。暂存包不能用于消费端还原。
- 直接推送和暂存组公开都不能保证 8 个包同时进入索引。工作流按依赖顺序上传。NuGet 接受上传后还会执行服务端验证，确认全部包可公开还原后再公告。
- 发布任务会先查询[公开版本索引](https://learn.microsoft.com/en-us/nuget/api/package-base-address-resource)。已发布的同名同版本会被[拒绝覆盖](https://learn.microsoft.com/en-us/nuget/api/package-publish-resource)。若只上传了部分包，先停止后续上传，在 NuGet.org 核对已接收的 ID 和版本。保留原始产物和校验清单，补交缺少的文件，或修正后使用新的统一版本。不要通过移动旧标签重发。
- 要停用上传，将仓库变量改回 `check`，并取消正在等待审批或运行的交付任务。
