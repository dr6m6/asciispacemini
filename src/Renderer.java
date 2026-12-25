package dev.dr6m6.asciispacemini;

import java.util.Arrays;
import static java.lang.Math.*;

// Port of asciispace engine/{render,motion,picture}.h. One instance per surface.
// The shared asset contains 128 5x7 glyphs followed by six 320x120 RGBA-like
// grids (character, intensity, near glow, far glow).
final class Renderer {
    static final int FONT=128*7, GRID=320*120*4, BYTES=FONT+6*GRID;
    private static final String SNOW=".*+:x'/;", SPARK="@#%&8MX";
    private final byte[] data;
    private final int w,h;
    final int[] pixels;
    private int[] still;
    private Scene cached;
    private final int[] ink=new int[256], halo=new int[256], flicker=new int[256];

    Renderer(byte[] data,int w,int h) {
        this.data=data;
        this.w=w; this.h=h;
        pixels=new int[w*h];
    }

    static int hash(int x) {
        x^=x>>>16; x*=0x7feb352d; x^=x>>>15; x*=0x846ca68b;
        return x^(x>>>16);
    }

    private static double unit(int x) { return (hash(x)&0xffffffffL)/4294967296.; }
    private static int clamp(int x) { return x<0 ? 0 : min(255,x); }

    private static int tint(int from,int to,double mix,double lift) {
        int result=0xff000000;
        for (int shift=0;shift<=16;shift+=8) {
            int v=(from>>shift)&255;
            result|=clamp((int)(v+(((to>>shift)&255)-v)*mix+lift))<<shift;
        }
        return result;
    }

    private void glyph(int x,int y,int size,int ch,int color) {
        if (x<0 || y<0 || x+5*size>w || y+7*size>h) return;
        for (int j=0;j<7;j++) {
            int bits=data[ch*7+j];
            for (int i=0;i<5;i++) if ((bits&(16>>i))!=0) {
                int pos=(y+j*size)*w+x+i*size;
                pixels[pos]=color;
                if (size==2) pixels[pos+1]=pixels[pos+w]=pixels[pos+w+1]=color;
            }
        }
    }

    void draw(Scene s,Photo photo,double time,double snowTime) {
        if (cached==s && still!=null) {
            System.arraycopy(still,0,pixels,0,pixels.length);
        } else {
            Arrays.fill(pixels,s.bg);
            if (s.shape==Scene.PHOTO) {
                if (photo!=null) picture(s,photo,time);
            } else shape(s,time);
            if (!s.moving() && s.snow>0) {
                if (still==null) still=new int[pixels.length];
                System.arraycopy(pixels,0,still,0,pixels.length);
                cached=s;
            } else {
                cached=null;
                still=null;
            }
        }
        for (int i=0;i<s.snow;i++) {
            double z=unit(i+812);
            int x=(int)(w*unit(i+22)+sin(snowTime*.61+5*i)*h*.018);
            int y=(int)(((unit(i+93)+snowTime*(.023+.066*z))%1)*(h+20))-10;
            glyph(x,y,z>.92 && h>=900 ? 2:1,SNOW.charAt(hash(i)&7),tint(s.bg,s.flake,(56+168*z)/255,0));
        }
    }

    // Return the sampled cell as four packed bytes. Interpolate the three light
    // channels only, retaining the glyph of the strongest source.
    private int sample(int base,double x,double y) {
        x+=159.5; y=y/1.5+59.5;
        if (x<0 || y<0 || x>=319 || y>=119) return 0;
        int a=base+4*((int)y*320+(int)x), b=a+1280;
        if ((data[a+3]|data[a+7]|data[b+3]|data[b+7]|data[a+1]|data[a+5]|data[b+1]|data[b+5]
            |data[a+2]|data[a+6]|data[b+2]|data[b+6])==0) return 0;
        x-=(int)x; y-=(int)y;
        double wa=(1-x)*(1-y), wb=x*(1-y), wc=(1-x)*y, wd=x*y;
        int cell=0;
        for (int k=1;k<4;k++) {
            int v=(int)(.5+wa*(data[a+k]&255)+wb*(data[a+4+k]&255)+wc*(data[b+k]&255)+wd*(data[b+4+k]&255));
            cell|=v<<(8*k);
        }
        int best=a;
        double m=wa*(data[a+1]&255);
        if (wb*(data[a+5]&255)>m) { m=wb*(data[a+5]&255); best=a+4; }
        if (wc*(data[b+1]&255)>m) { m=wc*(data[b+1]&255); best=b; }
        if (wd*(data[b+5]&255)>m) best=b+4;
        return cell|(((cell>>>8)&255)>5 ? data[best] : ' ');
    }

    private void shape(Scene s,double t) {
        double angle=s.shape==2 ? .32*t : .19*sin(.86*t);
        double cs=cos(angle), sn=sin(angle), stroke=.5-.5*cos(3.8*t), sweep=sin(3.8*t);
        double phase=s.breathe ? sin(.83*t) : 0;
        double pitch=min(w/210.,h/180.)*s.scale*.01;
        double step=max(1,5.85/pitch), spacing=step*pitch*(1+.021*phase);
        int nx=(int)(160/step),ny=(int)(60/step), size=pitch>=10.8?2:1;
        int base=FONT+s.shape*GRID;
        double strength=s.glow*.01;
        boolean light=((s.bg>>16)&255)*3+((s.bg>>8)&255)*6+(s.bg&255)>1440;
        for (int j=-ny;j<ny;j++) {
            int y0=(int)(h*.5+j*spacing*1.5), y1=(int)(h*.5+(j+1)*spacing*1.5);
            if (y0<0 || y1>h) continue;
            double row=(j+.5)*step*1.5;
            double seam=.29*row+2*sin(.19*row), gap=2.8*(1-cos(1.7*t-.055*row));
            double slip=2.5*sin(1.7*t-.055*row);
            for (int i=-nx;i<nx;i++) {
                int x0=(int)(w*.5+i*spacing),x1=(int)(w*.5+(i+1)*spacing);
                if (x0<0 || x1>w) continue;
                double x=(i+.5)*step, y=row;
                int k=(int)(y/1.5+60)*320+(int)(x+160);
                int cell;
                if (!s.motion) {
                    int p=base+k*4;
                    cell=data[p]|((data[p+1]&255)<<8)|((data[p+2]&255)<<16)|(data[p+3]<<24);
                } else {
                    switch (s.shape) {
                        case 0:
                            double side=copySign(1,x-seam);
                            if (abs(x-seam)<gap) continue;
                            x-=side*gap; y-=side*slip;
                            break;
                        case 1:
                            double u=.975*x-.224*y, v=.224*x+.975*y;
                            double span=max(0,abs(u)-4);
                            double dx=stroke*(.84-.004*v)*copySign(span,u),dy=.1*sweep*span;
                            x+=.975*dx+.224*dy; y+=.975*dy-.224*dx;
                            break;
                        case 2: case 4:
                            if (s.shape==4) { x-=6*sin(.86*t); y-=4*sin(1.72*t); }
                            double xx=x*cs+y*sn;
                            y=y*cs-x*sn; x=xx;
                            break;
                        case 3:
                            double d=(x-y+120)/240;
                            double bend=d*(7*sin(1.6*t-2*d)+2*sin(3.2*t-5*d));
                            x-=bend; y-=bend;
                            break;
                        case 5:
                            double arm=max(0,abs(x)-5);
                            y+=arm*.16*sin(1.85*t+.044*y-.025*arm);
                    }
                    cell=sample(base,x,y);
                }
                int ch=cell&255, value=(cell>>>8)&255, near=(cell>>>16)&255, far=cell>>>24;
                if (cell==0 || (ch==32 && (s.glow==0 || (near|far)==0))) continue;
                double pulse=s.shimmer ? sin(t*(1.1+unit(k)*1.2)+unit(k+17)*6.28) : 0;
                double shine=value/255.*(1.11+.22*pulse+.06*phase);
                double intensity=(near*.21+far*.71)/255.*(.9+.12*unit(k+50)+.13*phase)*strength;
                int color=tint(s.bg,s.halo,intensity,(light?-1:1)*near*.14*shine*strength);
                if (s.glow>0 && (near|far)!=0) {
                    for (int b=y0;b<y1;b++) for (int p=b*w+x0;p<b*w+x1;p++)
                        pixels[p]=intensity<.1 ? color : tint(color,color,0,(hash(p)&15)-8);
                }
                if (ch!=32) {
                    if (pulse>.91 && value>120) ch=SPARK.charAt((int)((hash(k+(int)(t*.38))&0xffffffffL)%7));
                    glyph((x0+x1)/2-2*size,(y0+y1)/2-3*size,size,ch,tint(color,s.ink,min(1,shine+.16),0));
                }
            }
        }
    }

    private static final int[] WIDTH={12,6,4,3}, HEIGHT={18,9,6,4};
    private static final int[][] SMALL={{0},{0,0,0,0,2},{0,2,0,2,0},{0,0,7,0,0},
        {0,2,7,2,0},{0,5,2,5,0},{0,2,5,7,0},{5,5,2,5,5},
        {5,5,7,5,5},{7,5,7,5,7},{5,7,5,7,5},{7,5,7,6,7}};
    private static final int[][] TINY={{0},{0,0,2,0},{2,0,2,0},{0,7,0,0},
        {2,7,2,0},{5,2,5,0},{2,5,3,0},{5,2,2,5},
        {5,7,5,5},{7,5,7,7},{5,7,7,5},{7,7,5,7}};
    private static final String RAMP=" .:-+xoXH8#@";

    private void picture(Scene s,Photo p,double t) {
        int level=s.detail, cw=WIDTH[level], ch=HEIGHT[level];
        double scale=min((double)w/p.w,(double)h/p.h)*s.scale*.01;
        int cols=max(1,(int)round(p.w*scale/cw)), rows=max(1,(int)round(p.h*scale/ch));
        double zoom=s.breathe ? 1+.021*sin(.83*t) : 1;
        int left=max(0,(int)((cols-w/(zoom*cw))*.5)), top=max(0,(int)((rows-h/(zoom*ch))*.5));
        for (int i=0;i<256;i++) {
            ink[i]=tint(s.bg,s.ink,min(1,sqrt(i/255.)*1.06),0);
            halo[i]=tint(s.bg,s.halo,i*105.*s.glow/(25500*255),0);
            flicker[i]=s.shimmer?(int)round(16*sin(t*(1.1+unit(i))+i*2.4)):0;
        }
        for (int j=top;j<rows-top;j++) {
            int y0=(int)round((h+(2*j-rows)*ch*zoom)*.5);
            int y1=(int)round((h+(2*j+2-rows)*ch*zoom)*.5);
            int a=(4*j+1)*p.h/(4*rows)*p.w, b=(4*j+3)*p.h/(4*rows)*p.w;
            for (int i=left;i<cols-left;i++) {
                int x0=(int)round((w+(2*i-cols)*cw*zoom)*.5);
                int x1=(int)round((w+(2*i+2-cols)*cw*zoom)*.5);
                int u=(4*i+1)*p.w/(4*cols), v=(4*i+3)*p.w/(4*cols);
                int lum=((p.gray[a+u]&255)+(p.gray[a+v]&255)+(p.gray[b+u]&255)+(p.gray[b+v]&255)+2)/4;
                if (s.invert) lum=255-lum;
                if (lum<8) continue;
                int seed=hash(j*cols+i), pulse=flicker[seed&255];
                int idx=max(1,clamp(lum+((seed>>>8)&31)-15)*12/256);
                if (pulse>14 && idx>=9) idx=9+(seed&0x7fffffff)%3;
                int fg=ink[clamp(lum+pulse*lum/255)], bg=halo[lum];
                for (int y=max(0,y0);y<min(h,y1);y++) {
                    int r=(y-y0)*ch/(y1-y0);
                    int mask;
                    if (level<2) {
                        r=r/(level==0?2:1)-1;
                        mask=r<0 || r>=7 ? 0 : data[RAMP.charAt(idx)*7+r];
                    } else mask=level==2 ? (r<5 ? SMALL[idx][r] : 0) : TINY[idx][r];
                    for (int x=max(0,x0);x<min(w,x1);x++) {
                        int col=(x-x0)*cw/(x1-x0);
                        int bit=level<2 ? 16>>(level==0?col/2:col) : 4>>col;
                        pixels[y*w+x]=(mask&bit)!=0 ? fg : bg;
                    }
                }
            }
        }
    }
}
