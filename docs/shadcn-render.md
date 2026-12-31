# Vue 与 WowUI 渲染对比

[组件索引](shadcn-components.md) · [属性、事件和插槽](shadcn-api.md) · [复测说明](../scripts/shadcn/README.md)

本次对照使用本地 @icecreamqaq/shadcn 0.7.1 的真实 Vue 组件和 WowUI.Gpu 的 Metal 取帧，默认 Nova、Neutral，视口 480 × 420，像素比 2。每组各测浅色和深色。页面按相同数据与尽可能接近的交互状态构建，没有经过裁剪、重排或按像素对齐。

表中为所有像素的 RGB 通道绝对差均值，范围 0–255。数值会受字体、动画时刻、焦点、边缘抗锯齿和留白影响，只用于定位差异。初版为本轮修复开始时的画面。Command、HoverCard、ChartContainer、Dialog、Questionnaire 等用例在复测时同时校准了内容，不能将变化全部归因于样式。

共 156 对。平均通道差从 4.95 变为 1.11。按小数点后三位比较，93 对降低，12 对增大，51 对不变。运行对比脚本后可在 artifacts/shadcn-comparison.html 搜索成员、叠图和切换主题。

| 组件 | 浅色初版 | 浅色复测 | 深色初版 | 深色复测 | 说明 |
|---|---:|---:|---:|---:|---|
| [Accordion](shadcn-api.md#accordion) | 1.13 | 1.07 | 1.17 | 1.11 |  |
| [Alert](shadcn-api.md#alert) | 0.74 | 0.74 | 0.91 | 0.91 |  |
| [AlertDialog](shadcn-api.md#alert-dialog) | 62.47 | 3.19 | 20.05 | 4.26 | 窄窗口下确认按钮排在取消按钮上方。打开时优先聚焦取消，支持替换操作文字。焦点环和遮罩模糊效果与浏览器有差异。 |
| [AspectRatio](shadcn-api.md#aspect-ratio) | 0.03 | 0.03 | 0.03 | 0.03 |  |
| [Attachment](shadcn-api.md#attachment) | 0.63 | 0.63 | 1.13 | 1.13 |  |
| [Avatar](shadcn-api.md#avatar) | 0.06 | 0.06 | 0.06 | 0.06 |  |
| [Badge](shadcn-api.md#badge) | 0.56 | 0.56 | 0.57 | 0.57 |  |
| [Breadcrumb](shadcn-api.md#breadcrumb) | 0.59 | 0.30 | 0.64 | 0.31 |  |
| [Bubble](shadcn-api.md#bubble) | 0.52 | 0.28 | 0.58 | 0.27 |  |
| [Button](shadcn-api.md#button) | 0.95 | 0.95 | 0.92 | 0.92 |  |
| [ButtonGroup](shadcn-api.md#button-group) | 0.53 | 0.34 | 0.55 | 0.36 |  |
| [Calendar](shadcn-api.md#calendar) | 6.89 | 2.11 | 7.15 | 2.27 | 核对 2026 年 12 月。周标题使用独立的中文星期简称，选中标记限制为方形，周行数按月份计算。 |
| [Card](shadcn-api.md#card) | 1.92 | 1.92 | 2.00 | 2.00 |  |
| [Carousel](shadcn-api.md#carousel) | 0.25 | 0.41 | 0.29 | 0.45 | 原生翻页按钮放在容器内，避免露出半个按钮或超出窗口。Vue 的按钮在该视口会被截断。 |
| [ChartContainer](shadcn-api.md#chart) | 26.51 | 1.25 | 25.97 | 1.53 | 同一数据集 21、9、32。Vue 用 Unovis 绘图，WowUI 用原生节点绘制。已统一单系列主色并补图例，坐标轴和留白有差异。 |
| [Checkbox](shadcn-api.md#checkbox) | 0.69 | 0.69 | 0.69 | 0.69 |  |
| [CheckboxGroup](shadcn-api.md#checkbox-group) | 1.14 | 1.07 | 1.19 | 1.14 | 每个复选框使用独立的边框和 Lucide 勾选图标，标签和图标分别排版。 |
| [CodeBlock](shadcn-api.md#code-block) | 3.80 | 1.89 | 5.21 | 2.42 |  |
| [Collapsible](shadcn-api.md#collapsible) | 0.77 | 0.77 | 0.90 | 0.90 |  |
| [Combobox](shadcn-api.md#combobox) | 10.94 | 1.88 | 11.73 | 2.52 | 搜索框和选项在锚点下方，勾号表示当前值。WowUI 将值靠左、箭头靠右排列，Vue 样例将两者一起居中。 |
| [Command](shadcn-api.md#command) | 14.82 | 1.43 | 16.34 | 2.56 | 改用内嵌命令列表。初版是按钮展开的命令面板，基线和修复版的呈现方式不同。 |
| [ConfigProvider](shadcn-api.md#config-provider) | 0.48 | 0.17 | 1.18 | 0.83 |  |
| [ContextMenu](shadcn-api.md#context-menu) | 1.84 | 1.79 | 4.29 | 3.23 |  |
| [DataTable](shadcn-api.md#data-table) | 2.95 | 2.19 | 4.26 | 3.18 | 两端都展示筛选输入框和三条记录。数据过滤在客户端运行。 |
| [DatePicker](shadcn-api.md#date-picker) | 0.91 | 0.39 | 1.60 | 1.02 |  |
| [Dialog](shadcn-api.md#dialog) | 53.38 | 3.60 | 11.61 | 4.38 | 根据内容确定默认高度，并在窄屏居中标题。复测统一了输入值，Vue 默认选中输入文字。 |
| [Drawer](shadcn-api.md#drawer) | 41.93 | 2.70 | 12.00 | 3.84 | 底部抽屉使用居中的短握柄，整行仍可拖动。已调整默认停靠高度、遮罩和关闭按钮。 |
| [DropdownMenu](shadcn-api.md#dropdown-menu) | 1.94 | 1.64 | 4.16 | 2.77 |  |
| [Empty](shadcn-api.md#empty) | 0.86 | 0.86 | 0.90 | 0.90 |  |
| [Field](shadcn-api.md#field) | 1.03 | 0.99 | 1.25 | 1.21 |  |
| [Form](shadcn-api.md#form) | 0.59 | 0.59 | 0.78 | 0.78 |  |
| [HoverCard](shadcn-api.md#hover-card) | 1.53 | 0.93 | 3.78 | 1.64 | 初版附带标题，现与 Vue 共用相同的说明文字。对比时注意初版多出一行标题。 |
| [ImageViewer](shadcn-api.md#image-viewer) | 34.45 | 4.22 | 46.84 | 5.14 | 两边读取同一张本地 BMP。解码成功后再取帧。缩放、旋转和关闭操作使用 Lucide 图标，两端工具栏布局仍有差异。 |
| [Input](shadcn-api.md#input) | 0.26 | 0.26 | 0.23 | 0.23 |  |
| [InputOtp](shadcn-api.md#input-otp) | 0.44 | 0.13 | 0.75 | 0.43 | 显示前四位数字，两个空格。按分组绘制连接边框。 |
| [Item](shadcn-api.md#item) | 0.76 | 0.76 | 0.80 | 0.80 |  |
| [Kbd](shadcn-api.md#kbd) | 0.07 | 0.10 | 0.08 | 0.12 |  |
| [Label](shadcn-api.md#label) | 0.38 | 0.38 | 0.40 | 0.40 |  |
| [Marker](shadcn-api.md#marker) | 0.16 | 0.09 | 0.17 | 0.10 |  |
| [Menu](shadcn-api.md#menu) | 0.70 | 0.70 | 0.73 | 0.73 |  |
| [Menubar](shadcn-api.md#menubar) | 0.71 | 0.71 | 0.69 | 0.69 |  |
| [Message](shadcn-api.md#message) | 0.97 | 0.97 | 1.02 | 1.02 |  |
| [MessageScroller](shadcn-api.md#message-scroller) | 0.68 | 0.56 | 0.90 | 0.78 |  |
| [NativeSelect](shadcn-api.md#native-select) | 0.43 | 0.12 | 0.56 | 0.23 | 下拉箭头独立于文字排版，靠右并垂直居中。 |
| [NavigationMenu](shadcn-api.md#navigation-menu) | 0.80 | 0.80 | 0.83 | 0.83 |  |
| [NumberField](shadcn-api.md#number-field) | 0.18 | 0.09 | 0.29 | 0.09 |  |
| [Pagination](shadcn-api.md#pagination) | 1.18 | 0.21 | 1.13 | 0.28 | 默认展示相邻页码，当前页使用描边。首尾跳转和总数可按需开启。 |
| [PinInput](shadcn-api.md#pin-input) | 0.21 | 0.07 | 0.48 | 0.34 |  |
| [Popover](shadcn-api.md#popover) | 2.05 | 1.51 | 4.58 | 2.65 |  |
| [Progress](shadcn-api.md#progress) | 1.10 | 1.10 | 1.10 | 1.10 |  |
| [Questionnaire](shadcn-api.md#questionnaire) | 6.81 | 1.23 | 8.23 | 1.32 | 复测使用问卷专用输入框，调整题目间距和底部操作栏。返回上一题保留本地答案。 |
| [RadioGroup](shadcn-api.md#radio-group) | 0.52 | 0.52 | 0.55 | 0.55 |  |
| [RangeCalendar](shadcn-api.md#range-calendar) | 13.36 | 1.90 | 13.32 | 1.97 | 12 月 15 至 18 日。中间日期使用连续浅色背景，端点使用主色。 |
| [ResizablePanelGroup](shadcn-api.md#resizable) | 0.47 | 0.40 | 0.48 | 0.41 |  |
| [ScrollArea](shadcn-api.md#scroll-area) | 1.61 | 1.61 | 1.73 | 1.73 |  |
| [Select](shadcn-api.md#select) | 10.25 | 0.94 | 11.03 | 0.97 | 使用独立的 16 像素 Lucide 下拉箭头。首帧等待触发器完成布局，面板与触发器左侧对齐。 |
| [Separator](shadcn-api.md#separator) | 0.00 | 0.00 | 0.00 | 0.00 |  |
| [Sheet](shadcn-api.md#sheet) | 28.18 | 1.06 | 3.51 | 1.20 |  |
| [Sidebar](shadcn-api.md#sidebar) | 1.24 | 1.25 | 1.90 | 1.91 |  |
| [Skeleton](shadcn-api.md#skeleton) | 0.00 | 0.00 | 0.00 | 0.00 | 只核对占位布局，截图不会展示完整的渐变动画。 |
| [Slider](shadcn-api.md#slider) | 2.32 | 0.01 | 2.50 | 0.01 |  |
| [Spinner](shadcn-api.md#spinner) | 0.06 | 0.07 | 0.06 | 0.07 | 使用 Lucide LoaderCircle。截图只记录一个旋转相位。 |
| [Stepper](shadcn-api.md#stepper) | 4.97 | 0.84 | 4.79 | 1.01 | 步骤指示器、标题和连接线分开布局，替换原来的并排全宽按钮。 |
| [Switch](shadcn-api.md#switch) | 0.25 | 0.25 | 0.26 | 0.26 |  |
| [Table](shadcn-api.md#table) | 2.06 | 1.13 | 3.42 | 2.14 | 行高、表头、列宽及分隔线已调整。普通表格保留原生外边框。 |
| [Tabs](shadcn-api.md#tabs) | 1.47 | 0.70 | 2.32 | 0.64 |  |
| [TagsInput](shadcn-api.md#tags-input) | 0.97 | 0.87 | 1.57 | 0.98 |  |
| [Textarea](shadcn-api.md#textarea) | 0.77 | 0.77 | 0.76 | 0.76 |  |
| [Toast](shadcn-api.md#toast) | 1.78 | 1.34 | 3.65 | 2.98 | 旧版通知靠上，Sonner 风格通知靠下。图中使用静态文字。 |
| [Toaster](shadcn-api.md#sonner) | 1.51 | 1.27 | 2.78 | 1.07 |  |
| [Toggle](shadcn-api.md#toggle) | 1.47 | 0.12 | 1.29 | 0.10 |  |
| [ToggleGroup](shadcn-api.md#toggle-group) | 1.14 | 1.06 | 1.11 | 1.03 |  |
| [Tooltip](shadcn-api.md#tooltip) | 10.53 | 1.29 | 10.83 | 1.95 | 等待真实锚点，收紧内边距，减少文字被裁切的风险。 |
| [Tour](shadcn-api.md#tour) | 91.86 | 3.15 | 11.10 | 4.05 | 以触发按钮作为引导目标。遮罩为目标区域留空，在下方展示进度和操作按钮。 |
| [Trace](shadcn-api.md#trace) | 0.74 | 0.72 | 0.80 | 0.78 |  |
| [Typography](shadcn-api.md#typography) | 1.31 | 1.31 | 1.31 | 1.31 |  |
| [Upload](shadcn-api.md#upload) | 0.74 | 0.74 | 0.91 | 0.91 |  |
| [Watermark](shadcn-api.md#watermark) | 0.67 | 0.67 | 0.71 | 0.70 | 使用重复的旋转文字。原生网格和浏览器背景图的字距不同。 |
