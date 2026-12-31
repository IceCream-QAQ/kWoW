// Mirror tests/ShadcnRender.kt. This file is bundled against the actual Vue release, not a recreation of its CSS.
import { createApp, h, nextTick } from "vue"
import * as ui from "./dist/index.js"
import { toast } from "./dist/components/sonner.js"
import { useToast } from "./dist/components/toast.js"
import { CalendarDate } from "@internationalized/date"
import { VisXYContainer, VisGroupedBar, VisAxis } from "@unovis/vue"

const options = ["西岸", "东港", "北岛"].map((label, i) => ({ label, value: ["west", "east", "north"][i] }))
const labels = options.map(i => i.label)
const ports = { options, modelValue: "west" }
const day = new CalendarDate(2026, 12, 15)
const title = "观测站", description = "工作区已更新。"
const popup = { title, description, open: true }
const menu = { options, open: true }
const tag = (name, props = {}, body) => {
    const type = ui["S" + name]
    if (!type) throw new Error("Missing Vue component " + name)
    return h(type, props, typeof body === "object" ? body : body === undefined ? {} : { default: () => body })
}
const btn = (label, variant = "outline") => tag("Button", { variant }, label)
const row = (...children) => h("div", { style: "display:flex;align-items:center;gap:8px" }, children)
const trigger = label => ({ trigger: () => btn(label) })
const input = () => tag("Input", { modelValue: "Ada" })
const rows = labels.map((site, i) => ({ site, number: i + 1 }))
const table = { data: rows, columns: [{ prop: "site", label: "站点" }, { prop: "number", label: "编号" }] }
const steps = options.map((o, i) => ({ ...o, title: o.label, step: i + 1 }))
const label = "接收通知"
const example = {
    Accordion: () => tag("Accordion", { type: "single", defaultValue: "west", items: options.slice(0, 2).map(o => ({ ...o, content: title })) }),
    Alert: () => tag("Alert", { title: "已保存", description }),
    AlertDialog: () => tag("AlertDialog", { open: true, title: "确认归档？", description: "可以稍后恢复。" }, trigger("归档")),
    AspectRatio: () => tag("AspectRatio", { ratio: 2 }, { default: () => h("div", { style: "display:grid;place-items:center;height:100%;background:#737373;color:white" }, "2 : 1") }),
    Attachment: () => tag("Attachment", { title: "Report.kt", description: "12 KB" }),
    Avatar: () => row(tag("Avatar", { fallback: "SD" })),
    Badge: () => row(tag("Badge", {}, "已发布"), tag("Badge", { variant: "secondary" }, "草稿"), tag("Badge", { variant: "outline" }, "只读")),
    Breadcrumb: () => tag("Breadcrumb", { items: options.map((item, i) => ({ ...item, current: i === 2 })) }),
    Bubble: () => tag("Bubble", { variant: "muted" }, description),
    Button: () => row(btn("保存", "default"), btn("取消"), btn("更多", "secondary"), btn("删除", "destructive")),
    ButtonGroup: () => tag("ButtonGroup", {}, { default: () => labels.map(l => btn(l)) }),
    Calendar: () => tag("Calendar", { modelValue: day, placeholder: day, weekStartsOn: 1 }),
    Card: () => tag("Card", { title, description }, { default: () => tag("Label", {}, "西岸"), footer: () => btn("保存", "default") }),
    Carousel: () => tag("Carousel", { items: options.map(o => ({ ...o, content: o.label })) }),
    ChartContainer: () => tag("ChartContainer", { config: { visits: { label: "访问量", color: "var(--sv-primary)" } }, legend: true }, {
        default: () => h(VisXYContainer, { data: [21, 9, 32].map((visits, i) => ({ i, visits })), height: 160 }, {
            default: () => [h(VisGroupedBar, { x: d => d.i, y: d => d.visits, color: "var(--sv-primary)" }), h(VisAxis, { type: "x", tickValues: [0, 1, 2], tickFormat: i => labels[i] })]
        })
    }),
    Checkbox: () => tag("Checkbox", { label, modelValue: true }),
    CheckboxGroup: () => tag("CheckboxGroup", { options, modelValue: ["west"] }),
    CodeBlock: () => tag("CodeBlock", { code: 'val site = "West"\nval visits = 21', title: "Report.kt", lineNumbers: true }),
    Collapsible: () => tag("Collapsible", { open: true, content: title }, trigger("西岸")),
    Combobox: () => tag("Combobox", { ...ports, open: true }),
    Command: () => tag("Command", { options, placeholder: "搜索命令…" }),
    ConfigProvider: () => tag("ConfigProvider", { locale: "en-US" }, { default: () => tag("DatePicker") }),
    ContextMenu: () => tag("ContextMenu", { options }, trigger("操作")),
    DataTable: () => h("div", {}, [tag("Input", { placeholder: "筛选记录…" }), tag("DataTable", table)]),
    DatePicker: () => tag("DatePicker", { modelValue: day }),
    Dialog: () => tag("Dialog", popup, { ...trigger("编辑"), default: input }),
    Drawer: () => tag("Drawer", popup, trigger("编辑")),
    DropdownMenu: () => tag("DropdownMenu", menu, trigger("操作")),
    Empty: () => tag("Empty", { title: "暂无记录", description: "请稍后再试。" }),
    Field: () => tag("Field", { label: "姓名", description: "请输入姓名", required: true }, { default: input }),
    Form: () => tag("Form", {}, { default: () => tag("Field", { label: "姓名" }, { default: input }) }),
    HoverCard: () => tag("HoverCard", { open: true, content: description }, trigger("查看")),
    ImageViewer: () => tag("ImageViewer", { images: [window.testImage], open: true }),
    Input: () => tag("Input", { modelValue: "Ada", prefix: "@", clearable: true, placeholder: "姓名" }),
    InputOtp: () => tag("InputOtp", { maxlength: 6, modelValue: "0123" }),
    Item: () => tag("Item", { title: "Report.kt", description, variant: "outline" }),
    Kbd: () => row(tag("Kbd", { keys: ["⌘", "K"] })),
    Label: () => tag("Label", {}, "显示名称"),
    Marker: () => tag("Marker", {}, "今天"),
    Menu: () => tag("Menu", { options }),
    Menubar: () => tag("Menubar", { options: ["文件", "视图"].map(label => ({ label, value: label, children: options })) }),
    Message: () => tag("Message", { header: "林舟", footer: "10:15" }, description),
    MessageScroller: () => tag("MessageScroller", { style: "height:124px" }, { default: () => labels.map(l => tag("Bubble", { variant: "muted" }, l)) }),
    NativeSelect: () => tag("NativeSelect", ports),
    NavigationMenu: () => tag("NavigationMenu", { options }),
    NumberField: () => tag("NumberField", { modelValue: 3 }),
    Pagination: () => tag("Pagination", { total: 95, defaultPage: 3, itemsPerPage: 10 }),
    PinInput: () => tag("PinInput", { length: 4, mask: true, modelValue: [..."0123"] }),
    Popover: () => tag("Popover", { open: true, content: description }, trigger("查看")),
    Progress: () => tag("Progress", { modelValue: 60, showText: true }),
    Questionnaire: () => tag("Questionnaire", { items: [{ name: "name", title: "姓名", inputProps: { defaultValue: "Ada" } }, { name: "mail", title: "邮箱" }] }),
    RadioGroup: () => tag("RadioGroup", ports),
    RangeCalendar: () => tag("RangeCalendar", { modelValue: { start: day, end: day.add({ days: 3 }) }, placeholder: day, weekStartsOn: 1 }),
    ResizablePanelGroup: () => tag("ResizablePanelGroup", { direction: "horizontal", style: "height:120px" }, {
        default: () => [tag("ResizablePanel", { defaultSize: 40 }, "西岸"), tag("ResizablePanel", { defaultSize: 60 }, "东港")]
    }),
    ScrollArea: () => tag("ScrollArea", { style: "height:120px" }, { default: () => Array.from({ length: 10 }, (_, i) => h("div", { style: "height:25px" }, "观测站 " + (i + 1))) }),
    Select: () => tag("Select", { ...ports, open: true }),
    Separator: () => tag("Separator"),
    Sheet: () => tag("Sheet", popup, trigger("编辑")),
    Sidebar: () => tag("SidebarProvider", { style: "min-height:0" }, { default: () => tag("Sidebar", { items: options, collapsible: "none" }) }),
    Skeleton: () => tag("Skeleton", { style: "height:32px" }),
    Slider: () => tag("Slider", { modelValue: [60], max: 100 }),
    Spinner: () => row(tag("Spinner")),
    Stepper: () => tag("Stepper", { items: steps, modelValue: 1 }),
    Switch: () => tag("Switch", { modelValue: true, label }),
    Table: () => tag("Table", table),
    Tabs: () => tag("Tabs", { modelValue: "west", items: options.map(o => ({ ...o, content: title })) }),
    TagsInput: () => tag("TagsInput", { modelValue: ["Kotlin", "Vue"], placeholder: "添加标签" }),
    Textarea: () => tag("Textarea", { modelValue: description }),
    Toast: () => tag("ToastToaster"),
    Toaster: () => tag("Toaster", { position: "bottom-right", closeButton: true }),
    Toggle: () => row(tag("Toggle", { modelValue: true }, "西岸")),
    ToggleGroup: () => tag("ToggleGroup", { type: "multiple", options, modelValue: ["west"] }),
    Tooltip: () => tag("TooltipProvider", {}, { default: () => tag("Tooltip", { open: true, content: description, contentProps: { side: "bottom" } }, trigger("查看")) }),
    Tour: () => tag("Tour", { steps: [{ target: "#tour", description }], open: true }, { trigger: () => tag("Button", { id: "tour", variant: "outline" }, "查看") }),
    Trace: () => tag("Trace", {}, { default: () => tag("TraceLine", { title: "西岸", details: description, defaultOpen: true }) }),
    Typography: () => tag("Typography", { variant: "h3" }, "沿海观测站"),
    Upload: () => tag("Upload", { request: async () => {} }, { trigger: () => "选择文件" }),
    Watermark: () => tag("Watermark", { text: "预览", style: "height:160px" }, description)
}

window.captureCase = async (name, dark) => {
    document.documentElement.className = dark ? "sv-dark" : ""
    const app = createApp({ render: example[name] })
    app.mount("#stage")
    await nextTick()
    if (name === "Toast") useToast().toast({ title: "已保存", description })
    if (name === "Toaster") toast("已保存", { description })
    await document.fonts.ready
    return Object.keys(example)
}
