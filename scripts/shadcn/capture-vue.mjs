// A private headless browser context, local bundle and loopback-only assets.
import { createRequire } from "node:module"
import { dirname, resolve } from "node:path"
import { fileURLToPath } from "node:url"
import { readFileSync, mkdirSync, writeFileSync, readdirSync } from "node:fs"

const here = dirname(fileURLToPath(import.meta.url))
const root = resolve(process.env.VUE_ROOT ?? ".tools/shadcn-comparison")
const out = resolve("artifacts/shadcn-render")
const req = createRequire(resolve(root, "package.json"))
const { chromium } = req("playwright-core")
const { build } = req("esbuild")
const js = await build({
    stdin: { contents: readFileSync(resolve(here, "vue.mjs"), "utf8"), resolveDir: root },
    platform: "browser", format: "esm", bundle: true, write: false, define: { "process.env.NODE_ENV": '"production"' }
})
const html = `<!DOCTYPE html><html lang="zh-CN"><meta charset="utf-8">
<link rel="stylesheet" href="/style.css">
<style>
html{font-size:16px}body{margin:0;background:var(--sv-background);color:var(--sv-foreground);font:14px/1.4 -apple-system,system-ui,sans-serif}
#stage{margin:32px;width:416px;display:flex;flex-direction:column}
*,*:before,*:after{box-sizing:border-box;animation-duration:0s!important;transition-duration:0s!important;caret-color:transparent!important}
</style><div id="stage"></div><script type="module" src="/app.js"></script></html>`
const browser = await chromium.launch({
    headless: true, executablePath: process.env.CHROME_BIN ?? "/Applications/Google Chrome.app/Contents/MacOS/Google Chrome",
    args: ["--disable-background-networking", "--no-first-run"]
})
const folder = resolve(out, "vue")
mkdirSync(folder, { recursive: true })
const requested = process.argv.slice(2)
const all = requested.length ? requested : readdirSync(resolve(out, "native")).filter(f => /^light-.*\.bmp$/.test(f)).map(f => f.slice(6,-4))
if (!all.length) throw Error("Capture the WowUI reference set first")
try {
    const context = await browser.newContext({ viewport: { width: 480, height: 420 }, deviceScaleFactor: 2, locale: "zh-CN", timezoneId: "Asia/Shanghai", reducedMotion:"reduce" })
    await context.route("**/*", route => {
        const u = new URL(route.request().url())
        if (u.origin !== "http://fixture.local") return route.abort()
        if (u.pathname === "/") return route.fulfill({ contentType:"text/html", body:html })
        if (u.pathname === "/app.js") return route.fulfill({ contentType:"text/javascript", body:js.outputFiles[0].text })
        if (u.pathname === "/style.css" || /^\/theme-fonts\/[\w.-]+$/.test(u.pathname)) return route.fulfill({ path: resolve(root,"dist",u.pathname.slice(1)) })
        return route.abort()
    })
    const image = readFileSync(resolve(out,"native/image.txt"),"utf8")
    const errors = []
    let index=0
    const cases = ["light","dark"].flatMap(mode=>all.map(name=>({mode,name})))
    async function worker() {
        const page = await context.newPage()
        page.setDefaultTimeout(8000)
        // Keep the current-day marker consistent with ShadcnRender.kt on every run.
        await page.clock.setFixedTime(new Date("2026-12-30T12:00:00+08:00"))
        while (index < cases.length) {
            const {name,mode} = cases[index++]
            const id = mode+"-"+name
            const onError = err => errors.push(id+" "+err.message)
            page.on("pageerror", onError)
            try {
                await page.goto("http://fixture.local/")
                if(name === "ImageViewer") await page.evaluate(v => window.testImage = v, image)
                await page.evaluate(([n,d]) => window.captureCase(n,d), [name,mode === "dark"])
                if (name === "ContextMenu") await page.locator("#stage button").first().click({ button:"right" })
                await page.waitForTimeout(["Toast","Toaster","ChartContainer","ImageViewer","Drawer"].includes(name) ? 450 : 90)
                const result = await page.evaluate(() => ({
                    title: document.body.innerText.slice(0,70),
                    slots: [...document.querySelectorAll("[data-slot]")].map(el => {
                        const {x,y,width,height} = el.getBoundingClientRect()
                        return [el.dataset.slot,x,y,width,height]
                    })
                }))
                await page.screenshot({ path: resolve(folder,id+".png"), animations:"disabled" })
                writeFileSync(resolve(folder,id+".json"), JSON.stringify(result))
                console.log(id, result.slots.length, result.title.replaceAll("\n"," ").slice(0,50))
            } catch (err) { onError(err) }
            page.off("pageerror", onError)
        }
        await page.close()
    }
    await Promise.all([worker(), worker(), worker()])
    if (errors.length) { console.error(errors); process.exitCode=1 }
} finally { await browser.close() }
