package dev.dr6m6.asciispacemini;

import java.nio.ByteBuffer;
import java.util.Arrays;

final class Renderer {
    static { System.loadLibrary("asciispace"); }
    private static native int cacheSize();
    private static synchronized native int render(int[] pixels,int w,int h,ByteBuffer cache,
        boolean reset,String config,byte[] gray,int pw,int ph,double motion,double fall,
        double utc,double slideTime,int from,int to);

    private final ByteBuffer cache=ByteBuffer.allocateDirect(cacheSize());
    private final int w,h;
    final int[] pixels;
    private String previous;
    private Photo image;
    private int target;

    Renderer(int w,int h) {
        this.w=w; this.h=h;
        pixels=new int[w*h];
    }

    int draw(Scene s,Photo photo,double time,double fall) {
        return draw(s,photo,time,fall,s.utc(System.nanoTime(),System.currentTimeMillis()),1,0,0);
    }

    int draw(Scene s,Photo photo,double time,double fall,double utc,double slide,int from,int to) {
        if (s.shape==Scene.PHOTO && photo==null) {
            Arrays.fill(pixels,s.bg);
            previous=null;
            return 0;
        }
        String config=s.encode();
        boolean reset=!config.equals(previous) || image!=photo || target!=to;
        previous=config;
        image=photo;
        target=to;
        int fps=render(pixels,w,h,cache,reset,config,photo==null?null:photo.gray,
            photo==null?0:photo.w,photo==null?0:photo.h,time,fall,utc,slide,from,to);
        if (fps<0) throw new IllegalArgumentException("invalid renderer configuration");
        return fps;
    }
}
