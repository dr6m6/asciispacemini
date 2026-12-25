package dev.dr6m6.asciispacemini;

final class Scene {
    static final int PHOTO = 6;
    static final String[] NAMES = {"rift", "moth", "star", "quill", "moon", "thorn"};
    static final String[] PALETTES = {"dusk", "frost", "mono", "paper", "graphite", "wine", "amber", "jade", "silver"};
    static final int[][] COLORS = {
        {0xfff8e6ff,0xff8136dc,0xff090410}, {0xffdbf5ff,0xff226ad2,0xff020308},
        {0xffffffff,0xff777777,0xff000000}, {0xff151515,0xff858585,0xfff4f4f4},
        {0xff000000,0xff000000,0xff292929}, {0xffffdee6,0xff86182c,0xff060103},
        {0xfffff1c7,0xffde530c,0xff0f0601}, {0xffd6ffdb,0xff19aa66,0xff010905},
        {0xfff4f7ff,0xff7181a0,0xff020308}
    };
    private static final int[] MONO=COLORS[2];
    int shape=1, scale=94, glow=135, fps=24, speed=70, snow=18, fall=60, detail=2;
    int ink=MONO[0], halo=MONO[1], bg=MONO[2], flake=0xffffffff;
    boolean motion=true, breathe, shimmer, invert;
    String photo="";

    void palette(int[] rgb) {
        ink=rgb[0]; halo=rgb[1]; bg=rgb[2];
    }

    boolean moving() {
        return (motion && shape!=PHOTO) || breathe || shimmer;
    }

    boolean animated() {
        return moving() || snow>0;
    }

    String pack() {
        return shape+","+scale+","+glow+","+fps+","+speed+","+snow+","+fall+","+detail+","+
            ink+","+halo+","+bg+","+flake+","+motion+","+breathe+","+shimmer+","+invert+","+photo;
    }

    static Scene unpack(String raw) {
        Scene s=new Scene();
        if (raw==null) return s;
        String[] f=raw.split(",",-1);
        if (f.length!=17) return s;
        try {
            s.shape=Integer.parseInt(f[0]); s.scale=Integer.parseInt(f[1]);
            s.glow=Integer.parseInt(f[2]); s.fps=Integer.parseInt(f[3]);
            s.speed=Integer.parseInt(f[4]); s.snow=Integer.parseInt(f[5]);
            s.fall=Integer.parseInt(f[6]); s.detail=Integer.parseInt(f[7]);
            s.ink=Integer.parseInt(f[8]); s.halo=Integer.parseInt(f[9]);
            s.bg=Integer.parseInt(f[10]); s.flake=Integer.parseInt(f[11]);
            s.motion=Boolean.parseBoolean(f[12]); s.breathe=Boolean.parseBoolean(f[13]);
            s.shimmer=Boolean.parseBoolean(f[14]); s.invert=Boolean.parseBoolean(f[15]);
            s.photo=f[16];
            if (s.shape<0 || s.shape>PHOTO || s.scale<25 || s.scale>(s.shape==PHOTO?200:100)
                || s.glow<0 || s.glow>200 || s.fps<5 || s.fps>120 || s.speed<1 || s.speed>200
                || s.snow<0 || s.snow>240 || s.fall<1 || s.fall>200 || s.detail<0 || s.detail>3
                || (s.shape==PHOTO ? !s.photo.matches("[0-9a-f-]{36}") : !s.photo.isEmpty())) return new Scene();
            return s;
        } catch (NumberFormatException error) {
            return new Scene();
        }
    }
}
