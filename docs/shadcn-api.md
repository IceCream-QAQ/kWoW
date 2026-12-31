# Vue 0.7.1 与 WowUI 成员核对表

[组件索引](shadcn-components.md) · [341 项复核](shadcn-341.md) · [渲染对比](shadcn-render.md) · [接入说明](shadcn.md) · [原站](https://shadcn.icecreamqaq.com/components/)

按 78 页完整 API 表的原始成员名核对。跨页复用的子组件会在各自页面列出，汇总时按组件名称去重。共 128 个组件或子组件、1,871 个属性、636 个事件、382 个插槽。

“映射”表示存在对应行为或组合写法，包括 Kotlin 参数、C# 属性、命名插槽和原生事件。“部分”表示类型、作用范围或可选行为有差异。“平台差异”限于 DOM、Vue、浏览器或特定第三方运行时。“待补”为尚无对应实现的成员。这是源码核对结果，未对每个参数组合做穷举测试。

共用接口见 [Attributes.kt](../src/shadcn.kwow/Attributes.kt)。使用 .Configure 设置未展开为 Kotlin 参数的 CLR 属性，用 .Bind 跟踪变化。Vue 的 update 事件对应属性引用回写和更新回调，子项的作用域插槽可通过渲染函数或按索引命名的槽提供。

| 类别 | 映射 | 部分 | 平台差异 | 待补 | 总计 |
| --- | ---: | ---: | ---: | ---: | ---: |
| 属性 | 1095 | 229 | 547 | 0 | 1871 |
| 事件 | 311 | 117 | 208 | 0 | 636 |
| 插槽 | 382 | 0 | 0 | 0 | 382 |
| 合计 | 1788 | 346 | 755 | 0 | 2889 |

| 组件页 | 公开声明 |
| --- | --- |
| [accordion](#accordion) | Accordion · AccordionItem |
| [alert-dialog](#alert-dialog) | AlertDialog · DialogProvider |
| [alert](#alert) | Alert |
| [aspect-ratio](#aspect-ratio) | AspectRatio |
| [attachment](#attachment) | Attachment · AttachmentGroup |
| [avatar](#avatar) | Avatar |
| [badge](#badge) | Badge |
| [breadcrumb](#breadcrumb) | Breadcrumb · BreadcrumbItem |
| [bubble](#bubble) | Bubble |
| [button-group](#button-group) | ButtonGroup |
| [button](#button) | Button |
| [calendar](#calendar) | Calendar |
| [card](#card) | Card |
| [carousel](#carousel) | Carousel · CarouselItem |
| [chart](#chart) | ChartContainer · ChartCrosshair · ChartTooltip · ChartTooltipContent |
| [checkbox-group](#checkbox-group) | CheckboxGroup · CheckboxButton |
| [checkbox](#checkbox) | Checkbox · CheckboxButton · CheckboxGroup |
| [code-block](#code-block) | CodeBlock · CodeBlockCopyButton · CodeBlockLine · CodeBlockToken |
| [collapsible](#collapsible) | Collapsible |
| [combobox](#combobox) | Combobox · Option · OptionGroup |
| [command](#command) | Command · CommandDialog · CommandGroup · CommandItem |
| [config-provider](#config-provider) | ConfigProvider |
| [context-menu](#context-menu) | ContextMenu · MenuGroup · MenuItem · SubMenu |
| [data-table](#data-table) | DataTable · TableColumn |
| [date-picker](#date-picker) | DatePicker · DateRangePicker |
| [dialog](#dialog) | Dialog |
| [drawer](#drawer) | Drawer |
| [dropdown-menu](#dropdown-menu) | DropdownMenu · MenuGroup · MenuItem · SubMenu |
| [empty](#empty) | Empty |
| [field](#field) | Field · FieldSet |
| [form](#form) | Form · FormField · FormFieldArray |
| [hover-card](#hover-card) | HoverCard |
| [image-viewer](#image-viewer) | ImageViewer |
| [input-otp](#input-otp) | InputOtp |
| [input](#input) | Input |
| [item](#item) | Item · ItemGroup |
| [kbd](#kbd) | Kbd |
| [label](#label) | Label |
| [marker](#marker) | Marker |
| [menu](#menu) | Menu · MenuGroup · MenuItem · SubMenu |
| [menubar](#menubar) | Menubar · MenuGroup · MenuItem · SubMenu |
| [message-scroller](#message-scroller) | MessageScroller · MessageScrollerButton · MessageScrollerItem · MessageScrollerProvider |
| [message](#message) | Message |
| [native-select](#native-select) | NativeSelect |
| [navigation-menu](#navigation-menu) | NavigationMenu · MenuItem · SubMenu |
| [number-field](#number-field) | NumberField |
| [pagination](#pagination) | Pagination |
| [pin-input](#pin-input) | PinInput |
| [popover](#popover) | Popover · Popconfirm |
| [progress](#progress) | Progress |
| [questionnaire](#questionnaire) | Questionnaire · QuestionnaireChoice · QuestionnaireInput · QuestionnaireItem |
| [radio-group](#radio-group) | RadioGroup · RadioButton · RadioGroupItem |
| [range-calendar](#range-calendar) | RangeCalendar |
| [resizable](#resizable) | ResizablePanelGroup · ResizableHandle · ResizablePanel |
| [scroll-area](#scroll-area) | ScrollArea |
| [select](#select) | Select · Option · OptionGroup |
| [separator](#separator) | Separator |
| [sheet](#sheet) | Sheet |
| [sidebar](#sidebar) | Sidebar · SidebarGroup · SidebarInset · SidebarMenuItem · SidebarProvider · SidebarTrigger |
| [skeleton](#skeleton) | Skeleton |
| [slider](#slider) | Slider |
| [sonner](#sonner) | Toaster |
| [spinner](#spinner) | Spinner · LoadingMask |
| [stepper](#stepper) | Stepper · StepperItem |
| [switch](#switch) | Switch |
| [table](#table) | Table · TableColumn |
| [tabs](#tabs) | Tabs · TabPane |
| [tags-input](#tags-input) | TagsInput |
| [textarea](#textarea) | Textarea |
| [toast](#toast) | Toast · ToastToaster |
| [toggle-group](#toggle-group) | ToggleGroup · ToggleGroupItem |
| [toggle](#toggle) | Toggle |
| [tooltip](#tooltip) | Tooltip · TooltipProvider |
| [tour](#tour) | Tour · TourStep |
| [trace](#trace) | Trace · TraceLine |
| [typography](#typography) | Typography |
| [upload](#upload) | Upload |
| [watermark](#watermark) | Watermark |

## accordion

[Vue API](https://shadcn.icecreamqaq.com/components/accordion.html#signatures)

### Accordion

GroupType 控制单选或多选。TabItem 列表和声明式 AccordionItem 共用 renderLabel、renderContent。条目自带的插槽优先。

| 类别 | 映射 | 部分 | 平台差异 | 待补 |
| --- | --- | --- | --- | --- |
| 属性 | <code>collapsible</code> <code>disabled</code> <code>dir</code> <code>orientation</code> <code>unmountOnHide</code> <code>type</code> <code>modelValue</code> <code>defaultValue</code> <code>items</code> <code>renderLabel</code> | — | <code>asChild</code> <code>as</code> | — |
| 事件 | <code>update:modelValue</code> | — | — | — |
| 插槽 | <code>default</code> <code>label</code> <code>content</code> | — | — | — |

### AccordionItem

unmountOnHide 可覆盖组设置。forceMount 保留优先级。

| 类别 | 映射 | 部分 | 平台差异 | 待补 |
| --- | --- | --- | --- | --- |
| 属性 | <code>disabled</code> <code>value</code> <code>unmountOnHide</code> <code>label</code> <code>content</code> <code>forceMount</code> | <code>class</code> | <code>asChild</code> <code>as</code> | — |
| 插槽 | <code>label</code> <code>icon</code> <code>content</code> <code>default</code> | — | — | — |


## alert-dialog

[Vue API](https://shadcn.icecreamqaq.com/components/alert-dialog.html#signatures)

### AlertDialog

contentProps 在创建面板前配置原生 AlertDialog。可设置焦点、尺寸、位置和 ContentStyle。 contentProps 支持 ContentAttributes、焦点目标、自动尺寸、锚点选项以及关闭前后回调。

| 类别 | 映射 | 部分 | 平台差异 | 待补 |
| --- | --- | --- | --- | --- |
| 属性 | <code>open</code> <code>defaultOpen</code> <code>unmountOnHide</code> <code>locale</code> <code>content</code> <code>title</code> <code>description</code> <code>footer</code> <code>contentProps</code> <code>confirmLabel</code> <code>cancelLabel</code> <code>showCancel</code> | — | — | — |
| 事件 | <code>cancel</code> <code>confirm</code> <code>update:open</code> | — | — | — |
| 插槽 | <code>trigger</code> <code>title</code> <code>description</code> <code>content</code> <code>default</code> <code>footer</code> <code>cancel-label</code> <code>confirm-label</code> | — | — | — |

### DialogProvider

传入 DialogService，在应用中调用 show 或 close，面板读取标题和说明。

| 类别 | 映射 | 部分 | 平台差异 | 待补 |
| --- | --- | --- | --- | --- |
| 属性 | <code>service</code> | <code>locale</code> | — | — |
| 插槽 | <code>default</code> | — | — | — |


## alert

[Vue API](https://shadcn.icecreamqaq.com/components/alert.html#signatures)

### Alert

visible 支持受控和初值模式，关闭按钮通知父级。

| 类别 | 映射 | 部分 | 平台差异 | 待补 |
| --- | --- | --- | --- | --- |
| 属性 | <code>locale</code> <code>title</code> <code>description</code> <code>icon</code> <code>variant</code> <code>closable</code> <code>closeLabel</code> <code>visible</code> <code>defaultVisible</code> | <code>class</code> | — | — |
| 事件 | <code>close</code> <code>update:visible</code> | — | — | — |
| 插槽 | <code>icon</code> <code>title</code> <code>description</code> <code>default</code> | — | — | — |


## aspect-ratio

[Vue API](https://shadcn.icecreamqaq.com/components/aspect-ratio.html#signatures)

### AspectRatio

通过原生布局表保持宽高比。

| 类别 | 映射 | 部分 | 平台差异 | 待补 |
| --- | --- | --- | --- | --- |
| 属性 | <code>ratio</code> | — | <code>asChild</code> <code>as</code> | — |
| 插槽 | <code>default</code> | — | — | — |


## attachment

[Vue API](https://shadcn.icecreamqaq.com/components/attachment.html#signatures)

### Attachment

previewProps 可设置 PreviewDisabled 和 PreviewAttributes。预览节点支持路由事件、标识、样式、焦点、辅助说明和阻止默认操作。

| 类别 | 映射 | 部分 | 平台差异 | 待补 |
| --- | --- | --- | --- | --- |
| 属性 | <code>size</code> <code>orientation</code> <code>state</code> <code>title</code> <code>description</code> <code>media</code> <code>mediaVariant</code> <code>actions</code> <code>previewable</code> <code>previewProps</code> <code>locale</code> | <code>class</code> | — | — |
| 事件 | <code>preview</code> | — | — | — |
| 插槽 | <code>media</code> <code>title</code> <code>description</code> <code>default</code> <code>actions</code> | — | — | — |

### AttachmentGroup

组合垂直列表，可设置间距。

| 类别 | 映射 | 部分 | 平台差异 | 待补 |
| --- | --- | --- | --- | --- |
| 属性 | — | <code>locale</code> <code>class</code> | — | — |
| 插槽 | <code>default</code> | — | — | — |


## avatar

[Vue API](https://shadcn.icecreamqaq.com/components/avatar.html#signatures)

### Avatar

imageProps 支持 SrcSet 的 x 和 w 候选、SourceWidth、屏幕缩放、ResolveSource、加载回调和 ImageAttributes。图片解码与传输由宿主管理。

| 类别 | 映射 | 部分 | 平台差异 | 待补 |
| --- | --- | --- | --- | --- |
| 属性 | <code>src</code> <code>alt</code> <code>imageProps</code> <code>delayMs</code> <code>fallback</code> | <code>class</code> | — | — |
| 事件 | <code>loadingStatusChange</code> | — | — | — |
| 插槽 | <code>fallback</code> <code>default</code> | — | — | — |


## badge

[Vue API](https://shadcn.icecreamqaq.com/components/badge.html#signatures)

### Badge

用 Variant 选择样式，支持语义色。

| 类别 | 映射 | 部分 | 平台差异 | 待补 |
| --- | --- | --- | --- | --- |
| 属性 | <code>variant</code> | <code>class</code> | <code>asChild</code> <code>as</code> | — |
| 插槽 | <code>default</code> | — | — | — |


## breadcrumb

[Vue API](https://shadcn.icecreamqaq.com/components/breadcrumb.html#signatures)

### Breadcrumb

选项数组确定导航路径。

| 类别 | 映射 | 部分 | 平台差异 | 待补 |
| --- | --- | --- | --- | --- |
| 属性 | <code>locale</code> <code>items</code> <code>renderLabel</code> | <code>class</code> | — | — |
| 插槽 | <code>default</code> <code>label</code> <code>separator</code> | — | — | — |

### BreadcrumbItem

PathScope.BreadcrumbItem 接受 renderLabel 或尾部插槽，支持 current、ellipsis 和 href。

| 类别 | 映射 | 部分 | 平台差异 | 待补 |
| --- | --- | --- | --- | --- |
| 属性 | <code>href</code> <code>current</code> <code>disabled</code> <code>ellipsis</code> <code>label</code> | <code>class</code> | <code>asChild</code> <code>as</code> | — |
| 插槽 | <code>label</code> <code>default</code> | — | — | — |


## bubble

[Vue API](https://shadcn.icecreamqaq.com/components/bubble.html#signatures)

### Bubble

Variant 支持普通、危险、描边、次要、幽灵、柔和及着色样式。reactionsAlign 独立控制回应的对齐。

| 类别 | 映射 | 部分 | 平台差异 | 待补 |
| --- | --- | --- | --- | --- |
| 属性 | <code>variant</code> <code>align</code> <code>reactions</code> <code>reactionsSide</code> <code>reactionsAlign</code> | <code>class</code> | <code>asChild</code> <code>as</code> | — |
| 插槽 | <code>default</code> <code>reactions</code> | — | — | — |


## button-group

[Vue API](https://shadcn.icecreamqaq.com/components/button-group.html#signatures)

### ButtonGroup

renderSeparator 接收分隔位置，具名 separator 优先。

| 类别 | 映射 | 部分 | 平台差异 | 待补 |
| --- | --- | --- | --- | --- |
| 属性 | <code>separated</code> <code>orientation</code> | <code>class</code> | — | — |
| 插槽 | <code>separator</code> <code>default</code> | — | — | — |


## button

[Vue API](https://shadcn.icecreamqaq.com/components/button.html#signatures)

### Button

loading 禁用鼠标和键盘激活，自动挂载 Lucide 加载动画并保留标签。

| 类别 | 映射 | 部分 | 平台差异 | 待补 |
| --- | --- | --- | --- | --- |
| 属性 | <code>variant</code> <code>size</code> <code>loading</code> <code>disabled</code> <code>autofocus</code> <code>type</code> <code>value</code> <code>style</code> <code>dir</code> <code>draggable</code> <code>hidden</code> <code>id</code> <code>tabindex</code> <code>role</code> <code>aria-disabled</code> <code>aria-hidden</code> <code>aria-invalid</code> <code>aria-label</code> <code>aria-readonly</code> <code>aria-required</code> | <code>class</code> <code>name</code> <code>inert</code> <code>lang</code> <code>title</code> <code>color</code> <code>aria-describedby</code> | <code>asChild</code> <code>as</code> <code>form</code> <code>formaction</code> <code>formenctype</code> <code>formmethod</code> <code>formnovalidate</code> <code>formtarget</code> <code>innerHTML</code> <code>accesskey</code> <code>contenteditable</code> <code>contextmenu</code> <code>enterkeyhint</code> <code>enterKeyHint</code> <code>placeholder</code> <code>spellcheck</code> <code>translate</code> <code>radiogroup</code> <code>about</code> <code>datatype</code> <code>inlist</code> <code>prefix</code> <code>property</code> <code>resource</code> <code>typeof</code> <code>vocab</code> <code>autocapitalize</code> <code>autocorrect</code> <code>autosave</code> <code>itemprop</code> <code>itemscope</code> <code>itemtype</code> <code>itemid</code> <code>itemref</code> <code>results</code> <code>security</code> <code>unselectable</code> <code>inputmode</code> <code>is</code> <code>exportparts</code> <code>part</code> <code>aria-activedescendant</code> <code>aria-atomic</code> <code>aria-autocomplete</code> <code>aria-busy</code> <code>aria-checked</code> <code>aria-colcount</code> <code>aria-colindex</code> <code>aria-colspan</code> <code>aria-controls</code> <code>aria-current</code> <code>aria-details</code> <code>aria-dropeffect</code> <code>aria-errormessage</code> <code>aria-expanded</code> <code>aria-flowto</code> <code>aria-grabbed</code> <code>aria-haspopup</code> <code>aria-keyshortcuts</code> <code>aria-labelledby</code> <code>aria-level</code> <code>aria-live</code> <code>aria-modal</code> <code>aria-multiline</code> <code>aria-multiselectable</code> <code>aria-orientation</code> <code>aria-owns</code> <code>aria-placeholder</code> <code>aria-posinset</code> <code>aria-pressed</code> <code>aria-relevant</code> <code>aria-roledescription</code> <code>aria-rowcount</code> <code>aria-rowindex</code> <code>aria-rowspan</code> <code>aria-selected</code> <code>aria-setsize</code> <code>aria-sort</code> <code>aria-valuemax</code> <code>aria-valuemin</code> <code>aria-valuenow</code> <code>aria-valuetext</code> | — |
| 事件 | <code>compositionend</code> <code>compositionstart</code> <code>compositionupdate</code> <code>drag</code> <code>dragend</code> <code>dragenter</code> <code>dragleave</code> <code>dragover</code> <code>dragstart</code> <code>drop</code> <code>focus</code> <code>blur</code> <code>reset</code> <code>submit</code> <code>invalid</code> <code>keydown</code> <code>keyup</code> <code>dblclick</code> <code>click</code> <code>contextmenu</code> <code>gotpointercapture</code> <code>lostpointercapture</code> <code>pointerdown</code> <code>pointermove</code> <code>pointerup</code> <code>pointercancel</code> <code>pointerenter</code> <code>pointerleave</code> <code>wheel</code> | <code>copy</code> <code>cut</code> <code>paste</code> <code>focusin</code> <code>focusout</code> <code>keypress</code> <code>mousedown</code> <code>mouseenter</code> <code>mouseleave</code> <code>mousemove</code> <code>mouseout</code> <code>mouseover</code> <code>mouseup</code> <code>scroll</code> <code>scrollend</code> <code>touchcancel</code> <code>touchend</code> <code>touchmove</code> <code>touchstart</code> <code>auxclick</code> <code>pointerover</code> <code>pointerout</code> | <code>dragexit</code> <code>change</code> <code>beforeinput</code> <code>formdata</code> <code>input</code> <code>fullscreenchange</code> <code>fullscreenerror</code> <code>load</code> <code>error</code> <code>abort</code> <code>canplay</code> <code>canplaythrough</code> <code>durationchange</code> <code>emptied</code> <code>encrypted</code> <code>ended</code> <code>loadeddata</code> <code>loadedmetadata</code> <code>loadstart</code> <code>pause</code> <code>play</code> <code>playing</code> <code>progress</code> <code>ratechange</code> <code>seeked</code> <code>seeking</code> <code>stalled</code> <code>suspend</code> <code>timeupdate</code> <code>volumechange</code> <code>waiting</code> <code>select</code> <code>beforetoggle</code> <code>toggle</code> <code>animationcancel</code> <code>animationstart</code> <code>animationend</code> <code>animationiteration</code> <code>securitypolicyviolation</code> <code>transitioncancel</code> <code>transitionend</code> <code>transitionrun</code> <code>transitionstart</code> | — |
| 插槽 | <code>default</code> | — | — | — |


## calendar

[Vue API](https://shadcn.icecreamqaq.com/components/calendar.html#signatures)

### Calendar

CalendarLayout 支持标题、月份、年份和年月。年份选择器覆盖 yearRange，最多复用 16 行，支持滚动、方向键、Home、End 和翻页。

| 类别 | 映射 | 部分 | 平台差异 | 待补 |
| --- | --- | --- | --- | --- |
| 属性 | <code>disabled</code> <code>dir</code> <code>placeholder</code> <code>modelValue</code> <code>defaultValue</code> <code>multiple</code> <code>readonly</code> <code>defaultPlaceholder</code> <code>pagedNavigation</code> <code>preventDeselect</code> <code>weekStartsOn</code> <code>weekdayFormat</code> <code>calendarLabel</code> <code>fixedWeeks</code> <code>maxValue</code> <code>minValue</code> <code>numberOfMonths</code> <code>initialFocus</code> <code>isDateDisabled</code> <code>isDateUnavailable</code> <code>nextPage</code> <code>prevPage</code> <code>disableDaysOutsideCurrentView</code> <code>locale</code> <code>layout</code> <code>yearRange</code> | <code>class</code> | <code>asChild</code> <code>as</code> | — |
| 事件 | <code>update:modelValue</code> <code>update:placeholder</code> | — | — | — |
| 插槽 | <code>calendar-heading</code> <code>calendar-prev-icon</code> <code>calendar-next-icon</code> <code>day</code> | — | — | — |


## card

[Vue API](https://shadcn.icecreamqaq.com/components/card.html#signatures)

### Card

标题和操作等均支持文字或插槽，header 覆盖标题和描述。

| 类别 | 映射 | 部分 | 平台差异 | 待补 |
| --- | --- | --- | --- | --- |
| 属性 | <code>header</code> <code>title</code> <code>description</code> <code>actions</code> <code>content</code> <code>footer</code> | <code>class</code> | — | — |
| 插槽 | <code>header</code> <code>title</code> <code>description</code> <code>actions</code> <code>content</code> <code>default</code> <code>footer</code> | — | — | — |


## carousel

[Vue API](https://shadcn.icecreamqaq.com/components/carousel.html#signatures)

### Carousel

CarouselOptions 支持起点、循环、轴、反向、对齐、边界约束、可见数量、跨页步长、焦点、拖动阈值和速度估算。吸附和惯性使用本地动画，未引入 Embla 的插件和物理引擎。

| 类别 | 映射 | 部分 | 平台差异 | 待补 |
| --- | --- | --- | --- | --- |
| 属性 | <code>index</code> <code>defaultIndex</code> <code>opts</code> <code>orientation</code> <code>locale</code> <code>items</code> <code>previousLabel</code> <code>nextLabel</code> <code>controls</code> | <code>class</code> | <code>plugins</code> | — |
| 事件 | <code>update:index</code> <code>init-api</code> | — | — | — |
| 插槽 | <code>item</code> <code>prev</code> <code>next</code> | — | — | — |

### CarouselItem

每个 CarouselItem 由父级持有页面插槽。

| 类别 | 映射 | 部分 | 平台差异 | 待补 |
| --- | --- | --- | --- | --- |
| 属性 | <code>content</code> | <code>class</code> <code>locale</code> | — | — |
| 插槽 | <code>content</code> <code>default</code> | — | — | — |


## chart

[Vue API](https://shadcn.icecreamqaq.com/components/chart.html#signatures)

### ChartContainer

ChartSeries 支持正负数据、键、图标、标签插槽、明暗颜色和逐柱样式。legendProps 提供 NameKey、Top、HideIcon、Attributes 和选择回调。自定义图例可用 renderLegendItem。

| 类别 | 映射 | 部分 | 平台差异 | 待补 |
| --- | --- | --- | --- | --- |
| 属性 | <code>locale</code> <code>legend</code> <code>legendProps</code> <code>id</code> <code>config</code> <code>cursor</code> | <code>class</code> | — | — |
| 插槽 | <code>legend</code> <code>legend-item</code> <code>default</code> | — | — | — |

### ChartCrosshair

x、y 支持业务对象取值。默认按全域缩放，scaleX、scaleY 可自定义比例。getCircles 设置单系列，circles 从 ChartPoint 读取比例尺并返回任意多个标记。

| 类别 | 映射 | 部分 | 平台差异 | 待补 |
| --- | --- | --- | --- | --- |
| 属性 | <code>x</code> <code>y</code> <code>color</code> <code>strokeColor</code> <code>strokeWidth</code> <code>circleRadius</code> <code>showHorizontalLine</code> <code>tooltip</code> <code>template</code> <code>hideWhenFarFromPointer</code> <code>hideWhenFarFromPointerDistance</code> <code>snapToData</code> <code>snapMode</code> <code>getCircles</code> <code>onCrosshairMove</code> <code>forceShowAt</code> <code>skipRangeCheck</code> <code>visibilityThreshold</code> <code>id</code> <code>colorKeys</code> <code>duration</code> <code>data</code> | — | <code>yStacked</code> <code>baseline</code> <code>xScale</code> <code>yScale</code> <code>excludeFromDomainCalculation</code> <code>events</code> <code>attributes</code> | — |

### ChartTooltip

triggers 接收数据行和索引。triggerMap 匹配 column、bar、.系列键、#节点标识或通配符，event 选择原生事件，回调返回提示文字。

| 类别 | 映射 | 部分 | 平台差异 | 待补 |
| --- | --- | --- | --- | --- |
| 属性 | <code>followCursor</code> <code>allowHover</code> <code>horizontalPlacement</code> <code>horizontalShift</code> <code>verticalPlacement</code> <code>verticalShift</code> <code>triggers</code> <code>hideDelay</code> <code>showDelay</code> <code>data</code> | — | <code>className</code> <code>attributes</code> <code>components</code> <code>container</code> | — |

### ChartTooltipContent

payload 和 config 按键组成 ChartItem，支持 nameKey、labelKey、x、颜色、整组和逐项渲染。

| 类别 | 映射 | 部分 | 平台差异 | 待补 |
| --- | --- | --- | --- | --- |
| 属性 | <code>renderItem</code> <code>hideLabel</code> <code>hideIndicator</code> <code>indicator</code> <code>nameKey</code> <code>labelKey</code> <code>labelFormatter</code> <code>payload</code> <code>config</code> <code>color</code> <code>x</code> | <code>locale</code> <code>class</code> | — | — |
| 插槽 | <code>default</code> <code>item</code> | — | — | — |


## checkbox-group

[Vue API](https://shadcn.icecreamqaq.com/components/checkbox-group.html#signatures)

### CheckboxGroup

CheckboxType.Button 和 CheckboxType.Checkbox 统一数组与声明式写法。

| 类别 | 映射 | 部分 | 平台差异 | 待补 |
| --- | --- | --- | --- | --- |
| 属性 | <code>defaultValue</code> <code>modelValue</code> <code>rovingFocus</code> <code>disabled</code> <code>max</code> <code>allValues</code> <code>dir</code> <code>orientation</code> <code>loop</code> <code>type</code> <code>options</code> <code>renderLabel</code> | <code>class</code> <code>name</code> <code>required</code> | <code>asChild</code> <code>as</code> | — |
| 事件 | <code>update:modelValue</code> | — | — | — |
| 插槽 | <code>default</code> <code>label</code> | — | — | — |

### CheckboxButton

独立 CheckboxButton 支持布尔值、反向 trueValue/falseValue，以及 CheckState 的未选、勾选和半选三种状态。组内 parent 依照 allValues 选择可用项。

| 类别 | 映射 | 部分 | 平台差异 | 待补 |
| --- | --- | --- | --- | --- |
| 属性 | <code>disabled</code> <code>value</code> <code>trueValue</code> <code>falseValue</code> <code>parent</code> <code>modelValue</code> <code>defaultValue</code> <code>label</code> | <code>name</code> <code>id</code> <code>required</code> <code>class</code> | <code>asChild</code> <code>as</code> | — |
| 事件 | <code>update:modelValue</code> | — | — | — |
| 插槽 | <code>label</code> <code>default</code> | — | — | — |


## checkbox

[Vue API](https://shadcn.icecreamqaq.com/components/checkbox.html#signatures)

### Checkbox

独立复选框接受提交值。组内 Checkbox(value, parent = true) 按可选项计算全选、半选和最大值。

| 类别 | 映射 | 部分 | 平台差异 | 待补 |
| --- | --- | --- | --- | --- |
| 属性 | <code>disabled</code> <code>value</code> <code>id</code> <code>trueValue</code> <code>falseValue</code> <code>parent</code> <code>modelValue</code> <code>defaultValue</code> <code>label</code> | <code>name</code> <code>required</code> <code>class</code> | <code>asChild</code> <code>as</code> | — |
| 事件 | <code>update:modelValue</code> | — | — | — |
| 插槽 | <code>indicator</code> <code>label</code> <code>default</code> | — | — | — |

### CheckboxButton

独立 CheckboxButton 支持布尔值、反向 trueValue/falseValue，以及 CheckState 的未选、勾选和半选三种状态。组内 parent 依照 allValues 选择可用项。

| 类别 | 映射 | 部分 | 平台差异 | 待补 |
| --- | --- | --- | --- | --- |
| 属性 | <code>disabled</code> <code>value</code> <code>trueValue</code> <code>falseValue</code> <code>parent</code> <code>modelValue</code> <code>defaultValue</code> <code>label</code> | <code>name</code> <code>id</code> <code>required</code> <code>class</code> | <code>asChild</code> <code>as</code> | — |
| 事件 | <code>update:modelValue</code> | — | — | — |
| 插槽 | <code>label</code> <code>default</code> | — | — | — |

### CheckboxGroup

CheckboxType.Button 和 CheckboxType.Checkbox 统一数组与声明式写法。

| 类别 | 映射 | 部分 | 平台差异 | 待补 |
| --- | --- | --- | --- | --- |
| 属性 | <code>defaultValue</code> <code>modelValue</code> <code>rovingFocus</code> <code>disabled</code> <code>max</code> <code>allValues</code> <code>dir</code> <code>orientation</code> <code>loop</code> <code>type</code> <code>options</code> <code>renderLabel</code> | <code>class</code> <code>name</code> <code>required</code> | <code>asChild</code> <code>as</code> | — |
| 事件 | <code>update:modelValue</code> | — | — | — |
| 插槽 | <code>default</code> <code>label</code> | — | — | — |


## code-block

[Vue API](https://shadcn.icecreamqaq.com/components/code-block.html#signatures)

### CodeBlock

CodeLine、CodeToken 保留逐行、逐词样式和用于复制的原文。renderLine 和 renderToken 提供索引。variant 支持危险样式。

| 类别 | 映射 | 部分 | 平台差异 | 待补 |
| --- | --- | --- | --- | --- |
| 属性 | <code>locale</code> <code>code</code> <code>lines</code> <code>lineNumbers</code> <code>startLine</code> <code>wrap</code> <code>header</code> <code>title</code> <code>actions</code> <code>footer</code> <code>variant</code> <code>size</code> | <code>class</code> | — | — |
| 插槽 | <code>header</code> <code>title</code> <code>actions</code> <code>line</code> <code>token</code> <code>default</code> <code>footer</code> | — | — | — |

### CodeBlockCopyButton

value 决定复制内容，type 控制按钮提交或重置。renderContent 接收实时 copied 状态。

| 类别 | 映射 | 部分 | 平台差异 | 待补 |
| --- | --- | --- | --- | --- |
| 属性 | <code>value</code> <code>copied</code> <code>defaultCopied</code> <code>variant</code> <code>size</code> <code>disabled</code> <code>type</code> | <code>locale</code> <code>class</code> <code>autofocus</code> <code>name</code> <code>style</code> <code>dir</code> <code>draggable</code> <code>hidden</code> <code>id</code> <code>inert</code> <code>lang</code> <code>tabindex</code> <code>title</code> <code>role</code> <code>color</code> <code>aria-describedby</code> <code>aria-disabled</code> <code>aria-hidden</code> <code>aria-invalid</code> <code>aria-label</code> <code>aria-readonly</code> <code>aria-required</code> | <code>asChild</code> <code>as</code> <code>form</code> <code>formaction</code> <code>formenctype</code> <code>formmethod</code> <code>formnovalidate</code> <code>formtarget</code> <code>innerHTML</code> <code>accesskey</code> <code>contenteditable</code> <code>contextmenu</code> <code>enterkeyhint</code> <code>enterKeyHint</code> <code>placeholder</code> <code>spellcheck</code> <code>translate</code> <code>radiogroup</code> <code>about</code> <code>datatype</code> <code>inlist</code> <code>prefix</code> <code>property</code> <code>resource</code> <code>typeof</code> <code>vocab</code> <code>autocapitalize</code> <code>autocorrect</code> <code>autosave</code> <code>itemprop</code> <code>itemscope</code> <code>itemtype</code> <code>itemid</code> <code>itemref</code> <code>results</code> <code>security</code> <code>unselectable</code> <code>inputmode</code> <code>is</code> <code>exportparts</code> <code>part</code> <code>aria-activedescendant</code> <code>aria-atomic</code> <code>aria-autocomplete</code> <code>aria-busy</code> <code>aria-checked</code> <code>aria-colcount</code> <code>aria-colindex</code> <code>aria-colspan</code> <code>aria-controls</code> <code>aria-current</code> <code>aria-details</code> <code>aria-dropeffect</code> <code>aria-errormessage</code> <code>aria-expanded</code> <code>aria-flowto</code> <code>aria-grabbed</code> <code>aria-haspopup</code> <code>aria-keyshortcuts</code> <code>aria-labelledby</code> <code>aria-level</code> <code>aria-live</code> <code>aria-modal</code> <code>aria-multiline</code> <code>aria-multiselectable</code> <code>aria-orientation</code> <code>aria-owns</code> <code>aria-placeholder</code> <code>aria-posinset</code> <code>aria-pressed</code> <code>aria-relevant</code> <code>aria-roledescription</code> <code>aria-rowcount</code> <code>aria-rowindex</code> <code>aria-rowspan</code> <code>aria-selected</code> <code>aria-setsize</code> <code>aria-sort</code> <code>aria-valuemax</code> <code>aria-valuemin</code> <code>aria-valuenow</code> <code>aria-valuetext</code> | — |
| 事件 | <code>compositionend</code> <code>compositionstart</code> <code>compositionupdate</code> <code>drag</code> <code>dragend</code> <code>dragenter</code> <code>dragleave</code> <code>dragover</code> <code>dragstart</code> <code>drop</code> <code>focus</code> <code>blur</code> <code>keydown</code> <code>keyup</code> <code>dblclick</code> <code>click</code> <code>contextmenu</code> <code>gotpointercapture</code> <code>lostpointercapture</code> <code>pointerdown</code> <code>pointermove</code> <code>pointerup</code> <code>pointercancel</code> <code>pointerenter</code> <code>pointerleave</code> <code>wheel</code> <code>update:copied</code> | <code>copy</code> <code>cut</code> <code>paste</code> <code>focusin</code> <code>focusout</code> <code>reset</code> <code>submit</code> <code>invalid</code> <code>keypress</code> <code>mousedown</code> <code>mouseenter</code> <code>mouseleave</code> <code>mousemove</code> <code>mouseout</code> <code>mouseover</code> <code>mouseup</code> <code>scroll</code> <code>scrollend</code> <code>touchcancel</code> <code>touchend</code> <code>touchmove</code> <code>touchstart</code> <code>auxclick</code> <code>pointerover</code> <code>pointerout</code> | <code>dragexit</code> <code>change</code> <code>beforeinput</code> <code>formdata</code> <code>input</code> <code>fullscreenchange</code> <code>fullscreenerror</code> <code>load</code> <code>error</code> <code>abort</code> <code>canplay</code> <code>canplaythrough</code> <code>durationchange</code> <code>emptied</code> <code>encrypted</code> <code>ended</code> <code>loadeddata</code> <code>loadedmetadata</code> <code>loadstart</code> <code>pause</code> <code>play</code> <code>playing</code> <code>progress</code> <code>ratechange</code> <code>seeked</code> <code>seeking</code> <code>stalled</code> <code>suspend</code> <code>timeupdate</code> <code>volumechange</code> <code>waiting</code> <code>select</code> <code>beforetoggle</code> <code>toggle</code> <code>animationcancel</code> <code>animationstart</code> <code>animationend</code> <code>animationiteration</code> <code>securitypolicyviolation</code> <code>transitioncancel</code> <code>transitionend</code> <code>transitionrun</code> <code>transitionstart</code> | — |
| 插槽 | <code>default</code> | — | — | — |

### CodeBlockLine

LineVariant 支持新增、移除和高亮行。

| 类别 | 映射 | 部分 | 平台差异 | 待补 |
| --- | --- | --- | --- | --- |
| 属性 | <code>variant</code> | <code>class</code> | — | — |
| 插槽 | <code>default</code> | — | — | — |

### CodeBlockToken

CodeToken.htmlStyle 接受 Shiki 明暗色、背景、字重、斜体、装饰线等声明。style 可继续定制原生样式。未实现通用 CSS 级联。

| 类别 | 映射 | 部分 | 平台差异 | 待补 |
| --- | --- | --- | --- | --- |
| 属性 | <code>token</code> | — | — | — |


## collapsible

[Vue API](https://shadcn.icecreamqaq.com/components/collapsible.html#signatures)

### Collapsible

contentProps 定制内容区样式，contentAttributes 指定标识、样式、语义、挂载、卸载和路由事件。unmountOnHide 管理内容插槽。

| 类别 | 映射 | 部分 | 平台差异 | 待补 |
| --- | --- | --- | --- | --- |
| 属性 | <code>defaultOpen</code> <code>open</code> <code>disabled</code> <code>unmountOnHide</code> <code>content</code> <code>contentProps</code> | — | <code>asChild</code> <code>as</code> | — |
| 事件 | <code>update:open</code> | — | — | — |
| 插槽 | <code>trigger</code> <code>content</code> <code>default</code> | — | — | — |


## combobox

[Vue API](https://shadcn.icecreamqaq.com/components/combobox.html#signatures)

### Combobox

by、renderValue 支持自定义比较和当前值渲染。查询失焦清空与模型清空独立。标题显示为悬停提示，关联说明映射到原生语义树，焦点事件来自触发器。

| 类别 | 映射 | 部分 | 平台差异 | 待补 |
| --- | --- | --- | --- | --- |
| 属性 | <code>disabled</code> <code>dir</code> <code>max</code> <code>open</code> <code>defaultOpen</code> <code>loop</code> <code>highlightOnHover</code> <code>resetSearchTermOnBlur</code> <code>resetSearchTermOnSelect</code> <code>openOnFocus</code> <code>openOnClick</code> <code>ignoreFilter</code> <code>unmountOnHide</code> <code>options</code> <code>multiple</code> <code>modelValue</code> <code>defaultValue</code> <code>by</code> <code>ariaLabel</code> <code>placeholder</code> <code>renderOption</code> <code>renderValue</code> <code>id</code> <code>title</code> <code>aria-label</code> <code>locale</code> <code>searchPlaceholder</code> <code>search</code> <code>defaultSearch</code> <code>clearable</code> <code>resetModelValueOnClear</code> <code>clearValue</code> | <code>name</code> <code>required</code> <code>aria-describedby</code> <code>aria-errormessage</code> <code>aria-invalid</code> <code>aria-labelledby</code> | <code>asChild</code> <code>as</code> | — |
| 事件 | <code>focus</code> <code>blur</code> <code>invalid</code> <code>update:modelValue</code> <code>update:open</code> <code>highlight</code> <code>update:search</code> | — | — | — |
| 插槽 | <code>default</code> <code>option</code> <code>group-label</code> <code>value</code> <code>empty</code> | — | — | — |

### Option

选项键保留调用方类型，支持独立搜索文本。

| 类别 | 映射 | 部分 | 平台差异 | 待补 |
| --- | --- | --- | --- | --- |
| 属性 | <code>label</code> <code>value</code> <code>disabled</code> <code>textValue</code> | — | — | — |
| 插槽 | <code>label</code> <code>default</code> | — | — | — |

### OptionGroup

renderLabel 自定义分组标题，组禁用向下传递。

| 类别 | 映射 | 部分 | 平台差异 | 待补 |
| --- | --- | --- | --- | --- |
| 属性 | <code>label</code> <code>disabled</code> | — | — | — |
| 插槽 | <code>label</code> <code>default</code> | — | — | — |


## command

[Vue API](https://shadcn.icecreamqaq.com/components/command.html#signatures)

### Command

支持方向键、替换与切换两种选择策略、by、搜索框保焦、非法选择、进入焦点和离开回调。

| 类别 | 映射 | 部分 | 平台差异 | 待补 |
| --- | --- | --- | --- | --- |
| 属性 | <code>search</code> <code>defaultSearch</code> <code>options</code> <code>ariaLabel</code> <code>autoFocus</code> <code>placeholder</code> <code>renderOption</code> <code>modelValue</code> <code>defaultValue</code> <code>multiple</code> <code>max</code> <code>orientation</code> <code>dir</code> <code>disabled</code> <code>selectionBehavior</code> <code>highlightOnHover</code> <code>loop</code> <code>by</code> <code>keepFocusOnValueChange</code> <code>locale</code> | <code>class</code> <code>name</code> <code>required</code> | <code>asChild</code> <code>as</code> | — |
| 事件 | <code>invalid</code> <code>update:modelValue</code> <code>highlight</code> <code>update:search</code> <code>entryFocus</code> <code>leave</code> | — | — | — |
| 插槽 | <code>default</code> <code>option</code> <code>empty</code> | — | — | — |

### CommandDialog

单选和多选共用 Command 的搜索、焦点、方向、比较、选项、空状态与高亮接口，Dialog 控制默认打开、卸载和自动聚焦。

| 类别 | 映射 | 部分 | 平台差异 | 待补 |
| --- | --- | --- | --- | --- |
| 属性 | <code>open</code> <code>defaultOpen</code> <code>modal</code> <code>unmountOnHide</code> <code>search</code> <code>defaultSearch</code> <code>options</code> <code>ariaLabel</code> <code>autoFocus</code> <code>placeholder</code> <code>renderOption</code> <code>modelValue</code> <code>defaultValue</code> <code>multiple</code> <code>max</code> <code>orientation</code> <code>disabled</code> <code>selectionBehavior</code> <code>highlightOnHover</code> <code>loop</code> <code>by</code> <code>keepFocusOnValueChange</code> <code>title</code> <code>description</code> | <code>class</code> <code>dir</code> <code>name</code> <code>required</code> <code>locale</code> | <code>asChild</code> <code>as</code> | — |
| 事件 | <code>invalid</code> <code>update:modelValue</code> <code>update:open</code> <code>highlight</code> <code>update:search</code> <code>entryFocus</code> <code>leave</code> | — | — | — |
| 插槽 | <code>trigger</code> <code>default</code> <code>option</code> <code>empty</code> <code>title</code> <code>description</code> | — | — | — |

### CommandGroup

heading、separator、disabled 和 renderLabel 配置分组标题、分隔线与整组禁用。

| 类别 | 映射 | 部分 | 平台差异 | 待补 |
| --- | --- | --- | --- | --- |
| 属性 | <code>label</code> <code>heading</code> <code>separator</code> <code>disabled</code> | <code>class</code> | <code>asChild</code> <code>as</code> | — |
| 插槽 | <code>label</code> <code>default</code> | — | — | — |

### CommandItem

onSelect 返回原始业务值，beforeSelect 可阻止选择，renderShortcut 替换快捷键。

| 类别 | 映射 | 部分 | 平台差异 | 待补 |
| --- | --- | --- | --- | --- |
| 属性 | <code>value</code> <code>disabled</code> <code>textValue</code> <code>label</code> <code>shortcut</code> | <code>class</code> | <code>asChild</code> <code>as</code> | — |
| 事件 | <code>select</code> | — | — | — |
| 插槽 | <code>label</code> <code>default</code> <code>shortcut</code> | — | — | — |


## config-provider

[Vue API](https://shadcn.icecreamqaq.com/components/config-provider.html#signatures)

### ConfigProvider

translations 支持原始英文键、组件键、messages 和 reka 字典。可按键覆盖上层语言包，translate 可接入应用的翻译函数。

| 类别 | 映射 | 部分 | 平台差异 | 待补 |
| --- | --- | --- | --- | --- |
| 属性 | <code>locale</code> <code>translations</code> | — | — | — |
| 插槽 | <code>default</code> | — | — | — |


## context-menu

[Vue API](https://shadcn.icecreamqaq.com/components/context-menu.html#signatures)

### ContextMenu

renderLabel 设置每项展示，renderTrigger 提供触发区内容与展开状态。contentProps 配置原生面板。 contentProps 支持 ContentAttributes、焦点目标、自动尺寸、锚点选项以及关闭前后回调。

| 类别 | 映射 | 部分 | 平台差异 | 待补 |
| --- | --- | --- | --- | --- |
| 属性 | <code>pressOpenDelay</code> <code>open</code> <code>dir</code> <code>modal</code> <code>unmountOnHide</code> <code>options</code> <code>triggerLabel</code> <code>contentProps</code> <code>renderLabel</code> <code>defaultOpen</code> <code>locale</code> | — | — | — |
| 事件 | <code>select</code> <code>update:open</code> | — | — | — |
| 插槽 | <code>default</code> <code>trigger</code> <code>trigger-label</code> <code>label</code> | — | — | — |

### MenuGroup

value 标识分组，defaultValue 和 modelValue 决定单选组的选中项。支持禁用和标题插槽。

| 类别 | 映射 | 部分 | 平台差异 | 待补 |
| --- | --- | --- | --- | --- |
| 属性 | <code>value</code> <code>label</code> <code>type</code> <code>modelValue</code> <code>defaultValue</code> <code>disabled</code> | — | — | — |
| 事件 | <code>update:modelValue</code> | — | — | — |
| 插槽 | <code>default</code> <code>label</code> | — | — | — |

### MenuItem

MenuItemType 提供普通项、勾选项和分隔线。checkedState 绑定三态，checked 绑定布尔值。支持链接、危险状态、激活标记、可取消选择、标题、内容、快捷键与子项。

| 类别 | 映射 | 部分 | 平台差异 | 待补 |
| --- | --- | --- | --- | --- |
| 属性 | <code>value</code> <code>label</code> <code>shortcut</code> <code>content</code> <code>type</code> <code>checked</code> <code>defaultChecked</code> <code>textValue</code> <code>href</code> <code>disabled</code> <code>variant</code> <code>active</code> | — | — | — |
| 事件 | <code>select</code> <code>update:checked</code> | — | — | — |
| 插槽 | <code>default</code> <code>label</code> <code>shortcut</code> <code>content</code> <code>children</code> | — | — | — |

### SubMenu

树菜单与弹出菜单均支持受控及初始展开、禁用、标题、子项和展开内容。子级在菜单内展开。

| 类别 | 映射 | 部分 | 平台差异 | 待补 |
| --- | --- | --- | --- | --- |
| 属性 | <code>value</code> <code>label</code> <code>content</code> <code>disabled</code> <code>open</code> <code>defaultOpen</code> | — | — | — |
| 事件 | <code>update:open</code> | — | — | — |
| 插槽 | <code>default</code> <code>label</code> <code>content</code> | — | — | — |


## data-table

[Vue API](https://shadcn.icecreamqaq.com/components/data-table.html#signatures)

### DataTable

通过 TableScope、content 和 renderOverflow 提供列声明、额外内容和单元格作用域提示。stickyHeader 固定整个表头区。

| 类别 | 映射 | 部分 | 平台差异 | 待补 |
| --- | --- | --- | --- | --- |
| 属性 | <code>caption</code> <code>cellSpan</code> <code>data</code> <code>columns</code> <code>rowKey</code> <code>sort</code> <code>defaultSort</code> <code>empty</code> <code>stickyHeader</code> <code>maxHeight</code> <code>locale</code> | — | <code>table</code> | — |
| 事件 | <code>update:sort</code> | — | — | — |
| 插槽 | <code>default</code> <code>cell</code> <code>header</code> <code>caption</code> <code>footer</code> <code>empty</code> <code>overflow</code> | — | — | — |

### TableColumn

prop 使用类型化取值函数，children 和 TableColumnGroup 声明多层表头。fixedSide 支持左右及逻辑首尾固定，测量原生文字宽度判断溢出。

| 类别 | 映射 | 部分 | 平台差异 | 待补 |
| --- | --- | --- | --- | --- |
| 属性 | <code>prop</code> <code>label</code> <code>children</code> <code>sortable</code> <code>accessor</code> <code>renderCell</code> <code>renderHeader</code> <code>renderOverflow</code> <code>width</code> <code>minWidth</code> <code>align</code> <code>fixed</code> <code>showOverflowTooltip</code> | — | — | — |
| 插槽 | <code>default</code> <code>cell</code> <code>overflow</code> <code>label</code> <code>header</code> <code>columns</code> | — | — | — |


## date-picker

[Vue API](https://shadcn.icecreamqaq.com/components/date-picker.html#signatures)

### DatePicker

单日选择后关闭。

| 类别 | 映射 | 部分 | 平台差异 | 待补 |
| --- | --- | --- | --- | --- |
| 属性 | <code>modelValue</code> <code>defaultValue</code> <code>open</code> <code>defaultOpen</code> <code>locale</code> <code>placeholder</code> <code>disabled</code> <code>minValue</code> <code>maxValue</code> | <code>class</code> | — | — |
| 事件 | <code>update:modelValue</code> <code>update:open</code> | — | — | — |
| 插槽 | <code>default</code> | — | — | — |

### DateRangePicker

defaultValue 使用两项可空日期，支持独立控制起止值，renderShortcut 接收 DateShortcut。

| 类别 | 映射 | 部分 | 平台差异 | 待补 |
| --- | --- | --- | --- | --- |
| 属性 | <code>modelValue</code> <code>defaultValue</code> <code>open</code> <code>defaultOpen</code> <code>placeholder</code> <code>disabled</code> <code>minValue</code> <code>maxValue</code> <code>shortcuts</code> <code>clearable</code> <code>clearLabel</code> | <code>locale</code> <code>class</code> | — | — |
| 事件 | <code>update:modelValue</code> <code>update:open</code> | — | — | — |
| 插槽 | <code>default</code> <code>shortcut</code> | — | — | — |


## dialog

[Vue API](https://shadcn.icecreamqaq.com/components/dialog.html#signatures)

### Dialog

contentProps 可配置原生面板大小、焦点、布局和关闭行为。 contentProps 支持 ContentAttributes、焦点目标、自动尺寸、锚点选项以及关闭前后回调。

| 类别 | 映射 | 部分 | 平台差异 | 待补 |
| --- | --- | --- | --- | --- |
| 属性 | <code>open</code> <code>defaultOpen</code> <code>modal</code> <code>unmountOnHide</code> <code>locale</code> <code>content</code> <code>title</code> <code>description</code> <code>footer</code> <code>contentProps</code> <code>scrollable</code> <code>width</code> <code>maxWidth</code> <code>centered</code> <code>showCloseButton</code> <code>dismissOnOutside</code> <code>dismissOnEscape</code> | — | — | — |
| 事件 | <code>update:open</code> <code>closed</code> | — | — | — |
| 插槽 | <code>trigger</code> <code>title</code> <code>description</code> <code>content</code> <code>default</code> <code>footer</code> | — | — | — |


## drawer

[Vue API](https://shadcn.icecreamqaq.com/components/drawer.html#signatures)

### Drawer

snapPoints 接收数值比例、像素以及 px、rem 字符串。无效长度会被过滤。activeSnapLength 保留单位，支持逐级吸附。 contentProps 支持 ContentAttributes、焦点目标、自动尺寸、锚点选项以及关闭前后回调。

| 类别 | 映射 | 部分 | 平台差异 | 待补 |
| --- | --- | --- | --- | --- |
| 属性 | <code>open</code> <code>defaultOpen</code> <code>modal</code> <code>swipeDirection</code> <code>snapPoints</code> <code>snapPoint</code> <code>defaultSnapPoint</code> <code>snapToSequentialPoints</code> <code>content</code> <code>title</code> <code>description</code> <code>footer</code> <code>contentProps</code> | — | — | — |
| 事件 | <code>update:open</code> <code>update:openComplete</code> <code>update:snapPoint</code> | — | — | — |
| 插槽 | <code>trigger</code> <code>title</code> <code>description</code> <code>content</code> <code>default</code> <code>footer</code> | — | — | — |


## dropdown-menu

[Vue API](https://shadcn.icecreamqaq.com/components/dropdown-menu.html#signatures)

### DropdownMenu

renderTrigger 和 renderLabel 提供触发器及选项内容。contentProps 配置原生面板。 contentProps 支持 ContentAttributes、焦点目标、自动尺寸、锚点选项以及关闭前后回调。

| 类别 | 映射 | 部分 | 平台差异 | 待补 |
| --- | --- | --- | --- | --- |
| 属性 | <code>defaultOpen</code> <code>open</code> <code>dir</code> <code>modal</code> <code>unmountOnHide</code> <code>options</code> <code>triggerLabel</code> <code>contentProps</code> <code>renderLabel</code> <code>locale</code> | — | — | — |
| 事件 | <code>select</code> <code>update:open</code> | — | — | — |
| 插槽 | <code>default</code> <code>trigger</code> <code>trigger-label</code> <code>label</code> | — | — | — |

### MenuGroup

value 标识分组，defaultValue 和 modelValue 决定单选组的选中项。支持禁用和标题插槽。

| 类别 | 映射 | 部分 | 平台差异 | 待补 |
| --- | --- | --- | --- | --- |
| 属性 | <code>value</code> <code>label</code> <code>type</code> <code>modelValue</code> <code>defaultValue</code> <code>disabled</code> | — | — | — |
| 事件 | <code>update:modelValue</code> | — | — | — |
| 插槽 | <code>default</code> <code>label</code> | — | — | — |

### MenuItem

MenuItemType 提供普通项、勾选项和分隔线。checkedState 绑定三态，checked 绑定布尔值。支持链接、危险状态、激活标记、可取消选择、标题、内容、快捷键与子项。

| 类别 | 映射 | 部分 | 平台差异 | 待补 |
| --- | --- | --- | --- | --- |
| 属性 | <code>value</code> <code>label</code> <code>shortcut</code> <code>content</code> <code>type</code> <code>checked</code> <code>defaultChecked</code> <code>textValue</code> <code>href</code> <code>disabled</code> <code>variant</code> <code>active</code> | — | — | — |
| 事件 | <code>select</code> <code>update:checked</code> | — | — | — |
| 插槽 | <code>default</code> <code>label</code> <code>shortcut</code> <code>content</code> <code>children</code> | — | — | — |

### SubMenu

树菜单与弹出菜单均支持受控及初始展开、禁用、标题、子项和展开内容。子级在菜单内展开。

| 类别 | 映射 | 部分 | 平台差异 | 待补 |
| --- | --- | --- | --- | --- |
| 属性 | <code>value</code> <code>label</code> <code>content</code> <code>disabled</code> <code>open</code> <code>defaultOpen</code> | — | — | — |
| 事件 | <code>update:open</code> | — | — | — |
| 插槽 | <code>default</code> <code>label</code> <code>content</code> | — | — | — |


## empty

[Vue API](https://shadcn.icecreamqaq.com/components/empty.html#signatures)

### Empty

使用 MediaVariant.Icon 展示带背景的图标。

| 类别 | 映射 | 部分 | 平台差异 | 待补 |
| --- | --- | --- | --- | --- |
| 属性 | <code>title</code> <code>description</code> <code>mediaVariant</code> <code>icon</code> <code>action</code> | <code>class</code> | — | — |
| 插槽 | <code>icon</code> <code>title</code> <code>description</code> <code>default</code> <code>action</code> | — | — | — |


## field

[Vue API](https://shadcn.icecreamqaq.com/components/field.html#signatures)

### Field

支持多条错误、横向布局、点击标签聚焦和校验时机。

| 类别 | 映射 | 部分 | 平台差异 | 待补 |
| --- | --- | --- | --- | --- |
| 属性 | <code>locale</code> <code>controlId</code> <code>label</code> <code>description</code> <code>errors</code> <code>error</code> <code>orientation</code> | <code>class</code> <code>required</code> | — | — |
| 插槽 | <code>default</code> <code>control</code> <code>label</code> <code>description</code> <code>error</code> | — | — | — |

### FieldSet

orientation 支持水平、垂直和 responsive 自适应。只传 labelWidth 时默认响应式，按字段组内容宽度 448 逻辑像素切换。

| 类别 | 映射 | 部分 | 平台差异 | 待补 |
| --- | --- | --- | --- | --- |
| 属性 | <code>legend</code> <code>legendVariant</code> <code>labelWidth</code> <code>orientation</code> | <code>locale</code> <code>class</code> | — | — |
| 插槽 | <code>default</code> <code>legend</code> <code>actions</code> | — | — | — |


## form

[Vue API](https://shadcn.icecreamqaq.com/components/form.html#signatures)

### Form

validationSchema 接受类型化验证器。fieldErrors 按字段名分发错误，asyncSchema 通过 ValidationRequest 完成校验，旧结果会失效。keepValues 可恢复字段状态。

| 类别 | 映射 | 部分 | 平台差异 | 待补 |
| --- | --- | --- | --- | --- |
| 属性 | <code>locale</code> <code>modelValue</code> <code>defaultValue</code> <code>initialValues</code> <code>validationSchema</code> <code>initialErrors</code> <code>initialTouched</code> <code>validateOnMount</code> <code>keepValues</code> <code>onSubmit</code> <code>onInvalidSubmit</code> | <code>name</code> | <code>as</code> | — |
| 事件 | <code>update:modelValue</code> | — | — | — |
| 插槽 | <code>default</code> | — | — | — |

### FormField

rules 支持类型化规则列表，rules(spec) 可转换字符串和字典。asyncRule 支持异步验证与失效处理，bails 控制首次失败停止。

| 类别 | 映射 | 部分 | 平台差异 | 待补 |
| --- | --- | --- | --- | --- |
| 属性 | <code>name</code> <code>modelValue</code> <code>defaultValue</code> <code>rules</code> <code>controlId</code> <code>label</code> <code>description</code> <code>error</code> <code>bails</code> <code>uncheckedValue</code> <code>validateOnInput</code> <code>validateOnChange</code> <code>validateOnBlur</code> <code>validateOnModelUpdate</code> <code>validateOnMount</code> <code>standalone</code> <code>keepValue</code> | <code>locale</code> | <code>as</code> <code>modelModifiers</code> | — |
| 事件 | <code>update:modelValue</code> | — | — | — |
| 插槽 | <code>default</code> <code>control</code> <code>label</code> <code>description</code> <code>error</code> | — | — | — |

### FormFieldArray

FieldArray(name) 提供追加、移动、更新和移除。列表由父级属性持有。

| 类别 | 映射 | 部分 | 平台差异 | 待补 |
| --- | --- | --- | --- | --- |
| 属性 | <code>name</code> | — | — | — |
| 插槽 | <code>default</code> | — | — | — |


## hover-card

[Vue API](https://shadcn.icecreamqaq.com/components/hover-card.html#signatures)

### HoverCard

contentProps 配置面板和悬停行为。 contentProps 支持 ContentAttributes、焦点目标、自动尺寸、锚点选项以及关闭前后回调。

| 类别 | 映射 | 部分 | 平台差异 | 待补 |
| --- | --- | --- | --- | --- |
| 属性 | <code>defaultOpen</code> <code>open</code> <code>openDelay</code> <code>closeDelay</code> <code>enableTouch</code> <code>content</code> <code>contentProps</code> | — | — | — |
| 事件 | <code>update:open</code> | — | — | — |
| 插槽 | <code>trigger</code> <code>content</code> <code>default</code> | — | — | — |


## image-viewer

[Vue API](https://shadcn.icecreamqaq.com/components/image-viewer.html#signatures)

### ImageViewer

defaultImages 传图片源列表，imageItems 传 ViewerImage 列表并保留 alt、key。renderThumbnail 和 renderImage 分别接收图片源或完整图片对象以及索引。点击缩略图打开对应图片。

| 类别 | 映射 | 部分 | 平台差异 | 待补 |
| --- | --- | --- | --- | --- |
| 属性 | <code>locale</code> <code>images</code> <code>defaultImages</code> <code>index</code> <code>defaultIndex</code> <code>open</code> <code>defaultOpen</code> <code>editable</code> | <code>class</code> | — | — |
| 事件 | <code>remove</code> <code>update:open</code> <code>update:index</code> <code>update:images</code> | — | — | — |
| 插槽 | <code>thumbnail</code> | — | — | — |


## input-otp

[Vue API](https://shadcn.icecreamqaq.com/components/input-otp.html#signatures)

### InputOtp

PinType 使用 InputType，按 type 和 mask 设置键盘及遮挡。保留数字过滤、分组、格宽高、renderCell 和 renderSeparator。

| 类别 | 映射 | 部分 | 平台差异 | 待补 |
| --- | --- | --- | --- | --- |
| 属性 | <code>maxlength</code> <code>textAlign</code> <code>containerClass</code> <code>defaultValue</code> <code>pasteTransformer</code> <code>autofocus</code> <code>disabled</code> <code>height</code> <code>minlength</code> <code>pattern</code> <code>placeholder</code> <code>readonly</code> <code>size</code> <code>type</code> <code>value</code> <code>width</code> <code>groups</code> <code>modelValue</code> <code>mask</code> | <code>name</code> <code>required</code> <code>class</code> | <code>inputmode</code> <code>pushPasswordManagerStrategy</code> <code>noScriptCssFallback</code> <code>nonce</code> <code>accept</code> <code>alt</code> <code>autocomplete</code> <code>capture</code> <code>checked</code> <code>crossorigin</code> <code>enterKeyHint</code> <code>form</code> <code>formaction</code> <code>formenctype</code> <code>formmethod</code> <code>formnovalidate</code> <code>formtarget</code> <code>indeterminate</code> <code>list</code> <code>max</code> <code>min</code> <code>multiple</code> <code>spellcheck</code> <code>src</code> <code>step</code> | — |
| 事件 | <code>blur</code> <code>select</code> <code>input</code> <code>change</code> <code>focus</code> <code>update:modelValue</code> <code>complete</code> | <code>mouseleave</code> <code>mouseover</code> <code>paste</code> | — | — |
| 插槽 | <code>separator</code> <code>cell</code> | — | — | — |


## input

[Vue API](https://shadcn.icecreamqaq.com/components/input.html#signatures)

### Input

size 使用宿主测得的 0 字形宽度，缺少测量器时回退到字体估算，width 优先。InputType 设置键盘、格式校验、掩码、日期时间与 RGB 编辑器及方向键步进。renderControl 可替换编辑区。

| 类别 | 映射 | 部分 | 平台差异 | 待补 |
| --- | --- | --- | --- | --- |
| 属性 | <code>prefix</code> <code>top</code> <code>suffix</code> <code>bottom</code> <code>locale</code> <code>modelValue</code> <code>defaultValue</code> <code>clearable</code> <code>clearLabel</code> <code>showCount</code> <code>size</code> <code>disabled</code> <code>autofocus</code> <code>type</code> <code>value</code> <code>style</code> <code>dir</code> <code>draggable</code> <code>hidden</code> <code>id</code> <code>placeholder</code> <code>tabindex</code> <code>role</code> <code>aria-disabled</code> <code>aria-hidden</code> <code>aria-invalid</code> <code>aria-label</code> <code>aria-readonly</code> <code>aria-required</code> <code>height</code> <code>maxlength</code> <code>minlength</code> <code>pattern</code> <code>readonly</code> <code>width</code> | <code>class</code> <code>name</code> <code>inert</code> <code>lang</code> <code>title</code> <code>color</code> <code>aria-describedby</code> <code>required</code> | <code>form</code> <code>formaction</code> <code>formenctype</code> <code>formmethod</code> <code>formnovalidate</code> <code>formtarget</code> <code>innerHTML</code> <code>accesskey</code> <code>contenteditable</code> <code>contextmenu</code> <code>enterkeyhint</code> <code>enterKeyHint</code> <code>spellcheck</code> <code>translate</code> <code>radiogroup</code> <code>about</code> <code>datatype</code> <code>inlist</code> <code>property</code> <code>resource</code> <code>typeof</code> <code>vocab</code> <code>autocapitalize</code> <code>autocorrect</code> <code>autosave</code> <code>itemprop</code> <code>itemscope</code> <code>itemtype</code> <code>itemid</code> <code>itemref</code> <code>results</code> <code>security</code> <code>unselectable</code> <code>inputmode</code> <code>is</code> <code>exportparts</code> <code>part</code> <code>aria-activedescendant</code> <code>aria-atomic</code> <code>aria-autocomplete</code> <code>aria-busy</code> <code>aria-checked</code> <code>aria-colcount</code> <code>aria-colindex</code> <code>aria-colspan</code> <code>aria-controls</code> <code>aria-current</code> <code>aria-details</code> <code>aria-dropeffect</code> <code>aria-errormessage</code> <code>aria-expanded</code> <code>aria-flowto</code> <code>aria-grabbed</code> <code>aria-haspopup</code> <code>aria-keyshortcuts</code> <code>aria-labelledby</code> <code>aria-level</code> <code>aria-live</code> <code>aria-modal</code> <code>aria-multiline</code> <code>aria-multiselectable</code> <code>aria-orientation</code> <code>aria-owns</code> <code>aria-placeholder</code> <code>aria-posinset</code> <code>aria-pressed</code> <code>aria-relevant</code> <code>aria-roledescription</code> <code>aria-rowcount</code> <code>aria-rowindex</code> <code>aria-rowspan</code> <code>aria-selected</code> <code>aria-setsize</code> <code>aria-sort</code> <code>aria-valuemax</code> <code>aria-valuemin</code> <code>aria-valuenow</code> <code>aria-valuetext</code> <code>list</code> <code>step</code> <code>accept</code> <code>alt</code> <code>autocomplete</code> <code>capture</code> <code>checked</code> <code>crossorigin</code> <code>indeterminate</code> <code>max</code> <code>min</code> <code>multiple</code> <code>src</code> | — |
| 事件 | <code>copy</code> <code>cut</code> <code>paste</code> <code>compositionend</code> <code>compositionstart</code> <code>compositionupdate</code> <code>drag</code> <code>dragend</code> <code>dragenter</code> <code>dragleave</code> <code>dragover</code> <code>dragstart</code> <code>drop</code> <code>focus</code> <code>blur</code> <code>change</code> <code>beforeinput</code> <code>input</code> <code>invalid</code> <code>keydown</code> <code>keyup</code> <code>dblclick</code> <code>select</code> <code>click</code> <code>contextmenu</code> <code>gotpointercapture</code> <code>lostpointercapture</code> <code>pointerdown</code> <code>pointermove</code> <code>pointerup</code> <code>pointercancel</code> <code>pointerenter</code> <code>pointerleave</code> <code>wheel</code> <code>cancel</code> <code>update:modelValue</code> <code>before-clear</code> <code>clear</code> | <code>focusin</code> <code>focusout</code> <code>reset</code> <code>submit</code> <code>keypress</code> <code>mousedown</code> <code>mouseenter</code> <code>mouseleave</code> <code>mousemove</code> <code>mouseout</code> <code>mouseover</code> <code>mouseup</code> <code>scroll</code> <code>scrollend</code> <code>touchcancel</code> <code>touchend</code> <code>touchmove</code> <code>touchstart</code> <code>auxclick</code> <code>pointerover</code> <code>pointerout</code> | <code>dragexit</code> <code>formdata</code> <code>fullscreenchange</code> <code>fullscreenerror</code> <code>load</code> <code>error</code> <code>abort</code> <code>canplay</code> <code>canplaythrough</code> <code>durationchange</code> <code>emptied</code> <code>encrypted</code> <code>ended</code> <code>loadeddata</code> <code>loadedmetadata</code> <code>loadstart</code> <code>pause</code> <code>play</code> <code>playing</code> <code>progress</code> <code>ratechange</code> <code>seeked</code> <code>seeking</code> <code>stalled</code> <code>suspend</code> <code>timeupdate</code> <code>volumechange</code> <code>waiting</code> <code>beforetoggle</code> <code>toggle</code> <code>animationcancel</code> <code>animationstart</code> <code>animationend</code> <code>animationiteration</code> <code>securitypolicyviolation</code> <code>transitioncancel</code> <code>transitionend</code> <code>transitionrun</code> <code>transitionstart</code> | — |
| 插槽 | <code>prefix</code> <code>top</code> <code>suffix</code> <code>bottom</code> <code>control</code> <code>count</code> | — | — | — |


## item

[Vue API](https://shadcn.icecreamqaq.com/components/item.html#signatures)

### Item

variant、size 和 mediaVariant 控制描边、柔和背景、紧凑排版以及媒体类型。

| 类别 | 映射 | 部分 | 平台差异 | 待补 |
| --- | --- | --- | --- | --- |
| 属性 | <code>variant</code> <code>size</code> <code>header</code> <code>media</code> <code>mediaVariant</code> <code>title</code> <code>description</code> <code>content</code> <code>actions</code> <code>footer</code> | <code>class</code> | <code>asChild</code> <code>as</code> | — |
| 插槽 | <code>default</code> <code>header</code> <code>media</code> <code>title</code> <code>description</code> <code>content</code> <code>actions</code> <code>footer</code> | — | — | — |

### ItemGroup

用垂直布局收集条目。

| 类别 | 映射 | 部分 | 平台差异 | 待补 |
| --- | --- | --- | --- | --- |
| 属性 | — | <code>class</code> | — | — |
| 插槽 | <code>default</code> | — | — | — |


## kbd

[Vue API](https://shadcn.icecreamqaq.com/components/kbd.html#signatures)

### Kbd

通过 renderKey 和 renderSeparator 自定义按键和连接符。

| 类别 | 映射 | 部分 | 平台差异 | 待补 |
| --- | --- | --- | --- | --- |
| 属性 | <code>keys</code> <code>separator</code> | <code>class</code> | — | — |
| 插槽 | <code>separator</code> <code>key</code> <code>default</code> | — | — | — |


## label

[Vue API](https://shadcn.icecreamqaq.com/components/label.html#signatures)

### Label

forId 指向同一窗口中的控件 id。

| 类别 | 映射 | 部分 | 平台差异 | 待补 |
| --- | --- | --- | --- | --- |
| 属性 | <code>for</code> | <code>class</code> | <code>asChild</code> <code>as</code> | — |
| 插槽 | <code>default</code> | — | — | — |


## marker

[Vue API](https://shadcn.icecreamqaq.com/components/marker.html#signatures)

### Marker

MarkerVariant 提供普通、分隔和边框样式。

| 类别 | 映射 | 部分 | 平台差异 | 待补 |
| --- | --- | --- | --- | --- |
| 属性 | <code>variant</code> <code>icon</code> | <code>class</code> | <code>asChild</code> <code>as</code> | — |
| 插槽 | <code>default</code> <code>icon</code> | — | — | — |


## menu

[Vue API](https://shadcn.icecreamqaq.com/components/menu.html#signatures)

### Menu

支持 Option 列表及 children 树、标签、图标、徽标、操作和内容插槽。菜单由业务值标识。

| 类别 | 映射 | 部分 | 平台差异 | 待补 |
| --- | --- | --- | --- | --- |
| 属性 | <code>modelValue</code> <code>defaultValue</code> <code>expandedKeys</code> <code>defaultExpandedKeys</code> <code>options</code> <code>renderLabel</code> | <code>class</code> | — | — |
| 事件 | <code>select</code> <code>update:modelValue</code> <code>update:expandedKeys</code> | — | — | — |
| 插槽 | <code>default</code> <code>label</code> | — | — | — |

### MenuGroup

value 标识分组，defaultValue 和 modelValue 决定单选组的选中项。支持禁用和标题插槽。

| 类别 | 映射 | 部分 | 平台差异 | 待补 |
| --- | --- | --- | --- | --- |
| 属性 | <code>value</code> <code>label</code> <code>type</code> <code>modelValue</code> <code>defaultValue</code> <code>disabled</code> | — | — | — |
| 事件 | <code>update:modelValue</code> | — | — | — |
| 插槽 | <code>default</code> <code>label</code> | — | — | — |

### MenuItem

MenuItemType 提供普通项、勾选项和分隔线。checkedState 绑定三态，checked 绑定布尔值。支持链接、危险状态、激活标记、可取消选择、标题、内容、快捷键与子项。

| 类别 | 映射 | 部分 | 平台差异 | 待补 |
| --- | --- | --- | --- | --- |
| 属性 | <code>value</code> <code>label</code> <code>shortcut</code> <code>content</code> <code>type</code> <code>checked</code> <code>defaultChecked</code> <code>textValue</code> <code>href</code> <code>disabled</code> <code>variant</code> <code>active</code> | — | — | — |
| 事件 | <code>select</code> <code>update:checked</code> | — | — | — |
| 插槽 | <code>default</code> <code>label</code> <code>shortcut</code> <code>content</code> <code>children</code> | — | — | — |

### SubMenu

树菜单与弹出菜单均支持受控及初始展开、禁用、标题、子项和展开内容。子级在菜单内展开。

| 类别 | 映射 | 部分 | 平台差异 | 待补 |
| --- | --- | --- | --- | --- |
| 属性 | <code>value</code> <code>label</code> <code>content</code> <code>disabled</code> <code>open</code> <code>defaultOpen</code> | — | — | — |
| 事件 | <code>update:open</code> | — | — | — |
| 插槽 | <code>default</code> <code>label</code> <code>content</code> | — | — | — |


## menubar

[Vue API](https://shadcn.icecreamqaq.com/components/menubar.html#signatures)

### Menubar

每个顶层 Option 创建单独的 DropdownMenu，MenuOptions 支持分组、单选、勾选、分隔线与递归子菜单。modelValue 表示顶层项，onSelect 返回选中项。

| 类别 | 映射 | 部分 | 平台差异 | 待补 |
| --- | --- | --- | --- | --- |
| 属性 | <code>modelValue</code> <code>defaultValue</code> <code>dir</code> <code>loop</code> <code>unmountOnHide</code> <code>options</code> <code>renderLabel</code> | <code>class</code> | — | — |
| 事件 | <code>select</code> <code>update:modelValue</code> | — | — | — |
| 插槽 | <code>default</code> <code>label</code> | — | — | — |

### MenuGroup

value 标识分组，defaultValue 和 modelValue 决定单选组的选中项。支持禁用和标题插槽。

| 类别 | 映射 | 部分 | 平台差异 | 待补 |
| --- | --- | --- | --- | --- |
| 属性 | <code>value</code> <code>label</code> <code>type</code> <code>modelValue</code> <code>defaultValue</code> <code>disabled</code> | — | — | — |
| 事件 | <code>update:modelValue</code> | — | — | — |
| 插槽 | <code>default</code> <code>label</code> | — | — | — |

### MenuItem

MenuItemType 提供普通项、勾选项和分隔线。checkedState 绑定三态，checked 绑定布尔值。支持链接、危险状态、激活标记、可取消选择、标题、内容、快捷键与子项。

| 类别 | 映射 | 部分 | 平台差异 | 待补 |
| --- | --- | --- | --- | --- |
| 属性 | <code>value</code> <code>label</code> <code>shortcut</code> <code>content</code> <code>type</code> <code>checked</code> <code>defaultChecked</code> <code>textValue</code> <code>href</code> <code>disabled</code> <code>variant</code> <code>active</code> | — | — | — |
| 事件 | <code>select</code> <code>update:checked</code> | — | — | — |
| 插槽 | <code>default</code> <code>label</code> <code>shortcut</code> <code>content</code> <code>children</code> | — | — | — |

### SubMenu

树菜单与弹出菜单均支持受控及初始展开、禁用、标题、子项和展开内容。子级在菜单内展开。

| 类别 | 映射 | 部分 | 平台差异 | 待补 |
| --- | --- | --- | --- | --- |
| 属性 | <code>value</code> <code>label</code> <code>content</code> <code>disabled</code> <code>open</code> <code>defaultOpen</code> | — | — | — |
| 事件 | <code>update:open</code> | — | — | — |
| 插槽 | <code>default</code> <code>label</code> <code>content</code> | — | — | — |


## message-scroller

[Vue API](https://shadcn.icecreamqaq.com/components/message-scroller.html#signatures)

### MessageScroller

viewportProps 和 contentProps 配置样式。viewportAttributes、contentAttributes 和 spacerAttributes 分别控制视口、内容和占位元素的标识、语义、事件与样式。

| 类别 | 映射 | 部分 | 平台差异 | 待补 |
| --- | --- | --- | --- | --- |
| 属性 | <code>autoScroll</code> <code>defaultScrollPosition</code> <code>scrollPosition</code> <code>scrollEdgeThreshold</code> <code>scrollPreviousItemPeek</code> <code>scrollMargin</code> <code>locale</code> <code>viewportProps</code> <code>contentProps</code> <code>preserveScrollOnPrepend</code> <code>showScrollButton</code> | <code>class</code> | — | — |
| 事件 | <code>update:scrollPosition</code> | — | — | — |
| 插槽 | <code>default</code> <code>controls</code> | — | — | — |

### MessageScrollerButton

direction 选择起点或终点。behavior 支持平滑或立即滚动，尾部插槽可替换内置箭头。

| 类别 | 映射 | 部分 | 平台差异 | 待补 |
| --- | --- | --- | --- | --- |
| 属性 | <code>direction</code> <code>behavior</code> <code>variant</code> <code>size</code> | <code>locale</code> <code>class</code> | — | — |
| 插槽 | <code>default</code> | — | — | — |

### MessageScrollerItem

messageId 配合 scrollAnchor 注册消息，供滚动区报告可见消息和当前锚点。

| 类别 | 映射 | 部分 | 平台差异 | 待补 |
| --- | --- | --- | --- | --- |
| 属性 | <code>messageId</code> <code>scrollAnchor</code> | <code>class</code> | — | — |
| 插槽 | <code>default</code> | — | — | — |

### MessageScrollerProvider

受控 scrollPosition 支持 ScrollPosition.Start、End、LastAnchor、At(偏移)，手动滚动会回写端点或偏移。原有 Float 模型仍可使用。

| 类别 | 映射 | 部分 | 平台差异 | 待补 |
| --- | --- | --- | --- | --- |
| 属性 | <code>autoScroll</code> <code>defaultScrollPosition</code> <code>scrollPosition</code> <code>scrollEdgeThreshold</code> <code>scrollPreviousItemPeek</code> <code>scrollMargin</code> | <code>locale</code> | — | — |
| 事件 | <code>update:scrollPosition</code> | — | — | — |
| 插槽 | <code>default</code> | — | — | — |


## message

[Vue API](https://shadcn.icecreamqaq.com/components/message.html#signatures)

### Message

align 控制起始端或末端。保留 end 简写。

| 类别 | 映射 | 部分 | 平台差异 | 待补 |
| --- | --- | --- | --- | --- |
| 属性 | <code>avatar</code> <code>header</code> <code>footer</code> <code>align</code> | <code>class</code> | <code>asChild</code> <code>as</code> | — |
| 插槽 | <code>default</code> <code>avatar</code> <code>header</code> <code>footer</code> | — | — | — |


## native-select

[Vue API](https://shadcn.icecreamqaq.com/components/native-select.html#signatures)

### NativeSelect

桌面下拉选择与键盘快速定位，不调用 HTML 原生 select。

| 类别 | 映射 | 部分 | 平台差异 | 待补 |
| --- | --- | --- | --- | --- |
| 属性 | <code>modelValue</code> <code>defaultValue</code> <code>multiple</code> <code>options</code> <code>disabled</code> | <code>class</code> | — | — |
| 事件 | <code>update:modelValue</code> | — | — | — |
| 插槽 | <code>default</code> | — | — | — |


## navigation-menu

[Vue API](https://shadcn.icecreamqaq.com/components/navigation-menu.html#signatures)

### NavigationMenu

viewport 选择共享内容区或就地展示，renderContent 可接收选项，unmountOnHide 控制隐藏内容的生命周期。

| 类别 | 映射 | 部分 | 平台差异 | 待补 |
| --- | --- | --- | --- | --- |
| 属性 | <code>modelValue</code> <code>defaultValue</code> <code>dir</code> <code>orientation</code> <code>delayDuration</code> <code>skipDelayDuration</code> <code>disableClickTrigger</code> <code>disableHoverTrigger</code> <code>disablePointerLeaveClose</code> <code>unmountOnHide</code> <code>viewport</code> <code>indicator</code> <code>options</code> <code>renderLabel</code> | <code>class</code> | <code>asChild</code> <code>as</code> | — |
| 事件 | <code>select</code> <code>update:modelValue</code> | — | — | — |
| 插槽 | <code>default</code> <code>label</code> <code>content</code> | — | — | — |

### MenuItem

MenuItemType 提供普通项、勾选项和分隔线。checkedState 绑定三态，checked 绑定布尔值。支持链接、危险状态、激活标记、可取消选择、标题、内容、快捷键与子项。

| 类别 | 映射 | 部分 | 平台差异 | 待补 |
| --- | --- | --- | --- | --- |
| 属性 | <code>value</code> <code>label</code> <code>shortcut</code> <code>content</code> <code>type</code> <code>checked</code> <code>defaultChecked</code> <code>textValue</code> <code>href</code> <code>disabled</code> <code>variant</code> <code>active</code> | — | — | — |
| 事件 | <code>select</code> <code>update:checked</code> | — | — | — |
| 插槽 | <code>default</code> <code>label</code> <code>shortcut</code> <code>content</code> <code>children</code> | — | — | — |

### SubMenu

树菜单与弹出菜单均支持受控及初始展开、禁用、标题、子项和展开内容。子级在菜单内展开。

| 类别 | 映射 | 部分 | 平台差异 | 待补 |
| --- | --- | --- | --- | --- |
| 属性 | <code>value</code> <code>label</code> <code>content</code> <code>disabled</code> <code>open</code> <code>defaultOpen</code> | — | — | — |
| 事件 | <code>update:open</code> | — | — | — |
| 插槽 | <code>default</code> <code>label</code> <code>content</code> | — | — | — |


## number-field

[Vue API](https://shadcn.icecreamqaq.com/components/number-field.html#signatures)

### NumberField

NumberFormatOptions 提供整数、小数和有效位数、舍入、分组、符号、货币、百分比、单位、科学、工程和紧凑格式以及反向解析。特殊地区规则可通过 formatValue、parseValue 覆盖。

| 类别 | 映射 | 部分 | 平台差异 | 待补 |
| --- | --- | --- | --- | --- |
| 属性 | <code>disabled</code> <code>id</code> <code>step</code> <code>modelValue</code> <code>defaultValue</code> <code>max</code> <code>min</code> <code>readonly</code> <code>stepSnapping</code> <code>allowInvalid</code> <code>keepValueOnUnparsableInput</code> <code>focusOnChange</code> <code>formatOptions</code> <code>disableWheelChange</code> <code>invertWheelChange</code> <code>startingValue</code> <code>locale</code> <code>inputProps</code> <code>unit</code> | <code>name</code> <code>required</code> <code>class</code> | <code>asChild</code> <code>as</code> | — |
| 事件 | <code>update:modelValue</code> | — | — | — |
| 插槽 | <code>decrement</code> <code>increment</code> <code>unit</code> | — | — | — |


## pagination

[Vue API](https://shadcn.icecreamqaq.com/components/pagination.html#signatures)

### Pagination

renderPage(page, active) 和 renderEllipsis(index) 分别渲染页码和省略项。按页命名的插槽优先。

| 类别 | 映射 | 部分 | 平台差异 | 待补 |
| --- | --- | --- | --- | --- |
| 属性 | <code>disabled</code> <code>page</code> <code>defaultPage</code> <code>total</code> <code>siblingCount</code> <code>showEdges</code> <code>clampPage</code> <code>aria-label</code> <code>locale</code> <code>itemsPerPage</code> <code>defaultItemsPerPage</code> <code>pageSizes</code> <code>pageSizeLabel</code> <code>showTotal</code> <code>showFirstLast</code> | <code>class</code> | <code>asChild</code> <code>as</code> | — |
| 事件 | <code>update:page</code> <code>update:itemsPerPage</code> | — | — | — |
| 插槽 | <code>total</code> <code>first</code> <code>prev</code> <code>page</code> <code>ellipsis</code> <code>next</code> <code>last</code> | — | — | — |


## pin-input

[Vue API](https://shadcn.icecreamqaq.com/components/pin-input.html#signatures)

### PinInput

PinType 切换数字、文本、密码。renderCell 提供索引、显示字符、占位和焦点，renderSeparator 按分组调用。

| 类别 | 映射 | 部分 | 平台差异 | 待补 |
| --- | --- | --- | --- | --- |
| 属性 | <code>modelValue</code> <code>defaultValue</code> <code>placeholder</code> <code>mask</code> <code>requireComplete</code> <code>type</code> <code>dir</code> <code>disabled</code> <code>id</code> <code>locale</code> <code>groups</code> <code>length</code> | <code>class</code> <code>name</code> <code>required</code> | <code>otp</code> <code>asChild</code> <code>as</code> | — |
| 事件 | <code>update:modelValue</code> <code>complete</code> | — | — | — |
| 插槽 | <code>separator</code> <code>cell</code> | — | — | — |


## popover

[Vue API](https://shadcn.icecreamqaq.com/components/popover.html#signatures)

### Popover

contentProps 可定制面板尺寸、位置、外部点击和焦点。 contentProps 支持 ContentAttributes、焦点目标、自动尺寸、锚点选项以及关闭前后回调。

| 类别 | 映射 | 部分 | 平台差异 | 待补 |
| --- | --- | --- | --- | --- |
| 属性 | <code>defaultOpen</code> <code>open</code> <code>modal</code> <code>unmountOnHide</code> <code>content</code> <code>contentProps</code> | — | — | — |
| 事件 | <code>update:open</code> | — | — | — |
| 插槽 | <code>anchor</code> <code>trigger</code> <code>content</code> <code>default</code> | — | — | — |

### Popconfirm

contentProps 在锚定确认框上配置原生面板。 contentProps 支持 ContentAttributes、焦点目标、自动尺寸、锚点选项以及关闭前后回调。

| 类别 | 映射 | 部分 | 平台差异 | 待补 |
| --- | --- | --- | --- | --- |
| 属性 | <code>open</code> <code>defaultOpen</code> <code>title</code> <code>description</code> <code>confirmLabel</code> <code>cancelLabel</code> <code>contentProps</code> | <code>locale</code> <code>class</code> | — | — |
| 事件 | <code>cancel</code> <code>confirm</code> <code>update:open</code> | — | — | — |
| 插槽 | <code>trigger</code> <code>title</code> <code>description</code> <code>confirm-label</code> <code>cancel-label</code> | — | — | — |


## progress

[Vue API](https://shadcn.icecreamqaq.com/components/progress.html#signatures)

### Progress

支持成功、警告、信息、危险和异常状态。renderValue 接收值、上限、百分比和状态。

| 类别 | 映射 | 部分 | 平台差异 | 待补 |
| --- | --- | --- | --- | --- |
| 属性 | <code>modelValue</code> <code>max</code> <code>getValueLabel</code> <code>getValueText</code> <code>aria-label</code> <code>locale</code> <code>showText</code> <code>status</code> | <code>class</code> | <code>asChild</code> <code>as</code> | — |
| 插槽 | <code>default</code> <code>text</code> | — | — | — |


## questionnaire

[Vue API](https://shadcn.icecreamqaq.com/components/questionnaire.html#signatures)

### Questionnaire

items 或 QuestionnaireItem 声明题目，shortcutMode 选择字母、数字或关闭。QuestionSlots 提供标题、说明、输入和选项插槽。onAnswers 返回带状态的答案列表。

| 类别 | 映射 | 部分 | 平台差异 | 待补 |
| --- | --- | --- | --- | --- |
| 属性 | <code>locale</code> <code>item</code> <code>defaultItem</code> <code>items</code> <code>noValidate</code> <code>shortcuts</code> <code>showProgress</code> <code>previousLabel</code> <code>nextLabel</code> <code>skipLabel</code> <code>submitLabel</code> | <code>class</code> | — | — |
| 事件 | <code>reset</code> <code>submit</code> <code>update:item</code> | — | — | — |
| 插槽 | <code>default</code> <code>title</code> <code>description</code> <code>error</code> <code>input</code> <code>choice</code> <code>progress</code> <code>actions</code> <code>previous-label</code> <code>next-label</code> <code>skip-label</code> <code>submit-label</code> | — | — | — |

### QuestionnaireChoice

value 保存提交值，content 收到选中状态，列表项的 renderChoice 收到完整 ChoiceScope。

| 类别 | 映射 | 部分 | 平台差异 | 待补 |
| --- | --- | --- | --- | --- |
| 属性 | <code>checked</code> <code>label</code> <code>description</code> <code>defaultChecked</code> <code>disabled</code> <code>value</code> | <code>class</code> | — | — |
| 事件 | <code>change</code> <code>update:checked</code> | — | — | — |
| 插槽 | <code>default</code> <code>label</code> <code>description</code> | — | — | — |

### QuestionnaireInput

与 Input 共用 InputType、软键盘选项、遮挡、格式校验、日期和时间编辑器。

| 类别 | 映射 | 部分 | 平台差异 | 待补 |
| --- | --- | --- | --- | --- |
| 属性 | <code>defaultValue</code> <code>disabled</code> <code>modelValue</code> <code>type</code> | <code>class</code> | — | — |
| 事件 | <code>update:modelValue</code> | — | — | — |

### QuestionnaireItem

onUpdateStatus 观察输入、有效选项、外部模型、跳过和自定义正文中的原生控件，状态改变时才触发。验证结果使用独立回调。

| 类别 | 映射 | 部分 | 平台差异 | 待补 |
| --- | --- | --- | --- | --- |
| 属性 | <code>title</code> <code>label</code> <code>description</code> <code>error</code> <code>choices</code> <code>inputProps</code> <code>disabled</code> <code>invalid</code> <code>multiple</code> <code>skipped</code> <code>defaultSkipped</code> <code>required</code> | <code>locale</code> <code>class</code> <code>name</code> | — | — |
| 事件 | <code>update:status</code> <code>update:skipped</code> | — | — | — |
| 插槽 | <code>default</code> <code>title</code> <code>label</code> <code>description</code> <code>error</code> <code>input</code> <code>choice</code> | — | — | — |


## radio-group

[Vue API](https://shadcn.icecreamqaq.com/components/radio-group.html#signatures)

### RadioGroup

通过 RadioType.Radio 和 RadioType.Button 切换选项展示方式。

| 类别 | 映射 | 部分 | 平台差异 | 待补 |
| --- | --- | --- | --- | --- |
| 属性 | <code>modelValue</code> <code>defaultValue</code> <code>disabled</code> <code>orientation</code> <code>dir</code> <code>loop</code> <code>type</code> <code>options</code> <code>renderLabel</code> | <code>name</code> <code>required</code> <code>class</code> | <code>asChild</code> <code>as</code> | — |
| 事件 | <code>update:modelValue</code> | — | — | — |
| 插槽 | <code>default</code> <code>label</code> | — | — | — |

### RadioButton

RadioGroupScope.RadioButton 的 onSelect 可独立于组值变更接收激活事件。

| 类别 | 映射 | 部分 | 平台差异 | 待补 |
| --- | --- | --- | --- | --- |
| 属性 | <code>disabled</code> <code>value</code> <code>label</code> | <code>name</code> <code>id</code> <code>required</code> <code>class</code> | <code>asChild</code> <code>as</code> | — |
| 事件 | <code>select</code> | — | — | — |
| 插槽 | <code>label</code> <code>default</code> | — | — | — |

### RadioGroupItem

RadioGroupItem 使用 indicator 自定义选中标记。控件仅在当前项被选中时挂载该插槽。

| 类别 | 映射 | 部分 | 平台差异 | 待补 |
| --- | --- | --- | --- | --- |
| 属性 | <code>disabled</code> <code>value</code> <code>label</code> | <code>name</code> <code>id</code> <code>required</code> <code>class</code> | <code>asChild</code> <code>as</code> | — |
| 插槽 | <code>indicator</code> <code>label</code> <code>default</code> | — | — | — |


## range-calendar

[Vue API](https://shadcn.icecreamqaq.com/components/range-calendar.html#signatures)

### RangeCalendar

preventDeselect 限制取消已选日期，renderHeading 自定义月份标题，支持自定义日期单元格。

| 类别 | 映射 | 部分 | 平台差异 | 待补 |
| --- | --- | --- | --- | --- |
| 属性 | <code>disabled</code> <code>dir</code> <code>placeholder</code> <code>modelValue</code> <code>defaultValue</code> <code>readonly</code> <code>defaultPlaceholder</code> <code>pagedNavigation</code> <code>preventDeselect</code> <code>weekStartsOn</code> <code>weekdayFormat</code> <code>calendarLabel</code> <code>fixedWeeks</code> <code>maxValue</code> <code>minValue</code> <code>numberOfMonths</code> <code>initialFocus</code> <code>isDateDisabled</code> <code>isDateUnavailable</code> <code>nextPage</code> <code>prevPage</code> <code>disableDaysOutsideCurrentView</code> <code>allowNonContiguousRanges</code> <code>maximumDays</code> <code>isDateHighlightable</code> <code>fixedDate</code> <code>locale</code> | <code>class</code> | <code>asChild</code> <code>as</code> | — |
| 事件 | <code>update:modelValue</code> <code>update:placeholder</code> <code>update:validModelValue</code> <code>update:startValue</code> | — | — | — |
| 插槽 | <code>calendar-heading</code> <code>calendar-prev-icon</code> <code>calendar-next-icon</code> <code>day</code> | — | — | — |


## resizable

[Vue API](https://shadcn.icecreamqaq.com/components/resizable.html#signatures)

### ResizablePanelGroup

layout、defaultLayout 和 PanelStorage 使用同一尺寸向量。扣除分隔柄后统一计算，支持拖动、键盘、外部模型和容器缩放。

| 类别 | 映射 | 部分 | 平台差异 | 待补 |
| --- | --- | --- | --- | --- |
| 属性 | <code>id</code> <code>autoSaveId</code> <code>direction</code> <code>keyboardResizeBy</code> <code>storage</code> <code>handleProps</code> <code>layout</code> <code>defaultLayout</code> | <code>class</code> | <code>asChild</code> <code>as</code> | — |
| 事件 | <code>layout</code> <code>update:layout</code> | — | — | — |
| 插槽 | <code>default</code> <code>handle</code> | — | — | — |

### ResizableHandle

tabIndex 影响键盘顺序。hitAreaMargins 按逻辑像素扩展点击区域，未按触摸和鼠标区分两套边距。

| 类别 | 映射 | 部分 | 平台差异 | 待补 |
| --- | --- | --- | --- | --- |
| 属性 | <code>tabindex</code> <code>disabled</code> <code>withHandle</code> | <code>id</code> <code>hitAreaMargins</code> <code>class</code> | <code>nonce</code> <code>asChild</code> <code>as</code> | — |
| 事件 | <code>dragging</code> | — | — | — |
| 插槽 | <code>default</code> | — | — | — |

### ResizablePanel

sizeUnit 指定像素或百分比，按 order 排列。包括末项在内的每块面板都支持独立折叠、展开、恢复尺寸和回调。Shift + Enter 操作分隔柄后一块。

| 类别 | 映射 | 部分 | 平台差异 | 待补 |
| --- | --- | --- | --- | --- |
| 属性 | <code>collapsedSize</code> <code>collapsible</code> <code>defaultSize</code> <code>maxSize</code> <code>minSize</code> <code>order</code> <code>sizeUnit</code> <code>size</code> <code>collapsed</code> <code>defaultCollapsed</code> | <code>id</code> | <code>asChild</code> <code>as</code> | — |
| 事件 | <code>resize</code> <code>collapse</code> <code>expand</code> <code>update:size</code> <code>update:collapsed</code> | — | — | — |
| 插槽 | <code>default</code> | — | — | — |


## scroll-area

[Vue API](https://shadcn.icecreamqaq.com/components/scroll-area.html#signatures)

### ScrollArea

控制滚动轴、滚动条显示方式和隐藏时间。

| 类别 | 映射 | 部分 | 平台差异 | 待补 |
| --- | --- | --- | --- | --- |
| 属性 | <code>type</code> <code>dir</code> <code>scrollHideDelay</code> <code>scrollbars</code> | <code>class</code> | <code>asChild</code> <code>as</code> | — |
| 插槽 | <code>default</code> | — | — | — |


## select

[Vue API](https://shadcn.icecreamqaq.com/components/select.html#signatures)

### Select

by 接受值比较函数，renderValue 接收选项列表。nullableValue 用于空表单提交，clearValue 用于清空模型。title 提供悬停提示，标签、说明与错误文本通过原生语义树提供，未复刻浏览器 ARIA 关系图。 contentProps 支持 ContentAttributes、焦点目标、自动尺寸、锚点选项以及关闭前后回调。

| 类别 | 映射 | 部分 | 平台差异 | 待补 |
| --- | --- | --- | --- | --- |
| 属性 | <code>disabled</code> <code>dir</code> <code>open</code> <code>defaultOpen</code> <code>nullableValue</code> <code>options</code> <code>multiple</code> <code>modelValue</code> <code>defaultValue</code> <code>by</code> <code>ariaLabel</code> <code>placeholder</code> <code>renderOption</code> <code>renderValue</code> <code>id</code> <code>title</code> <code>aria-label</code> <code>locale</code> <code>contentProps</code> <code>size</code> <code>clearable</code> <code>clearLabel</code> <code>clearValue</code> | <code>name</code> <code>required</code> <code>aria-describedby</code> <code>aria-errormessage</code> <code>aria-invalid</code> <code>aria-labelledby</code> | <code>autocomplete</code> | — |
| 事件 | <code>focus</code> <code>blur</code> <code>clear</code> <code>update:modelValue</code> <code>update:open</code> <code>before-clear</code> | — | — | — |
| 插槽 | <code>default</code> <code>option</code> <code>group-label</code> <code>value</code> <code>options</code> | — | — | — |

### Option

选项键保留调用方类型，支持独立搜索文本。

| 类别 | 映射 | 部分 | 平台差异 | 待补 |
| --- | --- | --- | --- | --- |
| 属性 | <code>label</code> <code>value</code> <code>disabled</code> <code>textValue</code> | — | — | — |
| 插槽 | <code>label</code> <code>default</code> | — | — | — |

### OptionGroup

renderLabel 自定义分组标题，组禁用向下传递。

| 类别 | 映射 | 部分 | 平台差异 | 待补 |
| --- | --- | --- | --- | --- |
| 属性 | <code>label</code> <code>disabled</code> | — | — | — |
| 插槽 | <code>label</code> <code>default</code> | — | — | — |


## separator

[Vue API](https://shadcn.icecreamqaq.com/components/separator.html#signatures)

### Separator

装饰模式跳过无障碍树。

| 类别 | 映射 | 部分 | 平台差异 | 待补 |
| --- | --- | --- | --- | --- |
| 属性 | <code>orientation</code> <code>decorative</code> | <code>class</code> | <code>asChild</code> <code>as</code> | — |


## sheet

[Vue API](https://shadcn.icecreamqaq.com/components/sheet.html#signatures)

### Sheet

contentProps 可配置停靠侧、尺寸、焦点和关闭行为。 contentProps 支持 ContentAttributes、焦点目标、自动尺寸、锚点选项以及关闭前后回调。

| 类别 | 映射 | 部分 | 平台差异 | 待补 |
| --- | --- | --- | --- | --- |
| 属性 | <code>open</code> <code>defaultOpen</code> <code>modal</code> <code>unmountOnHide</code> <code>locale</code> <code>content</code> <code>title</code> <code>description</code> <code>footer</code> <code>contentProps</code> | — | — | — |
| 事件 | <code>update:open</code> | — | — | — |
| 插槽 | <code>trigger</code> <code>title</code> <code>description</code> <code>content</code> <code>default</code> <code>footer</code> | — | — | — |


## sidebar

[Vue API](https://shadcn.icecreamqaq.com/components/sidebar.html#signatures)

### Sidebar

Side 和 SidebarVariant 控制方向与常规、悬浮、内嵌样式。content 替换侧栏内容。

| 类别 | 映射 | 部分 | 平台差异 | 待补 |
| --- | --- | --- | --- | --- |
| 属性 | <code>side</code> <code>variant</code> <code>collapsible</code> <code>modelValue</code> <code>defaultValue</code> <code>expandedKeys</code> <code>defaultExpandedKeys</code> <code>locale</code> <code>items</code> <code>rail</code> | <code>class</code> | — | — |
| 事件 | <code>select</code> <code>update:modelValue</code> <code>update:expandedKeys</code> | — | — | — |
| 插槽 | <code>default</code> <code>header</code> <code>content</code> <code>footer</code> <code>label</code> | — | — | — |

### SidebarGroup

支持 renderLabel、action 和内容插槽。

| 类别 | 映射 | 部分 | 平台差异 | 待补 |
| --- | --- | --- | --- | --- |
| 属性 | <code>label</code> | <code>class</code> | — | — |
| 插槽 | <code>default</code> <code>label</code> <code>action</code> <code>content</code> | — | — | — |

### SidebarInset

占用剩余空间的内容区域。

| 类别 | 映射 | 部分 | 平台差异 | 待补 |
| --- | --- | --- | --- | --- |
| 属性 | — | <code>class</code> | — | — |
| 插槽 | <code>default</code> | — | — | — |

### SidebarMenuItem

支持传入 Option 或声明图标、标签、操作、子项、提示内容和选择回调。

| 类别 | 映射 | 部分 | 平台差异 | 待补 |
| --- | --- | --- | --- | --- |
| 属性 | <code>value</code> <code>option</code> <code>href</code> <code>label</code> <code>tooltip</code> <code>icon</code> <code>badge</code> <code>disabled</code> | <code>class</code> | — | — |
| 事件 | <code>select</code> | — | — | — |
| 插槽 | <code>tooltip</code> <code>icon</code> <code>label</code> <code>default</code> <code>badge</code> <code>action</code> <code>children</code> | — | — | — |

### SidebarProvider

既可绑定 open，也可用 defaultOpen 初始化本地侧栏状态，主内容插槽获得属性引用。

| 类别 | 映射 | 部分 | 平台差异 | 待补 |
| --- | --- | --- | --- | --- |
| 属性 | <code>defaultOpen</code> <code>open</code> | <code>locale</code> <code>class</code> | <code>openMobile</code> <code>defaultOpenMobile</code> | — |
| 事件 | <code>update:open</code> | — | <code>update:openMobile</code> | — |
| 插槽 | <code>default</code> <code>main</code> | — | — | — |

### SidebarTrigger

type 和 value 配置原生按钮行为及提交值。

| 类别 | 映射 | 部分 | 平台差异 | 待补 |
| --- | --- | --- | --- | --- |
| 属性 | <code>locale</code> <code>type</code> <code>value</code> | <code>class</code> <code>autofocus</code> <code>disabled</code> <code>name</code> <code>style</code> <code>dir</code> <code>draggable</code> <code>hidden</code> <code>id</code> <code>inert</code> <code>lang</code> <code>tabindex</code> <code>title</code> <code>role</code> <code>color</code> <code>aria-describedby</code> <code>aria-disabled</code> <code>aria-hidden</code> <code>aria-invalid</code> <code>aria-label</code> <code>aria-readonly</code> <code>aria-required</code> | <code>form</code> <code>formaction</code> <code>formenctype</code> <code>formmethod</code> <code>formnovalidate</code> <code>formtarget</code> <code>innerHTML</code> <code>accesskey</code> <code>contenteditable</code> <code>contextmenu</code> <code>enterkeyhint</code> <code>enterKeyHint</code> <code>placeholder</code> <code>spellcheck</code> <code>translate</code> <code>radiogroup</code> <code>about</code> <code>datatype</code> <code>inlist</code> <code>prefix</code> <code>property</code> <code>resource</code> <code>typeof</code> <code>vocab</code> <code>autocapitalize</code> <code>autocorrect</code> <code>autosave</code> <code>itemprop</code> <code>itemscope</code> <code>itemtype</code> <code>itemid</code> <code>itemref</code> <code>results</code> <code>security</code> <code>unselectable</code> <code>inputmode</code> <code>is</code> <code>exportparts</code> <code>part</code> <code>aria-activedescendant</code> <code>aria-atomic</code> <code>aria-autocomplete</code> <code>aria-busy</code> <code>aria-checked</code> <code>aria-colcount</code> <code>aria-colindex</code> <code>aria-colspan</code> <code>aria-controls</code> <code>aria-current</code> <code>aria-details</code> <code>aria-dropeffect</code> <code>aria-errormessage</code> <code>aria-expanded</code> <code>aria-flowto</code> <code>aria-grabbed</code> <code>aria-haspopup</code> <code>aria-keyshortcuts</code> <code>aria-labelledby</code> <code>aria-level</code> <code>aria-live</code> <code>aria-modal</code> <code>aria-multiline</code> <code>aria-multiselectable</code> <code>aria-orientation</code> <code>aria-owns</code> <code>aria-placeholder</code> <code>aria-posinset</code> <code>aria-pressed</code> <code>aria-relevant</code> <code>aria-roledescription</code> <code>aria-rowcount</code> <code>aria-rowindex</code> <code>aria-rowspan</code> <code>aria-selected</code> <code>aria-setsize</code> <code>aria-sort</code> <code>aria-valuemax</code> <code>aria-valuemin</code> <code>aria-valuenow</code> <code>aria-valuetext</code> | — |
| 事件 | <code>compositionend</code> <code>compositionstart</code> <code>compositionupdate</code> <code>drag</code> <code>dragend</code> <code>dragenter</code> <code>dragleave</code> <code>dragover</code> <code>dragstart</code> <code>drop</code> <code>focus</code> <code>blur</code> <code>keydown</code> <code>keyup</code> <code>dblclick</code> <code>click</code> <code>contextmenu</code> <code>gotpointercapture</code> <code>lostpointercapture</code> <code>pointerdown</code> <code>pointermove</code> <code>pointerup</code> <code>pointercancel</code> <code>pointerenter</code> <code>pointerleave</code> <code>wheel</code> | <code>copy</code> <code>cut</code> <code>paste</code> <code>focusin</code> <code>focusout</code> <code>reset</code> <code>submit</code> <code>invalid</code> <code>keypress</code> <code>mousedown</code> <code>mouseenter</code> <code>mouseleave</code> <code>mousemove</code> <code>mouseout</code> <code>mouseover</code> <code>mouseup</code> <code>scroll</code> <code>scrollend</code> <code>touchcancel</code> <code>touchend</code> <code>touchmove</code> <code>touchstart</code> <code>auxclick</code> <code>pointerover</code> <code>pointerout</code> | <code>dragexit</code> <code>change</code> <code>beforeinput</code> <code>formdata</code> <code>input</code> <code>fullscreenchange</code> <code>fullscreenerror</code> <code>load</code> <code>error</code> <code>abort</code> <code>canplay</code> <code>canplaythrough</code> <code>durationchange</code> <code>emptied</code> <code>encrypted</code> <code>ended</code> <code>loadeddata</code> <code>loadedmetadata</code> <code>loadstart</code> <code>pause</code> <code>play</code> <code>playing</code> <code>progress</code> <code>ratechange</code> <code>seeked</code> <code>seeking</code> <code>stalled</code> <code>suspend</code> <code>timeupdate</code> <code>volumechange</code> <code>waiting</code> <code>select</code> <code>beforetoggle</code> <code>toggle</code> <code>animationcancel</code> <code>animationstart</code> <code>animationend</code> <code>animationiteration</code> <code>securitypolicyviolation</code> <code>transitioncancel</code> <code>transitionend</code> <code>transitionrun</code> <code>transitionstart</code> | — |


## skeleton

[Vue API](https://shadcn.icecreamqaq.com/components/skeleton.html#signatures)

### Skeleton

使用原生帧时钟控制透明度。

| 类别 | 映射 | 部分 | 平台差异 | 待补 |
| --- | --- | --- | --- | --- |
| 属性 | — | <code>class</code> | — | — |


## slider

[Vue API](https://shadcn.icecreamqaq.com/components/slider.html#signatures)

### Slider

ThumbAlignment.Contain 限制滑块在轨道内，Overflow 允许中心到达端点。单值和多值共用。

| 类别 | 映射 | 部分 | 平台差异 | 待补 |
| --- | --- | --- | --- | --- |
| 属性 | <code>defaultValue</code> <code>modelValue</code> <code>disabled</code> <code>orientation</code> <code>dir</code> <code>inverted</code> <code>min</code> <code>max</code> <code>step</code> <code>minStepsBetweenThumbs</code> <code>thumbAlignment</code> <code>locale</code> | <code>name</code> <code>required</code> <code>class</code> | <code>asChild</code> <code>as</code> | — |
| 事件 | <code>update:modelValue</code> <code>valueCommit</code> | — | — | — |


## sonner

[Vue API](https://shadcn.icecreamqaq.com/components/sonner.html#signatures)

### Toaster

toastOptions 设置通知默认值及标题、说明、动作、取消、样式和关闭按钮。ToastMessage 可逐条覆盖。支持队列、堆叠、同标识更新及移除。

| 类别 | 映射 | 部分 | 平台差异 | 待补 |
| --- | --- | --- | --- | --- |
| 属性 | <code>id</code> <code>invert</code> <code>theme</code> <code>position</code> <code>closeButtonPosition</code> <code>hotkey</code> <code>richColors</code> <code>expand</code> <code>duration</code> <code>gap</code> <code>visibleToasts</code> <code>closeButton</code> <code>toastOptions</code> <code>style</code> <code>offset</code> <code>dir</code> <code>swipeDirections</code> <code>icons</code> <code>containerAriaLabel</code> <code>locale</code> | <code>class</code> | <code>mobileOffset</code> | — |
| 插槽 | <code>success-icon</code> <code>info-icon</code> <code>warning-icon</code> <code>error-icon</code> <code>loading-icon</code> <code>close-icon</code> | — | — | — |


## spinner

[Vue API](https://shadcn.icecreamqaq.com/components/spinner.html#signatures)

### Spinner

使用 Lucide LoaderCircle 图标和原生旋转动画。

| 类别 | 映射 | 部分 | 平台差异 | 待补 |
| --- | --- | --- | --- | --- |
| 属性 | <code>locale</code> | <code>class</code> | — | — |

### LoadingMask

使用 renderText 替换 Spinner 的加载文字。

| 类别 | 映射 | 部分 | 平台差异 | 待补 |
| --- | --- | --- | --- | --- |
| 属性 | <code>loading</code> <code>text</code> | <code>locale</code> <code>class</code> | — | — |
| 插槽 | <code>default</code> <code>text</code> | — | — | — |


## stepper

[Vue API](https://shadcn.icecreamqaq.com/components/stepper.html#signatures)

### Stepper

Option 列表与 StepsScope.StepperItem 均能指定图标、标题、说明、完成状态和自定义内容。

| 类别 | 映射 | 部分 | 平台差异 | 待补 |
| --- | --- | --- | --- | --- |
| 属性 | <code>defaultValue</code> <code>orientation</code> <code>dir</code> <code>modelValue</code> <code>linear</code> <code>announce</code> <code>locale</code> <code>items</code> <code>renderLabel</code> | <code>class</code> | <code>asChild</code> <code>as</code> | — |
| 事件 | <code>update:modelValue</code> | — | — | — |
| 插槽 | <code>default</code> <code>title</code> <code>label</code> <code>icon</code> <code>description</code> | — | — | — |

### StepperItem

自定义主体接收 StepScope，激活与完成状态变化时局部刷新。

| 类别 | 映射 | 部分 | 平台差异 | 待补 |
| --- | --- | --- | --- | --- |
| 属性 | <code>step</code> <code>disabled</code> <code>completed</code> <code>title</code> <code>label</code> <code>description</code> <code>icon</code> | <code>locale</code> <code>class</code> | <code>asChild</code> <code>as</code> | — |
| 插槽 | <code>default</code> <code>title</code> <code>label</code> <code>description</code> <code>icon</code> | — | — | — |


## switch

[Vue API](https://shadcn.icecreamqaq.com/components/switch.html#signatures)

### Switch

value 提供表单提交值。beforeChange 和 beforeChangeAsync 可同步或异步拒绝切换。原生实现支持 Task 及异常回调。

| 类别 | 映射 | 部分 | 平台差异 | 待补 |
| --- | --- | --- | --- | --- |
| 属性 | <code>disabled</code> <code>value</code> <code>id</code> <code>trueValue</code> <code>falseValue</code> <code>modelValue</code> <code>defaultValue</code> <code>beforeChange</code> <code>size</code> <code>label</code> <code>leftLabel</code> | <code>name</code> <code>required</code> <code>class</code> | <code>asChild</code> <code>as</code> | — |
| 事件 | <code>update:modelValue</code> <code>change-error</code> | — | — | — |
| 插槽 | <code>left-label</code> <code>thumb</code> <code>label</code> <code>default</code> | — | — | — |


## table

[Vue API](https://shadcn.icecreamqaq.com/components/table.html#signatures)

### Table

TableScope、content 和 renderOverflow 提供列声明、额外内容和溢出提示。stickyHeader 包含分组标题。

| 类别 | 映射 | 部分 | 平台差异 | 待补 |
| --- | --- | --- | --- | --- |
| 属性 | <code>caption</code> <code>cellSpan</code> <code>data</code> <code>columns</code> <code>rowKey</code> <code>sort</code> <code>defaultSort</code> <code>empty</code> <code>stickyHeader</code> <code>maxHeight</code> <code>locale</code> | <code>class</code> | — | — |
| 事件 | <code>update:sort</code> | — | — | — |
| 插槽 | <code>default</code> <code>cell</code> <code>header</code> <code>caption</code> <code>footer</code> <code>empty</code> <code>overflow</code> | — | — | — |

### TableColumn

prop 使用类型化取值函数，children 和 TableColumnGroup 声明多层表头。fixedSide 支持左右及逻辑首尾固定，测量原生文字宽度判断溢出。

| 类别 | 映射 | 部分 | 平台差异 | 待补 |
| --- | --- | --- | --- | --- |
| 属性 | <code>prop</code> <code>label</code> <code>children</code> <code>sortable</code> <code>accessor</code> <code>renderCell</code> <code>renderHeader</code> <code>renderOverflow</code> <code>width</code> <code>minWidth</code> <code>align</code> <code>fixed</code> <code>showOverflowTooltip</code> | — | — | — |
| 插槽 | <code>default</code> <code>cell</code> <code>overflow</code> <code>label</code> <code>header</code> <code>columns</code> | — | — | — |


## tabs

[Vue API](https://shadcn.icecreamqaq.com/components/tabs.html#signatures)

### Tabs

manualActivation 允许只移动焦点，按 Enter 后再激活。支持按面板保留已挂载内容。

| 类别 | 映射 | 部分 | 平台差异 | 待补 |
| --- | --- | --- | --- | --- |
| 属性 | <code>defaultValue</code> <code>orientation</code> <code>dir</code> <code>activationMode</code> <code>modelValue</code> <code>unmountOnHide</code> <code>aria-label</code> <code>ariaLabel</code> <code>items</code> <code>renderLabel</code> | <code>class</code> | <code>asChild</code> <code>as</code> | — |
| 事件 | <code>update:modelValue</code> | — | — | — |
| 插槽 | <code>default</code> <code>label</code> <code>content</code> | — | — | — |

### TabPane

TabsScope.TabPane 携带稳定值和内容块。

| 类别 | 映射 | 部分 | 平台差异 | 待补 |
| --- | --- | --- | --- | --- |
| 属性 | <code>value</code> <code>label</code> <code>disabled</code> <code>forceMount</code> <code>content</code> | — | — | — |
| 插槽 | <code>label</code> <code>content</code> <code>default</code> | — | — | — |


## tags-input

[Vue API](https://shadcn.icecreamqaq.com/components/tags-input.html#signatures)

### TagsInput

addOnTab 提交输入值，inputProps 设置编辑器的属性和自定义行为。

| 类别 | 映射 | 部分 | 平台差异 | 待补 |
| --- | --- | --- | --- | --- |
| 属性 | <code>modelValue</code> <code>defaultValue</code> <code>addOnPaste</code> <code>addOnTab</code> <code>addOnBlur</code> <code>duplicate</code> <code>disabled</code> <code>delimiter</code> <code>dir</code> <code>max</code> <code>id</code> <code>convertValue</code> <code>displayValue</code> <code>locale</code> <code>inputProps</code> <code>removeLabel</code> | <code>name</code> <code>required</code> <code>class</code> | <code>asChild</code> <code>as</code> | — |
| 事件 | <code>invalid</code> <code>update:modelValue</code> <code>addTag</code> <code>removeTag</code> | — | — | — |
| 插槽 | <code>tag</code> <code>remove</code> | — | — | — |


## textarea

[Vue API](https://shadcn.icecreamqaq.com/components/textarea.html#signatures)

### Textarea

value、cols、minRows 和 maxRows 控制初始值、宽度和行数。使用宿主测量器计算自动换行，renderControl 提供 ControlBinding。

| 类别 | 映射 | 部分 | 平台差异 | 待补 |
| --- | --- | --- | --- | --- |
| 属性 | <code>prefix</code> <code>top</code> <code>suffix</code> <code>bottom</code> <code>locale</code> <code>modelValue</code> <code>defaultValue</code> <code>clearable</code> <code>clearLabel</code> <code>showCount</code> <code>disabled</code> <code>autofocus</code> <code>value</code> <code>style</code> <code>dir</code> <code>draggable</code> <code>hidden</code> <code>id</code> <code>placeholder</code> <code>tabindex</code> <code>role</code> <code>aria-disabled</code> <code>aria-hidden</code> <code>aria-invalid</code> <code>aria-label</code> <code>aria-readonly</code> <code>aria-required</code> <code>maxlength</code> <code>minlength</code> <code>readonly</code> <code>cols</code> <code>rows</code> <code>wrap</code> <code>autosize</code> | <code>class</code> <code>name</code> <code>inert</code> <code>lang</code> <code>title</code> <code>color</code> <code>aria-describedby</code> <code>required</code> | <code>form</code> <code>innerHTML</code> <code>accesskey</code> <code>contenteditable</code> <code>contextmenu</code> <code>enterkeyhint</code> <code>enterKeyHint</code> <code>spellcheck</code> <code>translate</code> <code>radiogroup</code> <code>about</code> <code>datatype</code> <code>inlist</code> <code>property</code> <code>resource</code> <code>typeof</code> <code>vocab</code> <code>autocapitalize</code> <code>autocorrect</code> <code>autosave</code> <code>itemprop</code> <code>itemscope</code> <code>itemtype</code> <code>itemid</code> <code>itemref</code> <code>results</code> <code>security</code> <code>unselectable</code> <code>inputmode</code> <code>is</code> <code>exportparts</code> <code>part</code> <code>aria-activedescendant</code> <code>aria-atomic</code> <code>aria-autocomplete</code> <code>aria-busy</code> <code>aria-checked</code> <code>aria-colcount</code> <code>aria-colindex</code> <code>aria-colspan</code> <code>aria-controls</code> <code>aria-current</code> <code>aria-details</code> <code>aria-dropeffect</code> <code>aria-errormessage</code> <code>aria-expanded</code> <code>aria-flowto</code> <code>aria-grabbed</code> <code>aria-haspopup</code> <code>aria-keyshortcuts</code> <code>aria-labelledby</code> <code>aria-level</code> <code>aria-live</code> <code>aria-modal</code> <code>aria-multiline</code> <code>aria-multiselectable</code> <code>aria-orientation</code> <code>aria-owns</code> <code>aria-placeholder</code> <code>aria-posinset</code> <code>aria-pressed</code> <code>aria-relevant</code> <code>aria-roledescription</code> <code>aria-rowcount</code> <code>aria-rowindex</code> <code>aria-rowspan</code> <code>aria-selected</code> <code>aria-setsize</code> <code>aria-sort</code> <code>aria-valuemax</code> <code>aria-valuemin</code> <code>aria-valuenow</code> <code>aria-valuetext</code> <code>autocomplete</code> <code>dirname</code> | — |
| 事件 | <code>copy</code> <code>cut</code> <code>paste</code> <code>compositionend</code> <code>compositionstart</code> <code>compositionupdate</code> <code>drag</code> <code>dragend</code> <code>dragenter</code> <code>dragleave</code> <code>dragover</code> <code>dragstart</code> <code>drop</code> <code>focus</code> <code>blur</code> <code>change</code> <code>beforeinput</code> <code>input</code> <code>invalid</code> <code>keydown</code> <code>keyup</code> <code>dblclick</code> <code>select</code> <code>click</code> <code>contextmenu</code> <code>gotpointercapture</code> <code>lostpointercapture</code> <code>pointerdown</code> <code>pointermove</code> <code>pointerup</code> <code>pointercancel</code> <code>pointerenter</code> <code>pointerleave</code> <code>wheel</code> <code>update:modelValue</code> <code>before-clear</code> <code>clear</code> | <code>focusin</code> <code>focusout</code> <code>reset</code> <code>submit</code> <code>keypress</code> <code>mousedown</code> <code>mouseenter</code> <code>mouseleave</code> <code>mousemove</code> <code>mouseout</code> <code>mouseover</code> <code>mouseup</code> <code>scroll</code> <code>scrollend</code> <code>touchcancel</code> <code>touchend</code> <code>touchmove</code> <code>touchstart</code> <code>auxclick</code> <code>pointerover</code> <code>pointerout</code> | <code>dragexit</code> <code>formdata</code> <code>fullscreenchange</code> <code>fullscreenerror</code> <code>load</code> <code>error</code> <code>abort</code> <code>canplay</code> <code>canplaythrough</code> <code>durationchange</code> <code>emptied</code> <code>encrypted</code> <code>ended</code> <code>loadeddata</code> <code>loadedmetadata</code> <code>loadstart</code> <code>pause</code> <code>play</code> <code>playing</code> <code>progress</code> <code>ratechange</code> <code>seeked</code> <code>seeking</code> <code>stalled</code> <code>suspend</code> <code>timeupdate</code> <code>volumechange</code> <code>waiting</code> <code>beforetoggle</code> <code>toggle</code> <code>animationcancel</code> <code>animationstart</code> <code>animationend</code> <code>animationiteration</code> <code>securitypolicyviolation</code> <code>transitioncancel</code> <code>transitionend</code> <code>transitionrun</code> <code>transitionstart</code> | — |
| 插槽 | <code>prefix</code> <code>top</code> <code>suffix</code> <code>bottom</code> <code>control</code> <code>count</code> | — | — | — |


## toast

[Vue API](https://shadcn.icecreamqaq.com/components/toast.html#signatures)

### Toast

ToastData 提供静态预设，ToastMessage 可动态更新、暂停、继续、关闭及观察剩余时间。Loading 期间不自动关闭。type 仍缺少系统播报优先级。

| 类别 | 映射 | 部分 | 平台差异 | 待补 |
| --- | --- | --- | --- | --- |
| 属性 | <code>variant</code> <code>onOpenChange</code> <code>defaultOpen</code> <code>forceMount</code> <code>open</code> <code>duration</code> <code>toast</code> <code>locale</code> <code>title</code> <code>description</code> <code>action</code> | <code>class</code> <code>type</code> | <code>asChild</code> <code>as</code> | — |
| 事件 | <code>pause</code> <code>escapeKeyDown</code> <code>update:open</code> <code>resume</code> <code>swipeStart</code> <code>swipeMove</code> <code>swipeCancel</code> <code>swipeEnd</code> | — | — | — |
| 插槽 | <code>title</code> <code>description</code> <code>default</code> <code>action</code> | — | — | — |

### ToastToaster

ToastManager 接收并排队通知。支持 label、swipeDirection、limit 和自定义内容，管理器在挂载时绑定并在卸载时释放。

| 类别 | 映射 | 部分 | 平台差异 | 待补 |
| --- | --- | --- | --- | --- |
| 属性 | <code>label</code> <code>duration</code> <code>disableSwipe</code> <code>swipeDirection</code> <code>swipeThreshold</code> <code>disableHoverPause</code> <code>limit</code> <code>toastManager</code> | <code>locale</code> | <code>disableWindowBlurPause</code> | — |
| 插槽 | <code>default</code> <code>title</code> <code>description</code> <code>action</code> | — | — | — |


## toggle-group

[Vue API](https://shadcn.icecreamqaq.com/components/toggle-group.html#signatures)

### ToggleGroup

GroupType.Single 和 Multiple 统一控制选择方式。业务模型使用键列表。

| 类别 | 映射 | 部分 | 平台差异 | 待补 |
| --- | --- | --- | --- | --- |
| 属性 | <code>rovingFocus</code> <code>disabled</code> <code>orientation</code> <code>dir</code> <code>loop</code> <code>type</code> <code>modelValue</code> <code>defaultValue</code> <code>options</code> <code>renderLabel</code> <code>variant</code> <code>size</code> <code>spacing</code> | <code>name</code> <code>required</code> <code>class</code> | <code>asChild</code> <code>as</code> | — |
| 事件 | <code>update:modelValue</code> | — | — | — |
| 插槽 | <code>default</code> <code>label</code> | — | — | — |

### ToggleGroupItem

可按单项覆盖 variant 和 size，缺省使用组设置。

| 类别 | 映射 | 部分 | 平台差异 | 待补 |
| --- | --- | --- | --- | --- |
| 属性 | <code>value</code> <code>disabled</code> <code>label</code> <code>variant</code> <code>size</code> | <code>class</code> | <code>asChild</code> <code>as</code> | — |
| 插槽 | <code>label</code> <code>default</code> | — | — | — |


## toggle

[Vue API](https://shadcn.icecreamqaq.com/components/toggle.html#signatures)

### Toggle

支持按下状态、大小和自定义内容。

| 类别 | 映射 | 部分 | 平台差异 | 待补 |
| --- | --- | --- | --- | --- |
| 属性 | <code>defaultValue</code> <code>modelValue</code> <code>disabled</code> <code>variant</code> <code>size</code> | <code>name</code> <code>required</code> <code>class</code> | <code>asChild</code> <code>as</code> | — |
| 事件 | <code>update:modelValue</code> | — | — | — |
| 插槽 | <code>default</code> | — | — | — |


## tooltip

[Vue API](https://shadcn.icecreamqaq.com/components/tooltip.html#signatures)

### Tooltip

contentProps 配置原生气泡、悬停延时和样式。 contentProps 支持 ContentAttributes、焦点目标、自动尺寸、锚点选项以及关闭前后回调。

| 类别 | 映射 | 部分 | 平台差异 | 待补 |
| --- | --- | --- | --- | --- |
| 属性 | <code>defaultOpen</code> <code>open</code> <code>delayDuration</code> <code>disableHoverableContent</code> <code>disableClosingTrigger</code> <code>disabled</code> <code>ignoreNonKeyboardFocus</code> <code>content</code> <code>contentProps</code> | — | — | — |
| 事件 | <code>update:open</code> | — | — | — |
| 插槽 | <code>trigger</code> <code>content</code> <code>default</code> | — | — | — |

### TooltipProvider

为一组提示设置显示延迟和连续悬停策略。

| 类别 | 映射 | 部分 | 平台差异 | 待补 |
| --- | --- | --- | --- | --- |
| 属性 | <code>delayDuration</code> <code>skipDelayDuration</code> <code>disableHoverableContent</code> <code>disableClosingTrigger</code> <code>disabled</code> <code>ignoreNonKeyboardFocus</code> <code>content</code> | — | — | — |
| 插槽 | <code>default</code> | — | — | — |


## tour

[Vue API](https://shadcn.icecreamqaq.com/components/tour.html#signatures)

### Tour

用 TourStep 列表声明步骤。遮罩会留出目标区域并随目标移动，末步确认触发 onFinish。

| 类别 | 映射 | 部分 | 平台差异 | 待补 |
| --- | --- | --- | --- | --- |
| 属性 | <code>locale</code> <code>steps</code> <code>open</code> <code>defaultOpen</code> <code>step</code> <code>defaultStep</code> | <code>class</code> | — | — |
| 事件 | <code>finish</code> <code>update:open</code> <code>update:step</code> | — | — | — |
| 插槽 | <code>default</code> <code>trigger</code> <code>title</code> <code>description</code> | — | — | — |

### TourStep

TourStep 用节点 id 定位，side 设置弹出方向。每步允许覆盖标题和说明。

| 类别 | 映射 | 部分 | 平台差异 | 待补 |
| --- | --- | --- | --- | --- |
| 属性 | <code>target</code> <code>title</code> <code>description</code> <code>side</code> | <code>locale</code> | — | — |
| 插槽 | <code>title</code> <code>description</code> <code>default</code> | — | — | — |


## trace

[Vue API](https://shadcn.icecreamqaq.com/components/trace.html#signatures)

### Trace

可展开的多步骤轨迹。

| 类别 | 映射 | 部分 | 平台差异 | 待补 |
| --- | --- | --- | --- | --- |
| 属性 | — | <code>class</code> | — | — |
| 插槽 | <code>default</code> | — | — | — |

### TraceLine

open 可双向绑定。状态图标区分运行、错误与等待，renderTitle 和 renderDescription 替换标题和说明。

| 类别 | 映射 | 部分 | 平台差异 | 待补 |
| --- | --- | --- | --- | --- |
| 属性 | <code>details</code> <code>open</code> <code>defaultOpen</code> <code>disabled</code> <code>icon</code> <code>title</code> <code>description</code> <code>status</code> | <code>class</code> | — | — |
| 事件 | <code>update:open</code> | — | — | — |
| 插槽 | <code>icon</code> <code>title</code> <code>default</code> <code>description</code> <code>details</code> | — | — | — |


## typography

[Vue API](https://shadcn.icecreamqaq.com/components/typography.html#signatures)

### Typography

原生字号、字重、字体与引用样式。

| 类别 | 映射 | 部分 | 平台差异 | 待补 |
| --- | --- | --- | --- | --- |
| 属性 | <code>variant</code> | <code>class</code> | — | — |
| 插槽 | <code>default</code> | — | — | — |


## upload

[Vue API](https://shadcn.icecreamqaq.com/components/upload.html#signatures)

### Upload

accept 在系统对话框和选后校验两处生效。常用 MIME 与扩展名共用映射，未知 MIME 保留文件选择并交给 contentType 判断。支持取消和重试。

| 类别 | 映射 | 部分 | 平台差异 | 待补 |
| --- | --- | --- | --- | --- |
| 属性 | <code>style</code> <code>locale</code> <code>request</code> <code>modelValue</code> <code>defaultValue</code> <code>accept</code> <code>multiple</code> <code>limit</code> <code>disabled</code> <code>readonly</code> | <code>class</code> <code>required</code> <code>name</code> | <code>form</code> | — |
| 事件 | <code>error</code> <code>update:modelValue</code> <code>remove</code> <code>success</code> <code>reject</code> <code>pending-change</code> | — | — | — |
| 插槽 | <code>trigger</code> <code>file</code> | — | — | — |


## watermark

[Vue API](https://shadcn.icecreamqaq.com/components/watermark.html#signatures)

### Watermark

tileWidth 和 tileHeight 以逻辑像素定义平铺尺寸。根据容器或全屏区域动态调整行列数，每轴最多 128 格。

| 类别 | 映射 | 部分 | 平台差异 | 待补 |
| --- | --- | --- | --- | --- |
| 属性 | <code>text</code> <code>visible</code> <code>fullscreen</code> <code>rotate</code> <code>tileWidth</code> <code>tileHeight</code> | <code>class</code> | — | — |
| 插槽 | <code>default</code> | — | — | — |
