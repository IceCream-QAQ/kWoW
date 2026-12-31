// Vue 0.7.1's complete API tables, including repeated child components.
// Verify a fresh website export or local VitePress markdown with: node scripts/shadcn/audit.mjs <directory>
import { readFileSync, writeFileSync, existsSync } from "node:fs"
import { deepStrictEqual, equal } from "node:assert/strict"
import { fileURLToPath } from "node:url"

export const ref = JSON.parse(readFileSync(new URL("./reference.json",import.meta.url)))
const kinds = ["props","events","slots"]
const words = text => text ? text.split(" ") : []
export const grouped = Object.keys(ref.groups)
const vocabulary = ["属性","事件","插槽"]
const rootNames = new Set(Object.values(ref.groups).map(v=>v[0]))
export function verify(folder){
    const extracted = {}
    for(const [slug,parts] of Object.entries(ref.groups)){
        const path = folder+"/"+slug
        const html = readFileSync(path+(existsSync(path+".html")?".html":".md"),"utf8")
        const names = []
        for(const [,name,body] of html.matchAll(/<details [^>]*data-part="S(\w+)"[^>]*>([\s\S]*?)<\/details>/g)){
            const fields = ["","",""]
            for(const [,kind,table] of body.matchAll(/<section data-kind="(\w+)">([\s\S]*?)<\/section>/g)){
                fields[kinds.indexOf(kind)] = [...table.matchAll(/<tr(?: [^>]*)?><td>(?:<a [^>]+>)?<code>([^<]+)<\/code>/g)].map(m=>m[1]).join(" ")
            }
            equal(fields.flatMap(words).length, Number(body.match(/(\d+) 个成员/)[1]), slug+"/"+name)
            deepStrictEqual(fields, ref.parts[name], slug+"/"+name)
            names.push(name)
            extracted[name]=fields
        }
        deepStrictEqual(names,parts,slug)
    }
    deepStrictEqual(extracted,ref.parts)
}

// Explicit translations from native routed events. There is no synthetic DOM propagation layer.
const routed = {
    click:"Click", dblclick:"DoubleClick", keydown:"KeyDown", keyup:"KeyUp", focus:"Focus", blur:"Blur",
    compositionstart:"CompositionStart",compositionupdate:"CompositionUpdate",compositionend:"CompositionEnd",
    contextmenu:"ContextMenu", dragstart:"DragStart", dragend:"DragEnd",dragenter:"DragEnter",dragleave:"DragLeave",
    dragover:"DragOver",drag:"DragMove",drop:"Drop",pointermove:"PointerMove",pointerdown:"PointerDown",
    pointerup:"PointerUp",pointerenter:"PointerEnter",pointerleave:"PointerLeave",pointercancel:"PointerCancel",
    gotpointercapture:"GotPointerCapture",lostpointercapture:"LostPointerCapture",wheel:"Scroll"
}
const equivalent = {
    mousedown:"PointerDown",mouseup:"PointerUp",mousemove:"PointerMove",mouseenter:"PointerEnter",
    mouseleave:"PointerLeave",touchstart:"PointerDown",touchend:"PointerUp",touchmove:"PointerMove",touchcancel:"PointerCancel",
    mouseover:"PointerEnter",mouseout:"PointerLeave",pointerover:"PointerEnter",pointerout:"PointerLeave",focusin:"Focus",focusout:"Blur",
    scroll:"Scroll",keypress:"KeyDown"
}
const attributes = {
    id:"id",class:"classes",style:"style",dir:"direction",tabindex:"tabIndex",autofocus:"autoFocus",autoFocus:"autoFocus",
    locale:"locale",hidden:"hidden",role:"accessibility",ariaLabel:"accessibility","aria-label":"accessibility",
    "aria-hidden":"accessibility",draggable:"Draggable",name:"Name",required:"Required",disabled:"disabled",
    title:"HelpText","aria-describedby":"HelpText",lang:"locale","aria-disabled":"disabled","aria-invalid":"Invalid",
    "aria-required":"Required","aria-readonly":"ReadOnly"
}
const web = new Set(words("contextmenu autosave as asChild innerHTML is nonce accept-charset popovertargetaction accesskey form formaction formenctype formmethod formnovalidate formtarget contenteditable enterkeyhint enterKeyHint translate radiogroup about datatype inlist prefix property resource typeof vocab itemprop itemscope itemtype itemid itemref autocapitalize autocorrect autocomplete autosave spellcheck results security unselectable inputmode exportparts part dirname pushPasswordManagerStrategy noScriptCssFallback capture crossorigin formaction"))
const htmlTypes = new Set(["Button","SidebarTrigger","CodeBlockCopyButton","Input","Textarea","InputOtp"])
const browserEvents = new Set(words("fullscreenchange fullscreenerror abort canplay canplaythrough durationchange emptied encrypted ended loadeddata loadedmetadata loadstart pause play playing progress ratechange seeked seeking stalled suspend timeupdate volumechange waiting formdata securitypolicyviolation animationcancel animationstart animationend animationiteration transitioncancel transitionend transitionrun transitionstart"))
export const notes = JSON.parse(readFileSync(new URL("./review.json",import.meta.url)))
export const states = ["映射","部分","平台差异","待补"]
export function review(name) {
    const result = []
    const overrides = notes[name] ?? {}
    const button = ["Button","CodeBlockCopyButton","SidebarTrigger"].includes(name)
    for (const [i,keys] of ref.parts[name].entries()){
        const kind = kinds[i]
        const flags = overrides[kind] ?? {}
        const marked = new Map()
        for(const [s,value] of Object.entries(flags)) for(const x of words(value)){
            if (!words(keys).includes(x) || marked.has(x)) throw Error(name+"/"+kind+"/"+x)
            marked.set(x,Number(s))
        }
        for(const key of words(keys)){
            let state=3
            let api=""
            if(i===0){
                if(web.has(key)) state=2
                if(attributes[key]) {
                    state=!rootNames.has(name) || ["class","name","required","title","aria-describedby","lang"].includes(key)?1:0
                    api=attributes[key]
                }
                if(htmlTypes.has(name) && key.startsWith("aria-") && !attributes[key]) state=2
                if(htmlTypes.has(name)){
                    if (key==="color" || key==="inert") {state=1; api=key==="color"?"Foreground":"Inert"}
                    if (button && key==="placeholder") state=2
                    if (!button && ["accept","alt","checked","list","indeterminate","max","min","multiple","step","src"].includes(key)) state=2
                }
            }
            if(i===1 && htmlTypes.has(name)){
                if(browserEvents.has(key) || ["dragexit","beforetoggle","toggle","load","error"].includes(key)) state=2
                if(button && ["input","select","change","beforeinput"].includes(key)) state=2
                if(["copy","cut","paste","auxclick","scrollend","reset","submit","invalid"].includes(key)) state=1
                if(routed[key]) {state=0; api=".on(EventKind."+routed[key]+")"}
                else if(equivalent[key]) {state=1; api=".on(EventKind."+equivalent[key]+")"}
            }
            if(marked.has(key)) { state=marked.get(key); api="" }
            const specific = words(componentMembers[name]?.[i]).includes(key)
            result.push({part:name, kind:vocabulary[i], key, state, api, specific})
        }
    }
    return result
}
export function summary() {
    const rows=Object.keys(ref.parts).flatMap(review)
    return states.map((name,i)=>[name,rows.filter(r=>r.state===i).length])
}
// Freeze the original component-specific subset. Never select a new denominator
// based on the current status after each round of work.
const componentMembers = JSON.parse(readFileSync(new URL("./component-members.json",import.meta.url)))
export function componentReport() {
    const sections = []
    const totals = vocabulary.map(()=>[0,0,0,0])
    for(const [part, kinds] of Object.entries(componentMembers)) {
        const rows = review(part)
        const lines = []
        for (const [index,keys] of kinds.entries()) {
            if (!keys) continue
            const entries=words(keys)
            equal(new Set(entries).size,entries.length,part)
            const members=entries.map(key=>{
                const member=rows.find(r=>r.key===key && r.kind===vocabulary[index])
                if (!member) throw Error("Missing member "+part+"."+key)
                totals[index][member.state]++
                return member
            })
            lines.push("| "+vocabulary[index]+" | "+states.map((_,state)=>members.filter(r=>r.state===state)
                .map(r=>"<code>"+r.key+"</code>").join(" ")||"—").join(" | ")+" |")
        }
        const slug = grouped.find(name=>ref.groups[name].includes(part))
        sections.push("## "+part,"","[Vue 文档](https://shadcn.icecreamqaq.com/components/"+slug+".html#signatures) · [完整成员](shadcn-api.md#"+slug+")","",
            notes[part].note,"","| 类别 | "+states.join(" | ")+" |","| --- | --- | --- | --- | --- |",...lines,"")
    }
    const counts=states.map((_,i)=>totals.reduce((sum,values)=>sum+values[i],0))
    const n=counts.reduce((a,b)=>a+b)
    equal(n,341)
    return ["# 341 项组件专属差异复核","","[全部 78 组](shadcn-components.md) · [完整核对表](shadcn-api.md) · [交互测试](../tests/ShadcnParityChecks.kt) · [原生适配测试](../tests/ShadcnAdapterChecks.kt) · [复测步骤](../scripts/shadcn/README.md)","",
        "以首次统计的 [341 项清单](../scripts/shadcn/component-members.json) 为固定基线，涉及 "+Object.keys(componentMembers).length+" 个组件或子组件。最初的 677 项部分支持中排除了 219 项通用属性、87 项事件转换及 30 项通用输入和按钮事件。原先单独统计的 755 项平台差异不在这里。","",
        "映射包含直接参数、命名插槽、类型化回调和原生组合写法。部分支持保留了可用的桌面行为，仍有作用范围、外部库、平台或类型约束。表中为逐项源码核对，测试选择了代表性路径。","",
        "| 类别 | "+states.join(" | ")+" | 总计 |","| --- | ---: | ---: | ---: | ---: | ---: |",
        ...totals.map((counts,i)=>"| "+[vocabulary[i],...counts,counts.reduce((a,b)=>a+b)].join(" | ")+" |"),
        "| "+["合计",...counts,n].join(" | ")+" |","",
        "## 原生接口的对应方式","",
        "上一轮的 56 项中，17 项补充了组件行为，29 项通过原生参数、事件和回调适配 Web 或第三方接口。映射只计入原生可表达的用法。DOM 选择器、浏览器图片请求策略、JavaScript 插件以及完整的 Intl 和 CSS 运行时均不随包提供。[用法和限制](shadcn.md#组件层可选配置)。","",
        "仍需框架或宿主提供信息的 10 项包括 Select 和 Combobox 各自的 aria-labelledby、aria-describedby、aria-errormessage、aria-invalid，以及 Toast.type 的辅助技术播报优先级和 ResizableHandle.hitAreaMargins 的指针精度分类。","",
        "- 浮层的 contentProps 接收对应原生控件的配置块。可用 ContentAttributes、MatchAnchorWidth、MinPopupWidth、AutoSizeWidth、AutoSizeHeight、InitialFocusNode、OnContent、OnDismissing 和 OverlayClosed 等配置面板。浏览器 HTMLAttributes、DOM 事件对象及 Reka 专属处理器没有一一对应的 CLR 类型。",
        "- 模型由 Kotlin 可变属性引用持有。需要局部状态时可传默认值。renderValue、renderCell、renderPage 等渲染函数把作用域参数交给插槽，内部状态变化时仅更新该插槽。",
        "- 网络传输、持久化、翻译、格式化以及复杂校验由应用注入处理函数。内置实现不会发起网络传输或写入用户配置。","",
        ...sections].join("\n")
}
export function audit(){
    const totals = vocabulary.map((v,i)=>Object.values(ref.parts).reduce((n,fields)=>n+words(fields[i]).length,0).toLocaleString("en")+" 个"+v)
    const rows = Object.keys(ref.parts).flatMap(review)
    const counts = [...vocabulary,"合计"].map(kind=>{
        const items = kind==="合计" ? rows : rows.filter(r=>r.kind===kind)
        return "| "+[kind,...states.map((_,i)=>items.filter(r=>r.state===i).length),items.length].join(" | ")+" |"
    })
    const lines=["# Vue "+ref.version+" 与 WowUI 成员核对表","","[组件索引](shadcn-components.md) · [341 项复核](shadcn-341.md) · [渲染对比](shadcn-render.md) · [接入说明](shadcn.md) · [原站](https://shadcn.icecreamqaq.com/components/)","",
        "按 "+grouped.length+" 页完整 API 表的原始成员名核对。跨页复用的子组件会在各自页面列出，汇总时按组件名称去重。共 "+Object.keys(ref.parts).length+" 个组件或子组件、"+totals.join("、")+"。","",
        "“映射”表示存在对应行为或组合写法，包括 Kotlin 参数、C# 属性、命名插槽和原生事件。“部分”表示类型、作用范围或可选行为有差异。“平台差异”限于 DOM、Vue、浏览器或特定第三方运行时。“待补”为尚无对应实现的成员。这是源码核对结果，未对每个参数组合做穷举测试。","",
        "共用接口见 [Attributes.kt](../src/shadcn.kwow/Attributes.kt)。使用 .Configure 设置未展开为 Kotlin 参数的 CLR 属性，用 .Bind 跟踪变化。Vue 的 update 事件对应属性引用回写和更新回调，子项的作用域插槽可通过渲染函数或按索引命名的槽提供。","",
        "| 类别 | "+states.join(" | ")+" | 总计 |","| --- | ---: | ---: | ---: | ---: | ---: |",...counts,"",
        "| 组件页 | 公开声明 |","| --- | --- |",
        ...grouped.map(slug=>"| ["+slug+"](#"+slug+") | "+ref.groups[slug].join(" · ")+" |")]
    for (const slug of grouped){
        lines.push("","## "+slug,"","[Vue API](https://shadcn.icecreamqaq.com/components/"+slug+".html#signatures)","")
        for(const name of ref.groups[slug]){
            lines.push("### "+name,"",notes[name]?.note??"","", "| 类别 | "+states.join(" | ")+" |","| --- | --- | --- | --- | --- |")
            const all=review(name)
            for (const k of vocabulary){
                const rows = all.filter(r=>r.kind===k)
                if(rows.length) lines.push("| "+k+" | "+states.map((_,i)=>rows.filter(r=>r.state===i).map(r=>"<code>"+r.key+"</code>").join(" ") || "—").join(" | ")+" |")
            }
            lines.push("")
        }
    }
    return lines.join("\n")
}
if(process.argv[1]===fileURLToPath(import.meta.url)){
    if (process.argv[2]) verify(process.argv[2])
    console.log(summary())
    writeFileSync(new URL("../../docs/shadcn-341.md",import.meta.url),componentReport())
    writeFileSync(new URL("../../docs/shadcn-api.md",import.meta.url),audit())
}
