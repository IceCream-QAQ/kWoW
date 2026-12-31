# shadcn 成员和画面复核

[成员核对表](../../docs/shadcn-api.md) · [像素测量记录](../../docs/shadcn-render.md) · [Kotlin 图鉴](../../samples/ShadcnGallery.kt)

## 数据来源

参照 [@icecreamqaq/shadcn 0.7.1](https://shadcn.icecreamqaq.com/components/) 的完整 API 表。文档源码对应 [f0cb775a3f](https://github.com/IceCream-QAQ/Shadcn/tree/f0cb775a3ff015b99cb54c2c67284a5365bcd731)。[reference.json](reference.json) 按页面保留组件顺序，按声明保存属性、事件、插槽三列名称，去掉 Vue 模板使用的 S 前缀。多个文档重复同一份声明时共用一个条目。

在仓库根目录运行以下命令可重新生成文档。传入含 78 个页面的目录时，会逐页核对页面中声明的成员数量、名称、类型分组和顺序。目录可以是下载的 HTML 或 Vue 工程生成的 `docs/components` Markdown。无参数时使用仓库内快照。

```sh
node scripts/shadcn/audit.mjs
node scripts/shadcn/audit.mjs /path/to/Shadcn-VUE/docs/components
```

[review.json](review.json) 为手工源码审查记录，按数字区分映射（0）、部分（1）、平台差异（2）、待补（3）。[audit.mjs](audit.mjs) 另有共用样式和事件映射，未审查的新成员默认归入待补。类型签名与语义仍须对照原站和代码检查。交互验证由 [ShadcnMemberChecks.kt](../../tests/ShadcnMemberChecks.kt)、[ShadcnApiChecks.kt](../../tests/ShadcnApiChecks.kt) 和 [ShadcnGalleryChecks.kt](../../tests/ShadcnGalleryChecks.kt) 分别执行。

[component-members.json](component-members.json) 固定保存原有的 341 项组件专属差异。与 reference.json 相同，三列依次为属性、事件和插槽。统计按组件声明去重。audit.mjs 逐个查找原始成员并生成 [341 项复核](../../docs/shadcn-341.md)，名单出现重复、成员已丢失或总数变化时会失败。该名单不会随映射状态改变。[ShadcnParityChecks.kt](../../tests/ShadcnParityChecks.kt) 用实际输入验证响应式插槽、模型回写和布局。[ShadcnAdapterChecks.kt](../../tests/ShadcnAdapterChecks.kt) 覆盖混合单位、容器断点、年份列表、异步表单、图表和通知等原生适配路径。

## 重跑画面对比

本地比较使用 [Vue 用例](vue.mjs) 和 [WowUI 用例](../../tests/ShadcnRender.kt)。两端采用相同尺寸、默认 Nova 与 Neutral，按浅色、深色各取一帧。日历用例将当天固定在 2026 年 12 月 30 日，避免跨天后高亮落在不同单元格。Vue 通过 Playwright 启动无头 Chromium，页面网络请求被拦截，仅提供本地构建的库和样式。WowUI 由原生桌面窗口直接读取 GPU 渲染表面。取帧需要支持桌面的机器，普通构建和无窗口测试不需要安装 Vue 或浏览器。

先构建 Vue 参考库 0.7.1，或使用该版本已打包的 dist。以下命令只操作临时依赖目录，不改动 Vue 仓库。浏览器路径默认采用 macOS Chrome，可用 `CHROME_BIN` 覆盖。

```sh
export VUE_ROOT="$PWD/.tools/shadcn-comparison"
mkdir -p "$VUE_ROOT"
cp /path/to/Shadcn-VUE/package.json /path/to/Shadcn-VUE/bun.lock "$VUE_ROOT/"
cp -R /path/to/Shadcn-VUE/dist "$VUE_ROOT/"
(cd "$VUE_ROOT" && bun install --frozen-lockfile --ignore-scripts && bun add --dev pngjs@5.0.0)
source scripts/env.sh
dotnet build tests -c Release -m:1 -p:RestoreLockedMode=true
dotnet tests/bin/Release/net11.0/Tests.dll --capture-shadcn artifacts/shadcn-render/native
node scripts/shadcn/capture-vue.mjs
node scripts/shadcn/compare.mjs
node scripts/shadcn/report.mjs
node scripts/shadcn/check-report.mjs
```

输出为可离线浏览的 `artifacts/shadcn-comparison.html`。使用 `compare.mjs before` 保存改动前的基线，再构建修改后的控件，重新取帧并运行 `compare.mjs` 与 `report.mjs`。没有基线时报告只显示 Vue 与当前实现。两端的取帧命令均可在末尾加组件名列表，只刷新选定的样例。首次生成须先取齐全部 78 组。

[check-report.mjs](check-report.mjs) 在离线浏览器中验证搜索、341 项复核范围、部分支持筛选、叠图、差异图和窄屏布局，并将首页保存到 `artifacts/shadcn-review.png`。

[compare.mjs](compare.mjs) 检查两端图像的物理尺寸，按原始坐标比较 RGB 通道。取帧包括触发器和浮层，不因组件宽度不同而位移或缩放。表中差异均值包括空白像素，颜色、字体、图标、焦点和动画相位都会影响结果。构建报告会拒绝漏帧和全空白帧。对话框、遮罩和图片预览等另有挂载或解码断言。
