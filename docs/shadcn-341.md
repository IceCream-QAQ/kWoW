# 341 项组件专属差异复核

[全部 78 组](shadcn-components.md) · [完整核对表](shadcn-api.md) · [交互测试](../tests/ShadcnParityChecks.kt) · [原生适配测试](../tests/ShadcnAdapterChecks.kt) · [复测步骤](../scripts/shadcn/README.md)

以首次统计的 [341 项清单](../scripts/shadcn/component-members.json) 为固定基线，涉及 97 个组件或子组件。最初的 677 项部分支持中排除了 219 项通用属性、87 项事件转换及 30 项通用输入和按钮事件。原先单独统计的 755 项平台差异不在这里。

映射包含直接参数、命名插槽、类型化回调和原生组合写法。部分支持保留了可用的桌面行为，仍有作用范围、外部库、平台或类型约束。表中为逐项源码核对，测试选择了代表性路径。

| 类别 | 映射 | 部分 | 平台差异 | 待补 | 总计 |
| --- | ---: | ---: | ---: | ---: | ---: |
| 属性 | 230 | 10 | 0 | 0 | 240 |
| 事件 | 28 | 0 | 0 | 0 | 28 |
| 插槽 | 73 | 0 | 0 | 0 | 73 |
| 合计 | 331 | 10 | 0 | 0 | 341 |

## 原生接口的对应方式

上一轮的 56 项中，17 项补充了组件行为，29 项通过原生参数、事件和回调适配 Web 或第三方接口。映射只计入原生可表达的用法。DOM 选择器、浏览器图片请求策略、JavaScript 插件以及完整的 Intl 和 CSS 运行时均不随包提供。[用法和限制](shadcn.md#组件层可选配置)。

仍需框架或宿主提供信息的 10 项包括 Select 和 Combobox 各自的 aria-labelledby、aria-describedby、aria-errormessage、aria-invalid，以及 Toast.type 的辅助技术播报优先级和 ResizableHandle.hitAreaMargins 的指针精度分类。

- 浮层的 contentProps 接收对应原生控件的配置块。可用 ContentAttributes、MatchAnchorWidth、MinPopupWidth、AutoSizeWidth、AutoSizeHeight、InitialFocusNode、OnContent、OnDismissing 和 OverlayClosed 等配置面板。浏览器 HTMLAttributes、DOM 事件对象及 Reka 专属处理器没有一一对应的 CLR 类型。
- 模型由 Kotlin 可变属性引用持有。需要局部状态时可传默认值。renderValue、renderCell、renderPage 等渲染函数把作用域参数交给插槽，内部状态变化时仅更新该插槽。
- 网络传输、持久化、翻译、格式化以及复杂校验由应用注入处理函数。内置实现不会发起网络传输或写入用户配置。

## Accordion

[Vue 文档](https://shadcn.icecreamqaq.com/components/accordion.html#signatures) · [完整成员](shadcn-api.md#accordion)

GroupType 控制单选或多选。TabItem 列表和声明式 AccordionItem 共用 renderLabel、renderContent。条目自带的插槽优先。

| 类别 | 映射 | 部分 | 平台差异 | 待补 |
| --- | --- | --- | --- | --- |
| 属性 | <code>type</code> <code>items</code> <code>renderLabel</code> | — | — | — |
| 插槽 | <code>label</code> <code>content</code> | — | — | — |

## AccordionItem

[Vue 文档](https://shadcn.icecreamqaq.com/components/accordion.html#signatures) · [完整成员](shadcn-api.md#accordion)

unmountOnHide 可覆盖组设置。forceMount 保留优先级。

| 类别 | 映射 | 部分 | 平台差异 | 待补 |
| --- | --- | --- | --- | --- |
| 属性 | <code>unmountOnHide</code> | — | — | — |

## AlertDialog

[Vue 文档](https://shadcn.icecreamqaq.com/components/alert-dialog.html#signatures) · [完整成员](shadcn-api.md#alert-dialog)

contentProps 在创建面板前配置原生 AlertDialog。可设置焦点、尺寸、位置和 ContentStyle。 contentProps 支持 ContentAttributes、焦点目标、自动尺寸、锚点选项以及关闭前后回调。

| 类别 | 映射 | 部分 | 平台差异 | 待补 |
| --- | --- | --- | --- | --- |
| 属性 | <code>contentProps</code> | — | — | — |

## Attachment

[Vue 文档](https://shadcn.icecreamqaq.com/components/attachment.html#signatures) · [完整成员](shadcn-api.md#attachment)

previewProps 可设置 PreviewDisabled 和 PreviewAttributes。预览节点支持路由事件、标识、样式、焦点、辅助说明和阻止默认操作。

| 类别 | 映射 | 部分 | 平台差异 | 待补 |
| --- | --- | --- | --- | --- |
| 属性 | <code>state</code> <code>mediaVariant</code> <code>previewProps</code> | — | — | — |

## Avatar

[Vue 文档](https://shadcn.icecreamqaq.com/components/avatar.html#signatures) · [完整成员](shadcn-api.md#avatar)

imageProps 支持 SrcSet 的 x 和 w 候选、SourceWidth、屏幕缩放、ResolveSource、加载回调和 ImageAttributes。图片解码与传输由宿主管理。

| 类别 | 映射 | 部分 | 平台差异 | 待补 |
| --- | --- | --- | --- | --- |
| 属性 | <code>imageProps</code> | — | — | — |

## BreadcrumbItem

[Vue 文档](https://shadcn.icecreamqaq.com/components/breadcrumb.html#signatures) · [完整成员](shadcn-api.md#breadcrumb)

PathScope.BreadcrumbItem 接受 renderLabel 或尾部插槽，支持 current、ellipsis 和 href。

| 类别 | 映射 | 部分 | 平台差异 | 待补 |
| --- | --- | --- | --- | --- |
| 插槽 | <code>label</code> <code>default</code> | — | — | — |

## Bubble

[Vue 文档](https://shadcn.icecreamqaq.com/components/bubble.html#signatures) · [完整成员](shadcn-api.md#bubble)

Variant 支持普通、危险、描边、次要、幽灵、柔和及着色样式。reactionsAlign 独立控制回应的对齐。

| 类别 | 映射 | 部分 | 平台差异 | 待补 |
| --- | --- | --- | --- | --- |
| 属性 | <code>variant</code> <code>reactionsAlign</code> | — | — | — |

## ButtonGroup

[Vue 文档](https://shadcn.icecreamqaq.com/components/button-group.html#signatures) · [完整成员](shadcn-api.md#button-group)

renderSeparator 接收分隔位置，具名 separator 优先。

| 类别 | 映射 | 部分 | 平台差异 | 待补 |
| --- | --- | --- | --- | --- |
| 插槽 | <code>separator</code> | — | — | — |

## Button

[Vue 文档](https://shadcn.icecreamqaq.com/components/button.html#signatures) · [完整成员](shadcn-api.md#button)

loading 禁用鼠标和键盘激活，自动挂载 Lucide 加载动画并保留标签。

| 类别 | 映射 | 部分 | 平台差异 | 待补 |
| --- | --- | --- | --- | --- |
| 属性 | <code>loading</code> | — | — | — |

## Calendar

[Vue 文档](https://shadcn.icecreamqaq.com/components/calendar.html#signatures) · [完整成员](shadcn-api.md#calendar)

CalendarLayout 支持标题、月份、年份和年月。年份选择器覆盖 yearRange，最多复用 16 行，支持滚动、方向键、Home、End 和翻页。

| 类别 | 映射 | 部分 | 平台差异 | 待补 |
| --- | --- | --- | --- | --- |
| 属性 | <code>layout</code> | — | — | — |
| 插槽 | <code>calendar-heading</code> | — | — | — |

## Carousel

[Vue 文档](https://shadcn.icecreamqaq.com/components/carousel.html#signatures) · [完整成员](shadcn-api.md#carousel)

CarouselOptions 支持起点、循环、轴、反向、对齐、边界约束、可见数量、跨页步长、焦点、拖动阈值和速度估算。吸附和惯性使用本地动画，未引入 Embla 的插件和物理引擎。

| 类别 | 映射 | 部分 | 平台差异 | 待补 |
| --- | --- | --- | --- | --- |
| 属性 | <code>opts</code> | — | — | — |

## ChartContainer

[Vue 文档](https://shadcn.icecreamqaq.com/components/chart.html#signatures) · [完整成员](shadcn-api.md#chart)

ChartSeries 支持正负数据、键、图标、标签插槽、明暗颜色和逐柱样式。legendProps 提供 NameKey、Top、HideIcon、Attributes 和选择回调。自定义图例可用 renderLegendItem。

| 类别 | 映射 | 部分 | 平台差异 | 待补 |
| --- | --- | --- | --- | --- |
| 属性 | <code>legendProps</code> <code>config</code> | — | — | — |

## ChartCrosshair

[Vue 文档](https://shadcn.icecreamqaq.com/components/chart.html#signatures) · [完整成员](shadcn-api.md#chart)

x、y 支持业务对象取值。默认按全域缩放，scaleX、scaleY 可自定义比例。getCircles 设置单系列，circles 从 ChartPoint 读取比例尺并返回任意多个标记。

| 类别 | 映射 | 部分 | 平台差异 | 待补 |
| --- | --- | --- | --- | --- |
| 属性 | <code>x</code> <code>y</code> <code>color</code> <code>tooltip</code> <code>template</code> <code>snapMode</code> <code>getCircles</code> <code>id</code> <code>colorKeys</code> <code>data</code> | — | — | — |

## ChartTooltip

[Vue 文档](https://shadcn.icecreamqaq.com/components/chart.html#signatures) · [完整成员](shadcn-api.md#chart)

triggers 接收数据行和索引。triggerMap 匹配 column、bar、.系列键、#节点标识或通配符，event 选择原生事件，回调返回提示文字。

| 类别 | 映射 | 部分 | 平台差异 | 待补 |
| --- | --- | --- | --- | --- |
| 属性 | <code>triggers</code> <code>data</code> | — | — | — |

## ChartTooltipContent

[Vue 文档](https://shadcn.icecreamqaq.com/components/chart.html#signatures) · [完整成员](shadcn-api.md#chart)

payload 和 config 按键组成 ChartItem，支持 nameKey、labelKey、x、颜色、整组和逐项渲染。

| 类别 | 映射 | 部分 | 平台差异 | 待补 |
| --- | --- | --- | --- | --- |
| 属性 | <code>nameKey</code> <code>labelKey</code> <code>payload</code> <code>config</code> <code>color</code> <code>x</code> | — | — | — |
| 插槽 | <code>default</code> <code>item</code> | — | — | — |

## CheckboxGroup

[Vue 文档](https://shadcn.icecreamqaq.com/components/checkbox-group.html#signatures) · [完整成员](shadcn-api.md#checkbox-group)

CheckboxType.Button 和 CheckboxType.Checkbox 统一数组与声明式写法。

| 类别 | 映射 | 部分 | 平台差异 | 待补 |
| --- | --- | --- | --- | --- |
| 属性 | <code>type</code> | — | — | — |

## CheckboxButton

[Vue 文档](https://shadcn.icecreamqaq.com/components/checkbox-group.html#signatures) · [完整成员](shadcn-api.md#checkbox-group)

独立 CheckboxButton 支持布尔值、反向 trueValue/falseValue，以及 CheckState 的未选、勾选和半选三种状态。组内 parent 依照 allValues 选择可用项。

| 类别 | 映射 | 部分 | 平台差异 | 待补 |
| --- | --- | --- | --- | --- |
| 属性 | <code>trueValue</code> <code>falseValue</code> <code>parent</code> <code>modelValue</code> <code>defaultValue</code> | — | — | — |
| 事件 | <code>update:modelValue</code> | — | — | — |

## Checkbox

[Vue 文档](https://shadcn.icecreamqaq.com/components/checkbox.html#signatures) · [完整成员](shadcn-api.md#checkbox)

独立复选框接受提交值。组内 Checkbox(value, parent = true) 按可选项计算全选、半选和最大值。

| 类别 | 映射 | 部分 | 平台差异 | 待补 |
| --- | --- | --- | --- | --- |
| 属性 | <code>value</code> <code>parent</code> | — | — | — |

## CodeBlock

[Vue 文档](https://shadcn.icecreamqaq.com/components/code-block.html#signatures) · [完整成员](shadcn-api.md#code-block)

CodeLine、CodeToken 保留逐行、逐词样式和用于复制的原文。renderLine 和 renderToken 提供索引。variant 支持危险样式。

| 类别 | 映射 | 部分 | 平台差异 | 待补 |
| --- | --- | --- | --- | --- |
| 属性 | <code>lines</code> <code>variant</code> | — | — | — |
| 插槽 | <code>line</code> <code>token</code> | — | — | — |

## CodeBlockCopyButton

[Vue 文档](https://shadcn.icecreamqaq.com/components/code-block.html#signatures) · [完整成员](shadcn-api.md#code-block)

value 决定复制内容，type 控制按钮提交或重置。renderContent 接收实时 copied 状态。

| 类别 | 映射 | 部分 | 平台差异 | 待补 |
| --- | --- | --- | --- | --- |
| 属性 | <code>value</code> <code>type</code> | — | — | — |
| 插槽 | <code>default</code> | — | — | — |

## CodeBlockLine

[Vue 文档](https://shadcn.icecreamqaq.com/components/code-block.html#signatures) · [完整成员](shadcn-api.md#code-block)

LineVariant 支持新增、移除和高亮行。

| 类别 | 映射 | 部分 | 平台差异 | 待补 |
| --- | --- | --- | --- | --- |
| 属性 | <code>variant</code> | — | — | — |

## CodeBlockToken

[Vue 文档](https://shadcn.icecreamqaq.com/components/code-block.html#signatures) · [完整成员](shadcn-api.md#code-block)

CodeToken.htmlStyle 接受 Shiki 明暗色、背景、字重、斜体、装饰线等声明。style 可继续定制原生样式。未实现通用 CSS 级联。

| 类别 | 映射 | 部分 | 平台差异 | 待补 |
| --- | --- | --- | --- | --- |
| 属性 | <code>token</code> | — | — | — |

## Collapsible

[Vue 文档](https://shadcn.icecreamqaq.com/components/collapsible.html#signatures) · [完整成员](shadcn-api.md#collapsible)

contentProps 定制内容区样式，contentAttributes 指定标识、样式、语义、挂载、卸载和路由事件。unmountOnHide 管理内容插槽。

| 类别 | 映射 | 部分 | 平台差异 | 待补 |
| --- | --- | --- | --- | --- |
| 属性 | <code>contentProps</code> | — | — | — |

## Combobox

[Vue 文档](https://shadcn.icecreamqaq.com/components/combobox.html#signatures) · [完整成员](shadcn-api.md#combobox)

by、renderValue 支持自定义比较和当前值渲染。查询失焦清空与模型清空独立。标题显示为悬停提示，关联说明映射到原生语义树，焦点事件来自触发器。

| 类别 | 映射 | 部分 | 平台差异 | 待补 |
| --- | --- | --- | --- | --- |
| 属性 | <code>resetSearchTermOnBlur</code> <code>by</code> <code>renderValue</code> <code>title</code> <code>aria-label</code> <code>resetModelValueOnClear</code> | <code>aria-describedby</code> <code>aria-errormessage</code> <code>aria-invalid</code> <code>aria-labelledby</code> | — | — |
| 事件 | <code>focus</code> <code>blur</code> | — | — | — |
| 插槽 | <code>value</code> | — | — | — |

## OptionGroup

[Vue 文档](https://shadcn.icecreamqaq.com/components/combobox.html#signatures) · [完整成员](shadcn-api.md#combobox)

renderLabel 自定义分组标题，组禁用向下传递。

| 类别 | 映射 | 部分 | 平台差异 | 待补 |
| --- | --- | --- | --- | --- |
| 插槽 | <code>label</code> | — | — | — |

## Command

[Vue 文档](https://shadcn.icecreamqaq.com/components/command.html#signatures) · [完整成员](shadcn-api.md#command)

支持方向键、替换与切换两种选择策略、by、搜索框保焦、非法选择、进入焦点和离开回调。

| 类别 | 映射 | 部分 | 平台差异 | 待补 |
| --- | --- | --- | --- | --- |
| 属性 | <code>orientation</code> <code>selectionBehavior</code> <code>by</code> <code>keepFocusOnValueChange</code> | — | — | — |
| 事件 | <code>invalid</code> <code>entryFocus</code> <code>leave</code> | — | — | — |

## CommandDialog

[Vue 文档](https://shadcn.icecreamqaq.com/components/command.html#signatures) · [完整成员](shadcn-api.md#command)

单选和多选共用 Command 的搜索、焦点、方向、比较、选项、空状态与高亮接口，Dialog 控制默认打开、卸载和自动聚焦。

| 类别 | 映射 | 部分 | 平台差异 | 待补 |
| --- | --- | --- | --- | --- |
| 属性 | <code>defaultOpen</code> <code>unmountOnHide</code> <code>defaultSearch</code> <code>ariaLabel</code> <code>autoFocus</code> <code>renderOption</code> <code>defaultValue</code> <code>multiple</code> <code>max</code> <code>orientation</code> <code>disabled</code> <code>selectionBehavior</code> <code>highlightOnHover</code> <code>loop</code> <code>by</code> <code>keepFocusOnValueChange</code> | — | — | — |
| 事件 | <code>invalid</code> <code>highlight</code> <code>update:search</code> <code>entryFocus</code> <code>leave</code> | — | — | — |
| 插槽 | <code>option</code> <code>empty</code> | — | — | — |

## CommandGroup

[Vue 文档](https://shadcn.icecreamqaq.com/components/command.html#signatures) · [完整成员](shadcn-api.md#command)

heading、separator、disabled 和 renderLabel 配置分组标题、分隔线与整组禁用。

| 类别 | 映射 | 部分 | 平台差异 | 待补 |
| --- | --- | --- | --- | --- |
| 属性 | <code>heading</code> <code>separator</code> <code>disabled</code> | — | — | — |
| 插槽 | <code>label</code> | — | — | — |

## CommandItem

[Vue 文档](https://shadcn.icecreamqaq.com/components/command.html#signatures) · [完整成员](shadcn-api.md#command)

onSelect 返回原始业务值，beforeSelect 可阻止选择，renderShortcut 替换快捷键。

| 类别 | 映射 | 部分 | 平台差异 | 待补 |
| --- | --- | --- | --- | --- |
| 事件 | <code>select</code> | — | — | — |
| 插槽 | <code>shortcut</code> | — | — | — |

## ConfigProvider

[Vue 文档](https://shadcn.icecreamqaq.com/components/config-provider.html#signatures) · [完整成员](shadcn-api.md#config-provider)

translations 支持原始英文键、组件键、messages 和 reka 字典。可按键覆盖上层语言包，translate 可接入应用的翻译函数。

| 类别 | 映射 | 部分 | 平台差异 | 待补 |
| --- | --- | --- | --- | --- |
| 属性 | <code>translations</code> | — | — | — |

## ContextMenu

[Vue 文档](https://shadcn.icecreamqaq.com/components/context-menu.html#signatures) · [完整成员](shadcn-api.md#context-menu)

renderLabel 设置每项展示，renderTrigger 提供触发区内容与展开状态。contentProps 配置原生面板。 contentProps 支持 ContentAttributes、焦点目标、自动尺寸、锚点选项以及关闭前后回调。

| 类别 | 映射 | 部分 | 平台差异 | 待补 |
| --- | --- | --- | --- | --- |
| 属性 | <code>contentProps</code> <code>renderLabel</code> | — | — | — |
| 插槽 | <code>default</code> | — | — | — |

## MenuGroup

[Vue 文档](https://shadcn.icecreamqaq.com/components/context-menu.html#signatures) · [完整成员](shadcn-api.md#context-menu)

value 标识分组，defaultValue 和 modelValue 决定单选组的选中项。支持禁用和标题插槽。

| 类别 | 映射 | 部分 | 平台差异 | 待补 |
| --- | --- | --- | --- | --- |
| 属性 | <code>value</code> <code>type</code> <code>modelValue</code> <code>defaultValue</code> <code>disabled</code> | — | — | — |
| 事件 | <code>update:modelValue</code> | — | — | — |
| 插槽 | <code>label</code> | — | — | — |

## MenuItem

[Vue 文档](https://shadcn.icecreamqaq.com/components/context-menu.html#signatures) · [完整成员](shadcn-api.md#context-menu)

MenuItemType 提供普通项、勾选项和分隔线。checkedState 绑定三态，checked 绑定布尔值。支持链接、危险状态、激活标记、可取消选择、标题、内容、快捷键与子项。

| 类别 | 映射 | 部分 | 平台差异 | 待补 |
| --- | --- | --- | --- | --- |
| 属性 | <code>content</code> <code>type</code> <code>checked</code> <code>defaultChecked</code> <code>href</code> <code>variant</code> <code>active</code> | — | — | — |
| 事件 | <code>select</code> <code>update:checked</code> | — | — | — |
| 插槽 | <code>shortcut</code> <code>content</code> <code>children</code> | — | — | — |

## SubMenu

[Vue 文档](https://shadcn.icecreamqaq.com/components/context-menu.html#signatures) · [完整成员](shadcn-api.md#context-menu)

树菜单与弹出菜单均支持受控及初始展开、禁用、标题、子项和展开内容。子级在菜单内展开。

| 类别 | 映射 | 部分 | 平台差异 | 待补 |
| --- | --- | --- | --- | --- |
| 属性 | <code>content</code> <code>disabled</code> <code>open</code> <code>defaultOpen</code> | — | — | — |
| 事件 | <code>update:open</code> | — | — | — |
| 插槽 | <code>label</code> <code>content</code> | — | — | — |

## DataTable

[Vue 文档](https://shadcn.icecreamqaq.com/components/data-table.html#signatures) · [完整成员](shadcn-api.md#data-table)

通过 TableScope、content 和 renderOverflow 提供列声明、额外内容和单元格作用域提示。stickyHeader 固定整个表头区。

| 类别 | 映射 | 部分 | 平台差异 | 待补 |
| --- | --- | --- | --- | --- |
| 属性 | <code>stickyHeader</code> | — | — | — |
| 插槽 | <code>default</code> <code>overflow</code> | — | — | — |

## TableColumn

[Vue 文档](https://shadcn.icecreamqaq.com/components/data-table.html#signatures) · [完整成员](shadcn-api.md#data-table)

prop 使用类型化取值函数，children 和 TableColumnGroup 声明多层表头。fixedSide 支持左右及逻辑首尾固定，测量原生文字宽度判断溢出。

| 类别 | 映射 | 部分 | 平台差异 | 待补 |
| --- | --- | --- | --- | --- |
| 属性 | <code>prop</code> <code>children</code> <code>fixed</code> <code>showOverflowTooltip</code> | — | — | — |
| 插槽 | <code>overflow</code> <code>columns</code> | — | — | — |

## DateRangePicker

[Vue 文档](https://shadcn.icecreamqaq.com/components/date-picker.html#signatures) · [完整成员](shadcn-api.md#date-picker)

defaultValue 使用两项可空日期，支持独立控制起止值，renderShortcut 接收 DateShortcut。

| 类别 | 映射 | 部分 | 平台差异 | 待补 |
| --- | --- | --- | --- | --- |
| 属性 | <code>defaultValue</code> | — | — | — |
| 插槽 | <code>shortcut</code> | — | — | — |

## Dialog

[Vue 文档](https://shadcn.icecreamqaq.com/components/dialog.html#signatures) · [完整成员](shadcn-api.md#dialog)

contentProps 可配置原生面板大小、焦点、布局和关闭行为。 contentProps 支持 ContentAttributes、焦点目标、自动尺寸、锚点选项以及关闭前后回调。

| 类别 | 映射 | 部分 | 平台差异 | 待补 |
| --- | --- | --- | --- | --- |
| 属性 | <code>contentProps</code> | — | — | — |

## Drawer

[Vue 文档](https://shadcn.icecreamqaq.com/components/drawer.html#signatures) · [完整成员](shadcn-api.md#drawer)

snapPoints 接收数值比例、像素以及 px、rem 字符串。无效长度会被过滤。activeSnapLength 保留单位，支持逐级吸附。 contentProps 支持 ContentAttributes、焦点目标、自动尺寸、锚点选项以及关闭前后回调。

| 类别 | 映射 | 部分 | 平台差异 | 待补 |
| --- | --- | --- | --- | --- |
| 属性 | <code>snapPoints</code> <code>contentProps</code> | — | — | — |

## DropdownMenu

[Vue 文档](https://shadcn.icecreamqaq.com/components/dropdown-menu.html#signatures) · [完整成员](shadcn-api.md#dropdown-menu)

renderTrigger 和 renderLabel 提供触发器及选项内容。contentProps 配置原生面板。 contentProps 支持 ContentAttributes、焦点目标、自动尺寸、锚点选项以及关闭前后回调。

| 类别 | 映射 | 部分 | 平台差异 | 待补 |
| --- | --- | --- | --- | --- |
| 属性 | <code>contentProps</code> <code>renderLabel</code> | — | — | — |
| 插槽 | <code>default</code> | — | — | — |

## Empty

[Vue 文档](https://shadcn.icecreamqaq.com/components/empty.html#signatures) · [完整成员](shadcn-api.md#empty)

使用 MediaVariant.Icon 展示带背景的图标。

| 类别 | 映射 | 部分 | 平台差异 | 待补 |
| --- | --- | --- | --- | --- |
| 属性 | <code>mediaVariant</code> | — | — | — |

## FieldSet

[Vue 文档](https://shadcn.icecreamqaq.com/components/field.html#signatures) · [完整成员](shadcn-api.md#field)

orientation 支持水平、垂直和 responsive 自适应。只传 labelWidth 时默认响应式，按字段组内容宽度 448 逻辑像素切换。

| 类别 | 映射 | 部分 | 平台差异 | 待补 |
| --- | --- | --- | --- | --- |
| 属性 | <code>labelWidth</code> <code>orientation</code> | — | — | — |
| 插槽 | <code>legend</code> | — | — | — |

## Form

[Vue 文档](https://shadcn.icecreamqaq.com/components/form.html#signatures) · [完整成员](shadcn-api.md#form)

validationSchema 接受类型化验证器。fieldErrors 按字段名分发错误，asyncSchema 通过 ValidationRequest 完成校验，旧结果会失效。keepValues 可恢复字段状态。

| 类别 | 映射 | 部分 | 平台差异 | 待补 |
| --- | --- | --- | --- | --- |
| 属性 | <code>defaultValue</code> <code>validationSchema</code> <code>keepValues</code> | — | — | — |
| 事件 | <code>update:modelValue</code> | — | — | — |

## FormField

[Vue 文档](https://shadcn.icecreamqaq.com/components/form.html#signatures) · [完整成员](shadcn-api.md#form)

rules 支持类型化规则列表，rules(spec) 可转换字符串和字典。asyncRule 支持异步验证与失效处理，bails 控制首次失败停止。

| 类别 | 映射 | 部分 | 平台差异 | 待补 |
| --- | --- | --- | --- | --- |
| 属性 | <code>modelValue</code> <code>defaultValue</code> <code>rules</code> <code>uncheckedValue</code> <code>validateOnModelUpdate</code> <code>keepValue</code> | — | — | — |
| 事件 | <code>update:modelValue</code> | — | — | — |

## FormFieldArray

[Vue 文档](https://shadcn.icecreamqaq.com/components/form.html#signatures) · [完整成员](shadcn-api.md#form)

FieldArray(name) 提供追加、移动、更新和移除。列表由父级属性持有。

| 类别 | 映射 | 部分 | 平台差异 | 待补 |
| --- | --- | --- | --- | --- |
| 属性 | <code>name</code> | — | — | — |

## HoverCard

[Vue 文档](https://shadcn.icecreamqaq.com/components/hover-card.html#signatures) · [完整成员](shadcn-api.md#hover-card)

contentProps 配置面板和悬停行为。 contentProps 支持 ContentAttributes、焦点目标、自动尺寸、锚点选项以及关闭前后回调。

| 类别 | 映射 | 部分 | 平台差异 | 待补 |
| --- | --- | --- | --- | --- |
| 属性 | <code>contentProps</code> | — | — | — |

## ImageViewer

[Vue 文档](https://shadcn.icecreamqaq.com/components/image-viewer.html#signatures) · [完整成员](shadcn-api.md#image-viewer)

defaultImages 传图片源列表，imageItems 传 ViewerImage 列表并保留 alt、key。renderThumbnail 和 renderImage 分别接收图片源或完整图片对象以及索引。点击缩略图打开对应图片。

| 类别 | 映射 | 部分 | 平台差异 | 待补 |
| --- | --- | --- | --- | --- |
| 属性 | <code>defaultImages</code> | — | — | — |
| 插槽 | <code>thumbnail</code> | — | — | — |

## InputOtp

[Vue 文档](https://shadcn.icecreamqaq.com/components/input-otp.html#signatures) · [完整成员](shadcn-api.md#input-otp)

PinType 使用 InputType，按 type 和 mask 设置键盘及遮挡。保留数字过滤、分组、格宽高、renderCell 和 renderSeparator。

| 类别 | 映射 | 部分 | 平台差异 | 待补 |
| --- | --- | --- | --- | --- |
| 属性 | <code>textAlign</code> <code>containerClass</code> <code>height</code> <code>size</code> <code>type</code> <code>value</code> <code>width</code> | — | — | — |
| 插槽 | <code>separator</code> <code>cell</code> | — | — | — |

## Input

[Vue 文档](https://shadcn.icecreamqaq.com/components/input.html#signatures) · [完整成员](shadcn-api.md#input)

size 使用宿主测得的 0 字形宽度，缺少测量器时回退到字体估算，width 优先。InputType 设置键盘、格式校验、掩码、日期时间与 RGB 编辑器及方向键步进。renderControl 可替换编辑区。

| 类别 | 映射 | 部分 | 平台差异 | 待补 |
| --- | --- | --- | --- | --- |
| 属性 | <code>size</code> <code>type</code> <code>value</code> <code>height</code> <code>width</code> | — | — | — |
| 插槽 | <code>control</code> | — | — | — |

## Item

[Vue 文档](https://shadcn.icecreamqaq.com/components/item.html#signatures) · [完整成员](shadcn-api.md#item)

variant、size 和 mediaVariant 控制描边、柔和背景、紧凑排版以及媒体类型。

| 类别 | 映射 | 部分 | 平台差异 | 待补 |
| --- | --- | --- | --- | --- |
| 属性 | <code>variant</code> <code>size</code> <code>mediaVariant</code> | — | — | — |

## Marker

[Vue 文档](https://shadcn.icecreamqaq.com/components/marker.html#signatures) · [完整成员](shadcn-api.md#marker)

MarkerVariant 提供普通、分隔和边框样式。

| 类别 | 映射 | 部分 | 平台差异 | 待补 |
| --- | --- | --- | --- | --- |
| 属性 | <code>variant</code> | — | — | — |

## Menu

[Vue 文档](https://shadcn.icecreamqaq.com/components/menu.html#signatures) · [完整成员](shadcn-api.md#menu)

支持 Option 列表及 children 树、标签、图标、徽标、操作和内容插槽。菜单由业务值标识。

| 类别 | 映射 | 部分 | 平台差异 | 待补 |
| --- | --- | --- | --- | --- |
| 属性 | <code>options</code> | — | — | — |

## Menubar

[Vue 文档](https://shadcn.icecreamqaq.com/components/menubar.html#signatures) · [完整成员](shadcn-api.md#menubar)

每个顶层 Option 创建单独的 DropdownMenu，MenuOptions 支持分组、单选、勾选、分隔线与递归子菜单。modelValue 表示顶层项，onSelect 返回选中项。

| 类别 | 映射 | 部分 | 平台差异 | 待补 |
| --- | --- | --- | --- | --- |
| 属性 | <code>modelValue</code> <code>unmountOnHide</code> <code>options</code> <code>renderLabel</code> | — | — | — |
| 事件 | <code>select</code> <code>update:modelValue</code> | — | — | — |
| 插槽 | <code>label</code> | — | — | — |

## MessageScroller

[Vue 文档](https://shadcn.icecreamqaq.com/components/message-scroller.html#signatures) · [完整成员](shadcn-api.md#message-scroller)

viewportProps 和 contentProps 配置样式。viewportAttributes、contentAttributes 和 spacerAttributes 分别控制视口、内容和占位元素的标识、语义、事件与样式。

| 类别 | 映射 | 部分 | 平台差异 | 待补 |
| --- | --- | --- | --- | --- |
| 属性 | <code>scrollPreviousItemPeek</code> <code>viewportProps</code> <code>contentProps</code> | — | — | — |

## MessageScrollerButton

[Vue 文档](https://shadcn.icecreamqaq.com/components/message-scroller.html#signatures) · [完整成员](shadcn-api.md#message-scroller)

direction 选择起点或终点。behavior 支持平滑或立即滚动，尾部插槽可替换内置箭头。

| 类别 | 映射 | 部分 | 平台差异 | 待补 |
| --- | --- | --- | --- | --- |
| 属性 | <code>direction</code> <code>behavior</code> | — | — | — |
| 插槽 | <code>default</code> | — | — | — |

## MessageScrollerItem

[Vue 文档](https://shadcn.icecreamqaq.com/components/message-scroller.html#signatures) · [完整成员](shadcn-api.md#message-scroller)

messageId 配合 scrollAnchor 注册消息，供滚动区报告可见消息和当前锚点。

| 类别 | 映射 | 部分 | 平台差异 | 待补 |
| --- | --- | --- | --- | --- |
| 属性 | <code>scrollAnchor</code> | — | — | — |

## MessageScrollerProvider

[Vue 文档](https://shadcn.icecreamqaq.com/components/message-scroller.html#signatures) · [完整成员](shadcn-api.md#message-scroller)

受控 scrollPosition 支持 ScrollPosition.Start、End、LastAnchor、At(偏移)，手动滚动会回写端点或偏移。原有 Float 模型仍可使用。

| 类别 | 映射 | 部分 | 平台差异 | 待补 |
| --- | --- | --- | --- | --- |
| 属性 | <code>autoScroll</code> <code>defaultScrollPosition</code> <code>scrollPosition</code> <code>scrollEdgeThreshold</code> <code>scrollPreviousItemPeek</code> <code>scrollMargin</code> | — | — | — |
| 事件 | <code>update:scrollPosition</code> | — | — | — |
| 插槽 | <code>default</code> | — | — | — |

## Message

[Vue 文档](https://shadcn.icecreamqaq.com/components/message.html#signatures) · [完整成员](shadcn-api.md#message)

align 控制起始端或末端。保留 end 简写。

| 类别 | 映射 | 部分 | 平台差异 | 待补 |
| --- | --- | --- | --- | --- |
| 属性 | <code>align</code> | — | — | — |

## NavigationMenu

[Vue 文档](https://shadcn.icecreamqaq.com/components/navigation-menu.html#signatures) · [完整成员](shadcn-api.md#navigation-menu)

viewport 选择共享内容区或就地展示，renderContent 可接收选项，unmountOnHide 控制隐藏内容的生命周期。

| 类别 | 映射 | 部分 | 平台差异 | 待补 |
| --- | --- | --- | --- | --- |
| 属性 | <code>viewport</code> | — | — | — |
| 插槽 | <code>content</code> | — | — | — |

## NumberField

[Vue 文档](https://shadcn.icecreamqaq.com/components/number-field.html#signatures) · [完整成员](shadcn-api.md#number-field)

NumberFormatOptions 提供整数、小数和有效位数、舍入、分组、符号、货币、百分比、单位、科学、工程和紧凑格式以及反向解析。特殊地区规则可通过 formatValue、parseValue 覆盖。

| 类别 | 映射 | 部分 | 平台差异 | 待补 |
| --- | --- | --- | --- | --- |
| 属性 | <code>formatOptions</code> <code>inputProps</code> | — | — | — |

## Pagination

[Vue 文档](https://shadcn.icecreamqaq.com/components/pagination.html#signatures) · [完整成员](shadcn-api.md#pagination)

renderPage(page, active) 和 renderEllipsis(index) 分别渲染页码和省略项。按页命名的插槽优先。

| 类别 | 映射 | 部分 | 平台差异 | 待补 |
| --- | --- | --- | --- | --- |
| 插槽 | <code>page</code> <code>ellipsis</code> | — | — | — |

## PinInput

[Vue 文档](https://shadcn.icecreamqaq.com/components/pin-input.html#signatures) · [完整成员](shadcn-api.md#pin-input)

PinType 切换数字、文本、密码。renderCell 提供索引、显示字符、占位和焦点，renderSeparator 按分组调用。

| 类别 | 映射 | 部分 | 平台差异 | 待补 |
| --- | --- | --- | --- | --- |
| 属性 | <code>type</code> | — | — | — |
| 插槽 | <code>separator</code> <code>cell</code> | — | — | — |

## Popover

[Vue 文档](https://shadcn.icecreamqaq.com/components/popover.html#signatures) · [完整成员](shadcn-api.md#popover)

contentProps 可定制面板尺寸、位置、外部点击和焦点。 contentProps 支持 ContentAttributes、焦点目标、自动尺寸、锚点选项以及关闭前后回调。

| 类别 | 映射 | 部分 | 平台差异 | 待补 |
| --- | --- | --- | --- | --- |
| 属性 | <code>contentProps</code> | — | — | — |

## Popconfirm

[Vue 文档](https://shadcn.icecreamqaq.com/components/popover.html#signatures) · [完整成员](shadcn-api.md#popover)

contentProps 在锚定确认框上配置原生面板。 contentProps 支持 ContentAttributes、焦点目标、自动尺寸、锚点选项以及关闭前后回调。

| 类别 | 映射 | 部分 | 平台差异 | 待补 |
| --- | --- | --- | --- | --- |
| 属性 | <code>contentProps</code> | — | — | — |

## Progress

[Vue 文档](https://shadcn.icecreamqaq.com/components/progress.html#signatures) · [完整成员](shadcn-api.md#progress)

支持成功、警告、信息、危险和异常状态。renderValue 接收值、上限、百分比和状态。

| 类别 | 映射 | 部分 | 平台差异 | 待补 |
| --- | --- | --- | --- | --- |
| 属性 | <code>status</code> | — | — | — |
| 插槽 | <code>default</code> | — | — | — |

## Questionnaire

[Vue 文档](https://shadcn.icecreamqaq.com/components/questionnaire.html#signatures) · [完整成员](shadcn-api.md#questionnaire)

items 或 QuestionnaireItem 声明题目，shortcutMode 选择字母、数字或关闭。QuestionSlots 提供标题、说明、输入和选项插槽。onAnswers 返回带状态的答案列表。

| 类别 | 映射 | 部分 | 平台差异 | 待补 |
| --- | --- | --- | --- | --- |
| 属性 | <code>items</code> <code>shortcuts</code> | — | — | — |
| 插槽 | <code>title</code> <code>description</code> <code>input</code> <code>choice</code> | — | — | — |

## QuestionnaireChoice

[Vue 文档](https://shadcn.icecreamqaq.com/components/questionnaire.html#signatures) · [完整成员](shadcn-api.md#questionnaire)

value 保存提交值，content 收到选中状态，列表项的 renderChoice 收到完整 ChoiceScope。

| 类别 | 映射 | 部分 | 平台差异 | 待补 |
| --- | --- | --- | --- | --- |
| 属性 | <code>value</code> | — | — | — |
| 插槽 | <code>default</code> | — | — | — |

## QuestionnaireInput

[Vue 文档](https://shadcn.icecreamqaq.com/components/questionnaire.html#signatures) · [完整成员](shadcn-api.md#questionnaire)

与 Input 共用 InputType、软键盘选项、遮挡、格式校验、日期和时间编辑器。

| 类别 | 映射 | 部分 | 平台差异 | 待补 |
| --- | --- | --- | --- | --- |
| 属性 | <code>type</code> | — | — | — |

## QuestionnaireItem

[Vue 文档](https://shadcn.icecreamqaq.com/components/questionnaire.html#signatures) · [完整成员](shadcn-api.md#questionnaire)

onUpdateStatus 观察输入、有效选项、外部模型、跳过和自定义正文中的原生控件，状态改变时才触发。验证结果使用独立回调。

| 类别 | 映射 | 部分 | 平台差异 | 待补 |
| --- | --- | --- | --- | --- |
| 属性 | <code>label</code> <code>choices</code> <code>inputProps</code> <code>invalid</code> <code>multiple</code> <code>skipped</code> | — | — | — |
| 事件 | <code>update:status</code> | — | — | — |
| 插槽 | <code>label</code> <code>error</code> <code>input</code> <code>choice</code> | — | — | — |

## RadioButton

[Vue 文档](https://shadcn.icecreamqaq.com/components/radio-group.html#signatures) · [完整成员](shadcn-api.md#radio-group)

RadioGroupScope.RadioButton 的 onSelect 可独立于组值变更接收激活事件。

| 类别 | 映射 | 部分 | 平台差异 | 待补 |
| --- | --- | --- | --- | --- |
| 事件 | <code>select</code> | — | — | — |

## RangeCalendar

[Vue 文档](https://shadcn.icecreamqaq.com/components/range-calendar.html#signatures) · [完整成员](shadcn-api.md#range-calendar)

preventDeselect 限制取消已选日期，renderHeading 自定义月份标题，支持自定义日期单元格。

| 类别 | 映射 | 部分 | 平台差异 | 待补 |
| --- | --- | --- | --- | --- |
| 属性 | <code>preventDeselect</code> | — | — | — |
| 插槽 | <code>calendar-heading</code> | — | — | — |

## ResizablePanelGroup

[Vue 文档](https://shadcn.icecreamqaq.com/components/resizable.html#signatures) · [完整成员](shadcn-api.md#resizable)

layout、defaultLayout 和 PanelStorage 使用同一尺寸向量。扣除分隔柄后统一计算，支持拖动、键盘、外部模型和容器缩放。

| 类别 | 映射 | 部分 | 平台差异 | 待补 |
| --- | --- | --- | --- | --- |
| 属性 | <code>storage</code> <code>handleProps</code> <code>layout</code> <code>defaultLayout</code> | — | — | — |
| 插槽 | <code>default</code> | — | — | — |

## ResizableHandle

[Vue 文档](https://shadcn.icecreamqaq.com/components/resizable.html#signatures) · [完整成员](shadcn-api.md#resizable)

tabIndex 影响键盘顺序。hitAreaMargins 按逻辑像素扩展点击区域，未按触摸和鼠标区分两套边距。

| 类别 | 映射 | 部分 | 平台差异 | 待补 |
| --- | --- | --- | --- | --- |
| 属性 | <code>tabindex</code> | <code>hitAreaMargins</code> | — | — |

## ResizablePanel

[Vue 文档](https://shadcn.icecreamqaq.com/components/resizable.html#signatures) · [完整成员](shadcn-api.md#resizable)

sizeUnit 指定像素或百分比，按 order 排列。包括末项在内的每块面板都支持独立折叠、展开、恢复尺寸和回调。Shift + Enter 操作分隔柄后一块。

| 类别 | 映射 | 部分 | 平台差异 | 待补 |
| --- | --- | --- | --- | --- |
| 属性 | <code>order</code> <code>sizeUnit</code> | — | — | — |
| 事件 | <code>collapse</code> <code>expand</code> | — | — | — |

## Select

[Vue 文档](https://shadcn.icecreamqaq.com/components/select.html#signatures) · [完整成员](shadcn-api.md#select)

by 接受值比较函数，renderValue 接收选项列表。nullableValue 用于空表单提交，clearValue 用于清空模型。title 提供悬停提示，标签、说明与错误文本通过原生语义树提供，未复刻浏览器 ARIA 关系图。 contentProps 支持 ContentAttributes、焦点目标、自动尺寸、锚点选项以及关闭前后回调。

| 类别 | 映射 | 部分 | 平台差异 | 待补 |
| --- | --- | --- | --- | --- |
| 属性 | <code>nullableValue</code> <code>by</code> <code>renderValue</code> <code>title</code> <code>aria-label</code> <code>contentProps</code> | <code>aria-describedby</code> <code>aria-errormessage</code> <code>aria-invalid</code> <code>aria-labelledby</code> | — | — |
| 事件 | <code>focus</code> <code>blur</code> | — | — | — |
| 插槽 | <code>value</code> | — | — | — |

## Sheet

[Vue 文档](https://shadcn.icecreamqaq.com/components/sheet.html#signatures) · [完整成员](shadcn-api.md#sheet)

contentProps 可配置停靠侧、尺寸、焦点和关闭行为。 contentProps 支持 ContentAttributes、焦点目标、自动尺寸、锚点选项以及关闭前后回调。

| 类别 | 映射 | 部分 | 平台差异 | 待补 |
| --- | --- | --- | --- | --- |
| 属性 | <code>contentProps</code> | — | — | — |

## Sidebar

[Vue 文档](https://shadcn.icecreamqaq.com/components/sidebar.html#signatures) · [完整成员](shadcn-api.md#sidebar)

Side 和 SidebarVariant 控制方向与常规、悬浮、内嵌样式。content 替换侧栏内容。

| 类别 | 映射 | 部分 | 平台差异 | 待补 |
| --- | --- | --- | --- | --- |
| 属性 | <code>side</code> <code>variant</code> | — | — | — |
| 插槽 | <code>content</code> | — | — | — |

## SidebarGroup

[Vue 文档](https://shadcn.icecreamqaq.com/components/sidebar.html#signatures) · [完整成员](shadcn-api.md#sidebar)

支持 renderLabel、action 和内容插槽。

| 类别 | 映射 | 部分 | 平台差异 | 待补 |
| --- | --- | --- | --- | --- |
| 插槽 | <code>label</code> <code>content</code> | — | — | — |

## SidebarMenuItem

[Vue 文档](https://shadcn.icecreamqaq.com/components/sidebar.html#signatures) · [完整成员](shadcn-api.md#sidebar)

支持传入 Option 或声明图标、标签、操作、子项、提示内容和选择回调。

| 类别 | 映射 | 部分 | 平台差异 | 待补 |
| --- | --- | --- | --- | --- |
| 属性 | <code>option</code> <code>tooltip</code> <code>icon</code> | — | — | — |
| 事件 | <code>select</code> | — | — | — |
| 插槽 | <code>tooltip</code> <code>icon</code> <code>label</code> <code>default</code> <code>action</code> <code>children</code> | — | — | — |

## SidebarProvider

[Vue 文档](https://shadcn.icecreamqaq.com/components/sidebar.html#signatures) · [完整成员](shadcn-api.md#sidebar)

既可绑定 open，也可用 defaultOpen 初始化本地侧栏状态，主内容插槽获得属性引用。

| 类别 | 映射 | 部分 | 平台差异 | 待补 |
| --- | --- | --- | --- | --- |
| 属性 | <code>defaultOpen</code> | — | — | — |

## SidebarTrigger

[Vue 文档](https://shadcn.icecreamqaq.com/components/sidebar.html#signatures) · [完整成员](shadcn-api.md#sidebar)

type 和 value 配置原生按钮行为及提交值。

| 类别 | 映射 | 部分 | 平台差异 | 待补 |
| --- | --- | --- | --- | --- |
| 属性 | <code>type</code> <code>value</code> | — | — | — |

## Slider

[Vue 文档](https://shadcn.icecreamqaq.com/components/slider.html#signatures) · [完整成员](shadcn-api.md#slider)

ThumbAlignment.Contain 限制滑块在轨道内，Overflow 允许中心到达端点。单值和多值共用。

| 类别 | 映射 | 部分 | 平台差异 | 待补 |
| --- | --- | --- | --- | --- |
| 属性 | <code>thumbAlignment</code> | — | — | — |

## Toaster

[Vue 文档](https://shadcn.icecreamqaq.com/components/sonner.html#signatures) · [完整成员](shadcn-api.md#sonner)

toastOptions 设置通知默认值及标题、说明、动作、取消、样式和关闭按钮。ToastMessage 可逐条覆盖。支持队列、堆叠、同标识更新及移除。

| 类别 | 映射 | 部分 | 平台差异 | 待补 |
| --- | --- | --- | --- | --- |
| 属性 | <code>theme</code> <code>position</code> <code>closeButtonPosition</code> <code>toastOptions</code> <code>swipeDirections</code> <code>icons</code> <code>containerAriaLabel</code> | — | — | — |

## Stepper

[Vue 文档](https://shadcn.icecreamqaq.com/components/stepper.html#signatures) · [完整成员](shadcn-api.md#stepper)

Option 列表与 StepsScope.StepperItem 均能指定图标、标题、说明、完成状态和自定义内容。

| 类别 | 映射 | 部分 | 平台差异 | 待补 |
| --- | --- | --- | --- | --- |
| 属性 | <code>items</code> | — | — | — |
| 插槽 | <code>title</code> | — | — | — |

## StepperItem

[Vue 文档](https://shadcn.icecreamqaq.com/components/stepper.html#signatures) · [完整成员](shadcn-api.md#stepper)

自定义主体接收 StepScope，激活与完成状态变化时局部刷新。

| 类别 | 映射 | 部分 | 平台差异 | 待补 |
| --- | --- | --- | --- | --- |
| 插槽 | <code>default</code> | — | — | — |

## Switch

[Vue 文档](https://shadcn.icecreamqaq.com/components/switch.html#signatures) · [完整成员](shadcn-api.md#switch)

value 提供表单提交值。beforeChange 和 beforeChangeAsync 可同步或异步拒绝切换。原生实现支持 Task 及异常回调。

| 类别 | 映射 | 部分 | 平台差异 | 待补 |
| --- | --- | --- | --- | --- |
| 属性 | <code>value</code> <code>beforeChange</code> | — | — | — |

## Table

[Vue 文档](https://shadcn.icecreamqaq.com/components/table.html#signatures) · [完整成员](shadcn-api.md#table)

TableScope、content 和 renderOverflow 提供列声明、额外内容和溢出提示。stickyHeader 包含分组标题。

| 类别 | 映射 | 部分 | 平台差异 | 待补 |
| --- | --- | --- | --- | --- |
| 属性 | <code>stickyHeader</code> | — | — | — |
| 插槽 | <code>default</code> <code>overflow</code> | — | — | — |

## TagsInput

[Vue 文档](https://shadcn.icecreamqaq.com/components/tags-input.html#signatures) · [完整成员](shadcn-api.md#tags-input)

addOnTab 提交输入值，inputProps 设置编辑器的属性和自定义行为。

| 类别 | 映射 | 部分 | 平台差异 | 待补 |
| --- | --- | --- | --- | --- |
| 属性 | <code>addOnTab</code> <code>inputProps</code> | — | — | — |

## Textarea

[Vue 文档](https://shadcn.icecreamqaq.com/components/textarea.html#signatures) · [完整成员](shadcn-api.md#textarea)

value、cols、minRows 和 maxRows 控制初始值、宽度和行数。使用宿主测量器计算自动换行，renderControl 提供 ControlBinding。

| 类别 | 映射 | 部分 | 平台差异 | 待补 |
| --- | --- | --- | --- | --- |
| 属性 | <code>value</code> <code>cols</code> <code>autosize</code> | — | — | — |
| 插槽 | <code>control</code> | — | — | — |

## Toast

[Vue 文档](https://shadcn.icecreamqaq.com/components/toast.html#signatures) · [完整成员](shadcn-api.md#toast)

ToastData 提供静态预设，ToastMessage 可动态更新、暂停、继续、关闭及观察剩余时间。Loading 期间不自动关闭。type 仍缺少系统播报优先级。

| 类别 | 映射 | 部分 | 平台差异 | 待补 |
| --- | --- | --- | --- | --- |
| 属性 | <code>variant</code> <code>forceMount</code> <code>toast</code> | <code>type</code> | — | — |

## ToastToaster

[Vue 文档](https://shadcn.icecreamqaq.com/components/toast.html#signatures) · [完整成员](shadcn-api.md#toast)

ToastManager 接收并排队通知。支持 label、swipeDirection、limit 和自定义内容，管理器在挂载时绑定并在卸载时释放。

| 类别 | 映射 | 部分 | 平台差异 | 待补 |
| --- | --- | --- | --- | --- |
| 属性 | <code>label</code> <code>swipeDirection</code> <code>limit</code> <code>toastManager</code> | — | — | — |
| 插槽 | <code>default</code> | — | — | — |

## ToggleGroup

[Vue 文档](https://shadcn.icecreamqaq.com/components/toggle-group.html#signatures) · [完整成员](shadcn-api.md#toggle-group)

GroupType.Single 和 Multiple 统一控制选择方式。业务模型使用键列表。

| 类别 | 映射 | 部分 | 平台差异 | 待补 |
| --- | --- | --- | --- | --- |
| 属性 | <code>type</code> | — | — | — |

## ToggleGroupItem

[Vue 文档](https://shadcn.icecreamqaq.com/components/toggle-group.html#signatures) · [完整成员](shadcn-api.md#toggle-group)

可按单项覆盖 variant 和 size，缺省使用组设置。

| 类别 | 映射 | 部分 | 平台差异 | 待补 |
| --- | --- | --- | --- | --- |
| 属性 | <code>variant</code> <code>size</code> | — | — | — |

## Tooltip

[Vue 文档](https://shadcn.icecreamqaq.com/components/tooltip.html#signatures) · [完整成员](shadcn-api.md#tooltip)

contentProps 配置原生气泡、悬停延时和样式。 contentProps 支持 ContentAttributes、焦点目标、自动尺寸、锚点选项以及关闭前后回调。

| 类别 | 映射 | 部分 | 平台差异 | 待补 |
| --- | --- | --- | --- | --- |
| 属性 | <code>contentProps</code> | — | — | — |

## TraceLine

[Vue 文档](https://shadcn.icecreamqaq.com/components/trace.html#signatures) · [完整成员](shadcn-api.md#trace)

open 可双向绑定。状态图标区分运行、错误与等待，renderTitle 和 renderDescription 替换标题和说明。

| 类别 | 映射 | 部分 | 平台差异 | 待补 |
| --- | --- | --- | --- | --- |
| 属性 | <code>open</code> <code>status</code> | — | — | — |
| 插槽 | <code>title</code> <code>description</code> | — | — | — |

## Upload

[Vue 文档](https://shadcn.icecreamqaq.com/components/upload.html#signatures) · [完整成员](shadcn-api.md#upload)

accept 在系统对话框和选后校验两处生效。常用 MIME 与扩展名共用映射，未知 MIME 保留文件选择并交给 contentType 判断。支持取消和重试。

| 类别 | 映射 | 部分 | 平台差异 | 待补 |
| --- | --- | --- | --- | --- |
| 属性 | <code>accept</code> | — | — | — |

## Watermark

[Vue 文档](https://shadcn.icecreamqaq.com/components/watermark.html#signatures) · [完整成员](shadcn-api.md#watermark)

tileWidth 和 tileHeight 以逻辑像素定义平铺尺寸。根据容器或全屏区域动态调整行列数，每轴最多 128 格。

| 类别 | 映射 | 部分 | 平台差异 | 待补 |
| --- | --- | --- | --- | --- |
| 属性 | <code>tileWidth</code> <code>tileHeight</code> | — | — | — |
