# kWoW 构建工具

[返回项目首页](../../README.md) · [NuGet 发布流程](../../docs/releasing.md) · [shadcn 复测](../../scripts/shadcn/README.md)

在仓库根目录执行 `dotnet run --project tools/Build -- <命令>`。需要 .NET 11 SDK、.NET 10 运行时（10.0.12 或更新的 10.0 补丁）、JDK 21+ 和 Git。首次启动会按根目录的 [global.json](../../global.json) 还原 DotKt 和标准库。需要指定 JDK 时，请在启动前设置 `JAVA_HOME`。

`Build.csproj` 独立于 `kWoW.slnx`，没有对 kWoW 或 WowUI 的项目引用，不产生 NuGet 包。可以在编译组件库之前启动。启动前需要让 `dotnet` 在 `PATH` 上可见，DotKt 编译阶段也会按名称调用它。只安装了仓库本地 SDK 时，macOS 或 Linux 可在根目录执行 `export PATH="$PWD/.tools/dotnet:$PATH"`，Windows PowerShell 可执行 `$env:Path = "$PWD\.tools\dotnet;$env:Path"`。用 `dotnet --version` 确认当前 SDK。工具启动后会优先选择仓库本地 SDK 运行子进程，参数逐个传递，输出目录相对于仓库根目录解析。

## 常用命令

```sh
dotnet run --project tools/Build -- help
dotnet run --project tools/Build -- run shadcn --route=/components --headless
dotnet run --project tools/Build -- test
dotnet run --project tools/Build -- verify
```

| 子命令 | 行为 |
| --- | --- |
| `run <示例> [参数...]` | 按锁文件编译示例并转发参数。省略 `--headless` 时会打开桌面窗口。 |
| `build` | 锁定还原并用 Release 配置构建解决方案。 |
| `test` | 构建后运行 Kotlin 测试、shadcn 工具自检及 6 个无窗口示例入口。 |
| `pack` | 构建并打包，检查清单，写入 `SHA256SUMS`。 |
| `verify` | 包含 `test` 和 `pack`，再执行破损包测试与隔离消费端验证。 |
| `check [目录]` | 核对已有包、仓库版本和校验清单。只有明确给出 `--write-checksums` 时才重写清单。 |
| `test-packages` | 测试版本、交付模式、模拟版本冲突和损坏的包。只修改临时副本。 |
| `verify-package` | 核对已有包，在仓库外以新缓存编译并运行 C#、Kotlin 示例。 |
| `version`、`ids` | 分别输出默认版本或按依赖顺序排列的 8 个包名。`version` 接受 `--version` 或 `--tag`。 |
| `availability --version <版本>` | 只读查询 NuGet.org，遇到同版本冲突或查询错误时返回非零退出码。 |

`test` 和 `verify` 默认不依赖图形桌面。`--desktop` 额外执行真实窗口测试。包目录默认为 `artifacts/packages`，指定 `--version` 时改为 `artifacts/releases/<版本>`。使用 `--packages <目录>` 可覆盖这两个默认路径。`verify` 和 `verify-package` 的隔离工程优先使用指定目录内的 8 个包，第三方包默认从本机 NuGet 缓存还原，`--nuget-org` 会改用 NuGet.org。设置 `KWOW_TRACE=1` 可输出异常堆栈。

## 维护 shadcn

```sh
dotnet run --project tools/Build -- shadcn colors /path/to/themes.ts --check
dotnet run --project tools/Build -- shadcn audit --check
dotnet run --project tools/Build -- shadcn audit /path/to/components --check
dotnet run --project tools/Build -- shadcn compare
dotnet run --project tools/Build -- shadcn report
```

`colors` 和 `audit` 去掉 `--check` 会重新生成对应文件。`compare` 与 `report` 使用 `artifacts/shadcn-render` 里的截图和测量数据。`capture-native` 需要桌面和 GPU，`capture-vue`、`check-report` 需要 Node.js、Playwright 与浏览器。普通构建和无窗口回归不需要这些依赖。

## GitHub Actions

[工作流](../../.github/workflows/publish.yml)在只读构建任务中运行 `ci`，由 [Main.kt](Main.kt) 读取 Actions 上下文和版本输入。手动运行始终为 `check`，新版本标签才可能启用暂存或公开交付。Kotlin 工具没有上传命令。带 OIDC 权限的独立任务只下载已验证的包、复核摘要并按清单交付，不签出仓库或执行构建代码。
