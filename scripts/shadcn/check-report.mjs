import assert from "node:assert/strict"
import { readFileSync } from "node:fs"
import { createRequire } from "node:module"
import { resolve } from "node:path"
const groupCount = Number(process.argv[2])
assert.ok(groupCount > 0, "Use the build tool's shadcn check-report command")

const req = createRequire(resolve(process.env.VUE_ROOT ?? ".tools/shadcn-comparison", "package.json"))
const { chromium } = req("playwright-core")
const browser = await chromium.launch({
    executablePath: process.env.CHROME_BIN ?? "/Applications/Google Chrome.app/Contents/MacOS/Google Chrome",
    headless: true, args: ["--disable-background-networking", "--no-first-run"]
})
try {
    const page = await browser.newPage({ viewport: {width:1430, height:906}, offline:true })
    await page.route("**/*", route=>route.abort())
    const errors = []
    page.on("pageerror", error=>errors.push(error.message))
    await page.setContent(readFileSync("artifacts/shadcn-comparison.html","utf8"))
    const menu = page.locator("#menu button")
    assert.equal(await menu.count(), groupCount)
    await page.locator("#stage img").evaluateAll(images=>Promise.all(images.map(image=>image.decode())))
    await page.screenshot({path:"artifacts/shadcn-review.png"})
    await page.selectOption("#scope","specific")
    const subset=await menu.count()
    assert.ok(subset>0 && subset<=groupCount)
    await page.selectOption("#scope","partial")
    assert.ok(await menu.count()<subset)
    assert.ok(await page.locator("#members code").count()>0)
    await page.selectOption("#scope","all")
    await page.fill("#search","Select")
    await page.getByRole("button",{name:/^Select/}).click()
    await page.click("#dark")
    await page.click("[data-mode=diff]")
    await page.waitForFunction(()=>document.querySelector("canvas")?.width===960)
    await page.click("[data-mode=mix]")
    await page.fill("#alpha","33")
    assert.equal(await page.locator("#stage img").last().evaluate(img=>img.style.opacity),"0.33")
    await page.selectOption("#filter","1")
    await page.selectOption("#sort","diff")
    await page.fill("#search","unmountOnHide")
    assert.ok(await menu.count()>2)
    await page.setViewportSize({width:390,height:850})
    assert.equal(await page.evaluate(()=>document.body.scrollWidth),390)
    assert.deepEqual(errors,[])
    console.log("Report navigation, image decoding, overlay, diff and mobile layout passed")
} finally {
    await browser.close()
}
