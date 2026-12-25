import {writeFileSync} from 'node:fs'
import {typeset} from './ascii.mjs'
import {silhouette} from './silhouettes.mjs'
import {glyphs} from './glyphs.mjs'
import {W,H} from './art.mjs'

const cols=320, rows=120
const shapes=[['rift',6],['moth',3],['nova',7],['quill',6],['lunar',5],['thorn',6]]
const font=Buffer.alloc(128*7)
for(const [ch,bits] of Object.entries(glyphs)) bits.copy(font,ch.charCodeAt(0)*7)
const data=[font]
const byte=v=>Math.min(255,Math.round(v*255))
for(const [name,seed] of shapes){
  const {lines,values,near,far}=typeset(silhouette(name,seed),seed,cols)
  const grid=Buffer.alloc(cols*rows*4)
  for(let y=0;y<rows;y++) for(let x=0;x<cols;x++){
    const i=y*cols+x, k=Math.floor((y+.5)*H/rows)*W+Math.floor((x+.5)*W/cols)
    grid.set([lines[y].charCodeAt(x),byte(values[i]),byte(near[k]),byte(far[k])],4*i)
  }
  data.push(grid)
}
writeFileSync(process.argv[2],Buffer.concat(data))
