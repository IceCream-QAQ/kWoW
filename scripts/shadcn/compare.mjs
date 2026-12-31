// Convert the untouched 24-bit GPU readback to PNG and compare it with Playwright's PNG.
// Rectangles use logical units. Metrics use physical pixels, counting each changed pixel once.
import fs from "node:fs"
import { resolve } from "node:path"
import { createRequire } from "node:module"
const req = createRequire(resolve(process.env.VUE_ROOT ?? ".tools/shadcn-comparison", "package.json"))
const { PNG } = req(process.env.PNGJS ?? "pngjs")
const out = resolve("artifacts/shadcn-render")
const dir = process.argv[2] ?? "wow"
if (!["before","wow"].includes(dir)) throw Error("Usage: node scripts/shadcn/compare.mjs [before|wow]")
fs.mkdirSync(resolve(out,dir), {recursive:true})
const names=fs.readdirSync(out+"/native").filter(f=>f.endsWith(".bmp")).map(f=>f.slice(0,-4)).sort()

function decode(b) {
    const start=b.readUInt32LE(10), width=b.readInt32LE(18), h=b.readInt32LE(22), height=Math.abs(h)
    if(b.readUInt16LE(28)!==24 || b.readUInt32LE(30)!==0) throw Error("Expected an uncompressed BMP24")
    const png=new PNG({width,height}), stride=(width*3+3)&~3
    for(let y=0;y<height;y++){
        let p=start+stride*(h<0?y:height-y-1),q=y*width*4
        for(let x=0;x<width;x++,p+=3,q+=4){
            png.data[q]=b[p+2]; png.data[q+1]=b[p+1]; png.data[q+2]=b[p]; png.data[q+3]=255
        }
    }
    return png
}
function bounds(png) {
    const {width:w,height:h,data:d}=png
    let left=w,top=h,right=-1,bottom=-1,pixels=0
    for (let y=0;y<h;y++) for(let x=0,p=y*w*4;x<w;x++,p+=4){
        if(Math.max(Math.abs(d[p]-d[0]),Math.abs(d[p+1]-d[1]),Math.abs(d[p+2]-d[2]))<=6)continue
        pixels++; left=Math.min(left,x);top=Math.min(top,y);right=Math.max(right,x);bottom=Math.max(bottom,y)
    }
    return {pixels, rect:pixels?[left/2,top/2,(right+1-left)/2,(bottom+1-top)/2]:[0,0,0,0],bg:[...d.slice(0,3)]}
}
const stats={}
for(const id of names){
    const gpu=decode(fs.readFileSync(out+"/native/"+id+".bmp"))
    const vue=PNG.sync.read(fs.readFileSync(out+"/vue/"+id+".png"))
    if(gpu.width!==vue.width || gpu.height!==vue.height || gpu.width!==960 || gpu.height!==840) throw Error("Size mismatch "+id)
    fs.writeFileSync(out+"/"+dir+"/"+id+".png",PNG.sync.write(gpu,{colorType:2,deflateLevel:5}))
    const a=vue.data,b=gpu.data
    let diff=0,sum=0,union=0
    for(let i=0;i<a.length;i+=4){
        const r=Math.abs(a[i]-b[i]),g=Math.abs(a[i+1]-b[i+1]),bl=Math.abs(a[i+2]-b[i+2])
        sum+=r+g+bl
        if(Math.max(r,g,bl)>16)diff++
        if(Math.max(Math.abs(a[i]-a[0]),Math.abs(b[i]-b[0]),Math.abs(a[i+1]-a[1]),Math.abs(b[i+1]-b[1]),Math.abs(a[i+2]-a[2]),Math.abs(b[i+2]-b[2]))>6)union++
    }
    stats[id]={vue:bounds(vue),wow:bounds(gpu),changed:diff,union,mae:+(sum/(a.length*0.75)).toFixed(3)}
}
fs.writeFileSync(out+"/"+dir+".json",JSON.stringify(stats,null,2))
console.log(names.length,"pairs",Object.entries(stats).filter(([,s])=>!s.vue.pixels||!s.wow.pixels).map(([k])=>k))
console.log("Average channel difference",Object.values(stats).reduce((n,s)=>n+s.mae,0)/names.length)
