package dev.dr6m6.asciispacemini;

import java.io.*;
import java.util.*;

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

        Renderer r=new Renderer(1080,2400);
        Scene initial=new Scene();
        r.draw(initial,null,.4,.7);
        check(Arrays.stream(r.pixels).allMatch(c->(c&0xffffff)==(c&255)*0x010101));
        initial.palette(Scene.COLORS[0]);
        r.draw(Scene.unpack(initial.pack()),null,.4,.7);
        check(Arrays.stream(r.pixels).anyMatch(c->(c&0xffffff)!=(c&255)*0x010101));
        int count=0;
        Scene photoGroup=new Scene();
        photoGroup.select(Scene.PHOTO);
        check(photoGroup.group()==Scene.GROUPS.length);
        Renderer fresh=new Renderer(1080,2400);
        final double utc=1798232700;
        for (int[] group:Scene.GROUP_IDS) for (int i:group) {
            Scene s=new Scene();
            s.select(i); s.snow=0;
            check(Scene.GROUP_IDS[s.group()]==group);
            if (i<6) s.palette(Scene.COLORS[new int[]{5,0,6,8,1,7}[i]]);
            if (i==Scene.JUPITER) s.original();
            check(s.pack().equals(Scene.unpack(s.pack()).pack()));
            r.draw(s,null,0,0,utc,1,0,0);
            int hash=Arrays.hashCode(r.pixels);
            save(r,1080,2400,Scene.NAMES[i]);
            check(Arrays.stream(r.pixels).filter(x->x!=s.bg).count()>15000);
            check(Arrays.stream(r.pixels).allMatch(x->x>>>24==255));
            r.draw(s,null,.84,0,utc+3600,1,0,0);
            check(hash!=Arrays.hashCode(r.pixels));
            s.motion=s.spaceMotion=s.twinkle=s.drift=false;
            int fps=r.draw(s,null,.84,1,utc,1,0,0);
            check(fps==(i==Scene.JUPITER?1:0));
            hash=Arrays.hashCode(r.pixels);
            r.draw(s,null,7,9,utc,1,0,0);
            check(hash==Arrays.hashCode(r.pixels));
            s.snow=240; s.starCount=600; s.twinkle=s.drift=true;
            s.season=count%4;
            r.draw(s,null,7,9,utc,1,0,0);
            r.draw(s,null,7,10,utc,1,0,0);
            fresh.draw(s,null,7,10,utc,1,0,0);
            check(Arrays.equals(fresh.pixels,r.pixels));
            check(hash!=Arrays.hashCode(r.pixels));
            s.snow=0;
            Set<Integer> grids=new HashSet<>();
            for (s.detail=0;s.detail<4;s.detail++) {
                fresh.draw(s,null,0,0,utc,1,0,0);
                grids.add(Arrays.hashCode(fresh.pixels));
            }
            check(grids.size()==4);
            count++;
        }
        check(count==28);
        Scene model=new Scene();
        int base=model.ink;
        model.select(26);
        int original=model.ink;
        model.ink=123; model.params[0][2]=177;
        model.select(32);
        model=Scene.unpack(model.pack());
        model.select(26);
        check(model.ink==123 && model.params[0][2]==177);
        model.original(); check(model.ink==original && model.params[0][2]==177);
        model.select(1); check(model.ink==base);
        model.setRate(60,1000000000L,100000);
        model.setRate(3600,2000000000L,101000);
        check(model.utc(3000000000L,102000)==3760);
        check(model.frameUtc(3000000001L,102000)==3760);
        model=Scene.unpack(model.pack());
        check(model.utc(3000000000L,102000)==3760);
        model.setRate(1,3000000000L,102000);
        check(model.utc(3000000000L,102000)==102);
        model.speed(45,false);
        model.resetClocks();
        check(Math.abs(model.phase(2000000000L,false)-.9)<1e-6);
        model.lift=35;
        check(model.lockLift(1080,2400)>400 && model.lockLift(2400,1080)<50);
        check(r.draw(model,null,1,0,utc,.15,0,350)==60);
        r.draw(model,null,1,0,utc,1,0,350);
        fresh.draw(model,null,1,0,utc,1,0,350);
        check(Arrays.equals(fresh.pixels,r.pixels));
        Photo p=new Photo(73,119);
        for (int i=0;i<p.gray.length;i++) p.gray[i]=(byte)(i%73*255/72);
        File file=new File("build/photo");
        p.save(file);
        check(Arrays.equals(Photo.read(file).gray,p.gray));
        Scene s=new Scene();
        s.shape=6; s.photo=UUID.randomUUID().toString(); s.snow=0;
        check(Scene.unpack(s.pack()).photo.equals(s.photo));
        check(Scene.unpack(s.pack().substring(0,s.pack().indexOf(s.photo)+36)).photo.equals(s.photo));
        s.shimmer=true;
        for (s.framing=0;s.framing<3;s.framing++)
        for (int d=0;d<4;d++) for (int zoom:new int[]{25,100,200}) {
            s.detail=d; s.scale=zoom;
            Renderer small=new Renderer(321,677);
            s.invert=false;
            small.draw(s,p,2,0);
            int hash=Arrays.hashCode(small.pixels);
            s.invert=true;
            small.draw(s,p,2,0);
            check(hash!=Arrays.hashCode(small.pixels));
        }
        s.framing=1; s.scale=100; s.invert=false;
        s.alignX=0; r.draw(s,p,0,0);
        int left=Arrays.hashCode(r.pixels);
        s.alignX=100; r.draw(s,p,0,0);
        check(left!=Arrays.hashCode(r.pixels));
        check(Scene.unpack(s.pack()).alignX==100);
        check(Scene.unpack("broken").shape==1);
        check(Scene.unpack(s.pack().replace(s.photo,"../oops")).shape==1);
        System.out.println("28 scenes, motion, seasons, photo framing, 4 grids and scene storage passed");
    }
}
