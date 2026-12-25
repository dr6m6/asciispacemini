import {W,H,blur,random,noiseTable} from './art.mjs'

const {min,floor} = Math
const ramp = [" .,'",'.:;','-:+!', '+/x*','xo<V>', 'YXVZK','0AHNM','WB8%#','@#&$']
const pick = (str,rand) => str[floor(rand()*str.length)]

export function typeset(mask,seed,cols) {
  const rand = random(seed+27), noise = noiseTable(rand)
  const rows = cols*3/8, dx = W/cols, dy = H/rows
  const lines = []
  const values = new Float32Array(cols*rows)
  const near = blur(Float32Array.from(mask),9)
  const far = blur(Float32Array.from(mask),46)
  for(let j=0;j<rows;j++){
    let line=''
    for(let i=0;i<cols;i++){
      const x = (i+.5)*dx-W/2, y = (j+.5)*dy-H/2
      const p = floor(y+H/2)*W+floor(x+W/2)
      const n = noise(x/68,y/55)
      const f = far[p]
      let cover = 0
      for(let v=0;v<4;v++)for(let u=0;u<4;u++){
        cover += mask[floor((j+(v+.5)/4)*dy)*W+floor((i+(u+.5)/4)*dx)]/16
      }
      let light = 0
      if(cover>0) {
        const edge = 1-near[p]
        light = (.59+.56*edge+.24*n+.22*rand())*Math.sqrt(cover)
      }
      const level = min(ramp.length-1, floor(light*ramp.length))
      line += light===0 ? ' ' : pick(ramp[level],rand)
      values[j*cols+i] = light
    }
    lines.push(line)
  }
  return {lines,values,near,far}
}
