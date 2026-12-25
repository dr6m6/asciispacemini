package dev.dr6m6.asciispacemini;

import java.io.*;
import java.util.*;
import java.nio.file.*;
import java.awt.image.BufferedImage;
import javax.imageio.ImageIO;

public final class Check {
    static void check(boolean ok) {
        if (!ok) throw new AssertionError();
    }

    static void save(Renderer renderer,int w,int h,String name) throws Exception {
        BufferedImage image=new BufferedImage(w,h,BufferedImage.TYPE_INT_RGB);
        image.setRGB(0,0,w,h,renderer.pixels,0,w);
        ImageIO.write(image,"png",new File("out/"+name+".png"));
    }

    public static void main(String[] args) throws Exception {
        byte[] data=Files.readAllBytes(Paths.get("build/grids"));
        check(data.length==Renderer.BYTES);
        Renderer r=new Renderer(data,1080,2400);
        Scene initial=new Scene();
        r.draw(initial,null,.4,.7);
        check(Arrays.stream(r.pixels).allMatch(c->(c&0xffffff)==(c&255)*0x010101));
        initial.palette(Scene.COLORS[0]);
        r.draw(Scene.unpack(initial.pack()),null,.4,.7);
        check(Arrays.stream(r.pixels).anyMatch(c->(c&0xffffff)!=(c&255)*0x010101));
        for (int i=0;i<6;i++) {
            Scene s=new Scene();
            s.shape=i; s.snow=0;
            s.palette(Scene.COLORS[new int[]{5,0,6,8,1,7}[i]]);
            check(s.pack().equals(Scene.unpack(s.pack()).pack()));
            r.draw(s,null,0,0);
            int hash=Arrays.hashCode(r.pixels);
            save(r,1080,2400,Scene.NAMES[i]);
            check(Arrays.stream(r.pixels).filter(x->x!=s.bg).count()>15000);
            r.draw(s,null,.84,0);
            check(hash!=Arrays.hashCode(r.pixels));
            s.motion=false;
            check(!s.animated());
            r.draw(s,null,.84,1);
            hash=Arrays.hashCode(r.pixels);
            r.draw(s,null,7,9);
            check(hash==Arrays.hashCode(r.pixels));
            s.snow=240;
            r.draw(s,null,7,9);
            r.draw(s,null,7,10);
            Renderer fresh=new Renderer(data,1080,2400);
            fresh.draw(s,null,7,10);
            check(Arrays.equals(fresh.pixels,r.pixels));
            check(hash!=Arrays.hashCode(r.pixels));
        }
        Photo p=new Photo(73,119);
        for (int i=0;i<p.gray.length;i++) p.gray[i]=(byte)(i%73*255/72);
        File file=new File("build/photo");
        p.save(file);
        check(Arrays.equals(Photo.read(file).gray,p.gray));
        Scene s=new Scene();
        s.shape=6; s.photo=UUID.randomUUID().toString(); s.snow=0;
        check(!s.animated() && Scene.unpack(s.pack()).photo.equals(s.photo));
        s.breathe=s.shimmer=true;
        for (int d=0;d<4;d++) for (int zoom:new int[]{25,100,200}) {
            s.detail=d; s.scale=zoom;
            Renderer small=new Renderer(data,321,677);
            s.invert=false;
            small.draw(s,p,2,0);
            int hash=Arrays.hashCode(small.pixels);
            s.invert=true;
            small.draw(s,p,2,0);
            check(hash!=Arrays.hashCode(small.pixels));
        }
        check(Scene.unpack("broken").shape==1);
        check(Scene.unpack(s.pack().replace(s.photo,"../oops")).shape==1);
        System.out.println("6 shapes, motion, snow, photo, 4 grids and scene storage passed");
    }
}
