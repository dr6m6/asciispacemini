const {floor, max, min} = Math
const smooth = t => t*t*(3-2*t)
const mix = (a,b,t) => a+(b-a)*t
export function random(seed) {
  return () => {
    seed = (seed + 0x6d2b79f5) | 0
    let a = Math.imul(seed ^ seed >>> 15, seed | 1)
    a ^= a + Math.imul(a ^ a >>> 7, a | 61)
    return ((a ^ a >>> 14) >>> 0) / 4294967296
  }
}

export function noiseTable(rand) {
  const values = Float32Array.from({length:65536}, () => rand()*2-1)
  return (x,y) => {
    const ix = floor(x), iy = floor(y)
    const p = (ix+iy*256)&65535
    const u = smooth(x-ix), v = smooth(y-iy)
    return mix(mix(values[p], values[(p+1)&65535], u),
               mix(values[(p+256)&65535], values[(p+257)&65535], u), v)
  }
}

export const W = 1600, H = 900
export function blur(data,r) {
  let a = data.slice(), b = new Float32Array(data.length)
  function pass(w,h){
    for(let j=0;j<h;j++){
      const row=j*w
      let sum=a[row]*r
      for(let i=0;i<=r;i++) sum+=a[row+i]
      for(let i=0;i<w;i++){
        b[i*h+j]=sum/(2*r+1)
        sum+=a[row+min(w-1,i+r+1)]-a[row+max(0,i-r)]
      }
    }
    ;[a,b]=[b,a]
  }
  for(let i=0;i<3;i++){pass(W,H);pass(H,W)}
  return a
}
