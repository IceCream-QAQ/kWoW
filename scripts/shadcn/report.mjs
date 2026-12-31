import fs from "node:fs"
import { ref, grouped, review, states, summary, notes as apiNotes } from "./audit.mjs"
const dir = "artifacts/shadcn-render/"
const read = key => JSON.parse(fs.readFileSync(dir+key+".json"))
const final = read("wow")
const baseline = fs.existsSync(dir+"before.json") ? read("before") : null
const images = {}
const notes = {
    AlertDialog:"窄窗口下确认按钮排在取消按钮上方。打开时优先聚焦取消，支持替换操作文字。焦点环和遮罩模糊效果与浏览器有差异。",
    Calendar:"核对 2026 年 12 月。周标题使用独立的中文星期简称，选中标记限制为方形，周行数按月份计算。",
    RangeCalendar:"12 月 15 至 18 日。中间日期使用连续浅色背景，端点使用主色。",
    Combobox:"搜索框和选项在锚点下方，勾号表示当前值。WowUI 将值靠左、箭头靠右排列，Vue 样例将两者一起居中。",
    Dialog:"根据内容确定默认高度，并在窄屏居中标题。复测统一了输入值，Vue 默认选中输入文字。",
    Select:"使用独立的 16 像素 Lucide 下拉箭头。首帧等待触发器完成布局，面板与触发器左侧对齐。",
    CheckboxGroup:"每个复选框使用独立的边框和 Lucide 勾选图标，标签和图标分别排版。",
    NativeSelect:"下拉箭头独立于文字排版，靠右并垂直居中。",
    ImageViewer:"两边读取同一张本地 BMP。解码成功后再取帧。缩放、旋转和关闭操作使用 Lucide 图标，两端工具栏布局仍有差异。",
    ChartContainer:"同一数据集 21、9、32。Vue 用 Unovis 绘图，WowUI 用原生节点绘制。已统一单系列主色并补图例，坐标轴和留白有差异。",
    Command:"改用内嵌命令列表。初版是按钮展开的命令面板，基线和修复版的呈现方式不同。",
    Carousel:"原生翻页按钮放在容器内，避免露出半个按钮或超出窗口。Vue 的按钮在该视口会被截断。",
    HoverCard:"初版附带标题，现与 Vue 共用相同的说明文字。对比时注意初版多出一行标题。",
    Stepper:"步骤指示器、标题和连接线分开布局，替换原来的并排全宽按钮。",
    Pagination:"默认展示相邻页码，当前页使用描边。首尾跳转和总数可按需开启。",
    Table:"行高、表头、列宽及分隔线已调整。普通表格保留原生外边框。",
    DataTable:"两端都展示筛选输入框和三条记录。数据过滤在客户端运行。",
    InputOtp:"显示前四位数字，两个空格。按分组绘制连接边框。",
    Toast:"旧版通知靠上，Sonner 风格通知靠下。图中使用静态文字。",
    Watermark:"使用重复的旋转文字。原生网格和浏览器背景图的字距不同。",
    Spinner:"使用 Lucide LoaderCircle。截图只记录一个旋转相位。",
    Skeleton:"只核对占位布局，截图不会展示完整的渐变动画。",
    Tooltip:"等待真实锚点，收紧内边距，减少文字被裁切的风险。",
    Drawer:"底部抽屉使用居中的短握柄，整行仍可拖动。已调整默认停靠高度、遮罩和关闭按钮。",
    Questionnaire:"复测使用问卷专用输入框，调整题目间距和底部操作栏。返回上一题保留本地答案。",
    Tour:"以触发按钮作为引导目标。遮罩为目标区域留空，在下方展示进度和操作按钮。"
}
const list = grouped.map(slug=>{
    const name = ref.groups[slug][0]
    const item = {slug,name,parts:ref.groups[slug].map(n=>({name:n,note:apiNotes[n]?.note,rows:review(n)})),note:notes[name]||""}
    for(const mode of ["light","dark"]){
        const key = mode+"-"+name
        const now = final[key], old=baseline?.[key]
        if (!now || now.vue.pixels===0 || now.wow.pixels===0) throw Error("Missing or blank capture "+key)
        if (baseline && !old) throw Error("Incomplete baseline "+key)
        item[mode]={...now,before:old?.mae}
        for(const folder of ["vue","wow",...(old?["before"]:[])]){
            const id=folder+"-"+key
            images[id]=fs.readFileSync(dir+folder+"/"+key+".png").toString("base64")
        }
    }
    return item
}).sort((a,b)=>a.name.localeCompare(b.name,"en"))
const frames = list.flatMap(row=>[row.light,row.dark])
const mean = field => frames.reduce((s,v)=>s+v[field],0)/frames.length
const info={list,images,old:baseline ? mean("before") : null,now:mean("mae"),summary:summary(),states}
const html = fs.readFileSync(new URL("./viewer.html",import.meta.url),"utf8")
fs.writeFileSync("artifacts/shadcn-comparison.html",html.replace("/*DATA*/null",()=>JSON.stringify(info).replaceAll("<","\\u003c")))
console.log(list.length,"groups",Object.keys(images).length,"frames", info.old,info.now)
const number = v => v == null ? "—" : v.toFixed(2)
const improved = frames.filter(s=>s.mae<s.before).length
const worse = frames.filter(s=>s.mae>s.before).length
const result = baseline
    ? "平均通道差从 "+number(info.old)+" 变为 "+number(info.now)+"。按小数点后三位比较，"+improved+" 对降低，"+worse+" 对增大，"+(frames.length-improved-worse)+" 对不变。"
    : "平均通道差为 "+number(info.now)+"。本次没有初版基线。"
const md = [
    "# Vue 与 WowUI 渲染对比", "", "[组件索引](shadcn-components.md) · [属性、事件和插槽](shadcn-api.md) · [复测说明](../scripts/shadcn/README.md)", "",
    "本次对照使用本地 @icecreamqaq/shadcn 0.7.1 的真实 Vue 组件和 WowUI.Gpu 的 Metal 取帧，默认 Nova、Neutral，视口 480 × 420，像素比 2。每组各测浅色和深色。页面按相同数据与尽可能接近的交互状态构建，没有经过裁剪、重排或按像素对齐。", "",
    "表中为所有像素的 RGB 通道绝对差均值，范围 0–255。数值会受字体、动画时刻、焦点、边缘抗锯齿和留白影响，只用于定位差异。初版为本轮修复开始时的画面。Command、HoverCard、ChartContainer、Dialog、Questionnaire 等用例在复测时同时校准了内容，不能将变化全部归因于样式。", "",
    "共 "+frames.length+" 对。"+result+"运行对比脚本后可在 artifacts/shadcn-comparison.html 搜索成员、叠图和切换主题。", "",
    "| 组件 | 浅色初版 | 浅色复测 | 深色初版 | 深色复测 | 说明 |","|---|---:|---:|---:|---:|---|",
    ...list.map(r=>"| ["+r.name+"](shadcn-api.md#"+r.slug+") | "+[r.light.before,r.light.mae,r.dark.before,r.dark.mae].map(number).join(" | ")+" | "+r.note+" |"),""
]
fs.writeFileSync("docs/shadcn-render.md",md.join("\n"))
