package dev.dr6m6.asciispacemini;

final class Scene {
    static final int PHOTO=6, JUPITER=25, FIRST_MODEL=26;
    static final String[] PALETTES = {"dusk", "frost", "mono", "paper", "graphite", "wine", "amber", "jade", "silver"};
    static final int[][] COLORS = {
        {0xfff8e6ff,0xff8136dc,0xff090410}, {0xffdbf5ff,0xff226ad2,0xff020308},
        {0xffffffff,0xff777777,0xff000000}, {0xff151515,0xff858585,0xfff4f4f4},
        {0xff000000,0xff000000,0xff292929}, {0xffffdee6,0xff86182c,0xff060103},
        {0xfffff1c7,0xffde530c,0xff0f0601}, {0xffd6ffdb,0xff19aa66,0xff010905},
        {0xfff4f7ff,0xff7181a0,0xff020308}
    };
    // Same persisted ids as engine/render.h. Gaps belong to retired scenes.
    static final String[] NAMES={"rift","moth","star","quill","moon","thorn","photo",
        "luna","saturn","jelly","bloom",null,"tide","abyss",null,"eclipse","galaxy",
        null,null,null,"aurora","sakura","manta","eye","peaks","jupiter",
        "whirlpool","nursery","comet","binary","helix","sombrero","pulsar","sun"};
    static final String[] MOTIONS={"split","flap wings","spin","bend feather","rock","unfurl",null,
        "rotate","orbit","swim","open petals",null,"ripples","swirl",null,"move shadow","revolve",
        null,null,null,"drift","fall","glide","blink","move fog"};
    static final String[] GROUPS={"shapes","live scenes","nature","space"};
    static final int[][] GROUP_IDS={{0,1,2,3,4,5},{7,8,9,10,12,13,15,16},{20,21,22,23,24},
        {25,26,27,28,29,30,31,32,33}};
    static final String[] SEASONS={"snow","petals","seeds","leaves"};
    static final int[] RATES={1,5,10,30,60,120,300,600,1200,1800,3600};
    static final String[][] CONTROLS={
        {"arm density","companion","tilt"},{"planets","disk density","tilt"},
        {"dust tail","ion tail","nucleus"},{"separation","orbit tilt","gas stream"},
        {"shell width","core glow","filaments"},{"disk tilt","dust lane","core light"},
        {"axis tilt","beam width","field lines"},{"flares","corona","sunspots"}
    };
    // Ink, glow, background, accent, stars. Zero links a tint to the ink.
    private static final int[][] ORIGINAL={
        {0xfffedea5,0xffa15549,0xff05070f,0,0},
        {0xffc0efff,0xff4169cf,0xff030711,0xffffdb9c,0},
        {0xffffcb98,0xffb85a43,0xff080712,0xffcfeeff,0},
        {0xff83dcff,0xff1183ac,0xff020910,0xffffdfa7,0},
        {0xffadedff,0xff3159e8,0xff080410,0xffff7846,0},
        {0xff7fffe2,0xff009da9,0xff050811,0xffff7d54,0},
        {0xff97afff,0xff684887,0xff060610,0xffffdc99,0},
        {0xffacffff,0xff2479ff,0xff030411,0xffce7cff,0},
        {0xffff7240,0xffde3611,0xff0c0305,0xffffe6a3,0}
    };
    private final int[][] palettes=new int[ORIGINAL.length][];
    final int[][] params=new int[CONTROLS.length][3];
    final int[] tints={0xffffffff,0xffffaaca,0xfff5edbd,0xffff9834};
    int shape=1, scale=94, glow=135, fps=24, speed=70, snow=18, fall=60, detail=2;
    int ink, halo, bg, accent, starColor, moonColor;
    int season, framing, alignX=50, alignY=50, starCount=220, rate=1, lift;
    boolean motion=true, spaceMotion=true, shimmer, invert, stars=true, moons=true, twinkle=true, drift=true;
    String photo="";
    private long anchor;
    private double epoch;
    private long phaseAt;
    private double motionTime,fallTime;

    double phase(long now,boolean particles) {
        double base=particles?fallTime:motionTime;
        double elapsed=now<phaseAt?now:now-phaseAt;
        return base+elapsed*1e-11*(particles?fall:speed);
    }

    void speed(int value,boolean particles) {
        long now=System.nanoTime();
        motionTime=phase(now,false);
        fallTime=phase(now,true);
        phaseAt=now;
        if (particles) fall=value; else speed=value;
    }

    Scene() {
        palettes[0]=new int[]{COLORS[2][0],COLORS[2][1],COLORS[2][2],0,0};
        for (int i=1;i<palettes.length;i++) {
            palettes[i]=ORIGINAL[i].clone();
            java.util.Arrays.fill(params[i-1],100);
        }
        params[1][0]=4;
        palette(palettes[0]);
    }

    int lockLift(int w,int h) {
        if (shape==PHOTO) return 0;
        double pitch=model()?Math.min(w/320.,h/200.):Math.min(w/210.,h/180.);
        double half=(model()?100:90)*pitch*scale*.01;
        return (int)Math.min(h*lift*.01,Math.max(0,h*.49-half));
    }

    boolean model() { return shape>=FIRST_MODEL; }
    boolean isSpace() { return shape>=JUPITER; }
    int group() { return shape==PHOTO?GROUPS.length:isSpace()?3:shape>=20?2:shape>PHOTO?1:0; }
    private int bank() { return model()?shape-JUPITER:0; }
    int[] colors() { return new int[]{ink,halo,bg,accent,starColor,moonColor}; }

    void palette(int[] rgb) {
        ink=rgb[0]; halo=rgb[1]; bg=rgb[2];
        accent=rgb.length>3?rgb[3]:0;
        starColor=rgb.length>4?rgb[4]:0;
        if (rgb.length!=5) moonColor=rgb.length>5?rgb[5]:0;
    }

    void original() {
        palette(ORIGINAL[shape-JUPITER]);
        if (shape==JUPITER) moonColor=0;
    }

    void select(int id) {
        if (id==JUPITER && shape!=id && rate>1) restartOrbit();
        int old=bank();
        shape=id;
        if (bank()!=old) {
            palettes[old]=new int[]{ink,halo,bg,accent,starColor};
            palette(palettes[bank()]);
        }
    }

    double utc(long now,long wallMillis) {
        if (rate==1 || anchor==0 || now<anchor) return wallMillis*.001;
        return epoch+(now-anchor)*1e-9*rate;
    }

    double frameUtc(long now,long wallMillis) {
        if (rate==1 || shimmer || !(snow>0 || (stars && (twinkle || drift)))) return utc(now,wallMillis);
        int fps=Math.min(30,1+rate/20);
        if (anchor==0 || now<anchor) return wallMillis*.001;
        return epoch+Math.floor((now-anchor)*1e-9*fps)*rate/fps;
    }

    void resetClocks() {
        motionTime=fallTime=0;
        phaseAt=0;
        restartOrbit();
    }

    void setRate(int value,long now,long wallMillis) {
        epoch=utc(now,wallMillis);
        anchor=now;
        rate=value;
    }

    void restartOrbit() {
        epoch=System.currentTimeMillis()*.001;
        anchor=System.nanoTime();
    }

    private static String hex(int color) {
        return Integer.toHexString(color|0xff000000).substring(2);
    }

    // Desktop scene protocol. The render loop supplies actual motion phases
    // and UTC separately so changing the rate does not jump to a new pose.
    String encode() {
        String line=shape+" 0 "+scale+" "+(season==0?0:season+1)+" "+(shimmer?1:0)+" "+snow+" "+
            fall+" "+fps+" "+hex(bg)+" "+(detail+1)+" "+hex(ink)+" "+hex(halo)+" "+hex(tints[season])+
            " "+glow+" "+(invert?1:0)+" "+((model()?spaceMotion:motion)?1:0)+" "+speed;
        if (shape==PHOTO) return line+" "+(framing+1)+" "+alignX+" "+alignY;
        if (!isSpace()) return line;
        int tint=model()?accent:moonColor;
        line+=" "+((twinkle?2:0)+(drift?4:0))+" "+(moons?1:0)+" "+(stars?starCount:0)+" "+
            hex(tint==0?ink:tint)+" "+hex(starColor==0?ink:starColor);
        if (model()) for (int v:params[shape-FIRST_MODEL]) line+=" "+v;
        else if (rate>1) line+=" "+rate+" 0 0";
        return line;
    }

    String pack() {
        // Keep the 1.1 prefix, including the retired breathing slot.
        StringBuilder out=new StringBuilder(shape+","+scale+","+glow+","+fps+","+speed+","+snow+","+fall+","+
            detail+","+ink+","+halo+","+bg+","+tints[0]+","+motion+",false,"+shimmer+","+invert+","+photo);
        out.append(",2,").append(season).append(',').append(framing).append(',').append(alignX).append(',').append(alignY)
            .append(',').append(starCount).append(',').append(rate).append(',').append(anchor).append(',').append(epoch)
            .append(',').append(lift).append(',').append(spaceMotion).append(',').append(stars).append(',').append(moons)
            .append(',').append(twinkle).append(',').append(drift).append(',').append(moonColor);
        for (int i=1;i<tints.length;i++) out.append(',').append(tints[i]);
        for (int[] row:params) for (int v:row) out.append(',').append(v);
        for (int i=0;i<palettes.length;i++) {
            int[] p=bank()==i?colors():palettes[i];
            for (int j=0;j<5;j++) out.append(',').append(p[j]);
        }
        return out.append(',').append(phaseAt).append(',').append(motionTime).append(',').append(fallTime).toString();
    }

    private static final class Fields {
        final String[] fields;
        int i;
        Fields(String raw) { fields=raw.split(",",-1); }
        String next() { return fields[i++]; }
        boolean flag() { return Boolean.parseBoolean(next()); }
        int number() { return Integer.parseInt(next()); }
        int range(int low,int high) {
            int v=number();
            if (v<low || v>high) throw new IllegalArgumentException();
            return v;
        }
    }

    static Scene unpack(String raw) {
        Scene s=new Scene();
        if (raw==null) return s;
        Fields f=new Fields(raw);
        try {
            s.shape=f.range(0,NAMES.length-1);
            if (NAMES[s.shape]==null) s.shape=7;
            s.scale=f.range(25,200); s.glow=f.range(0,200); s.fps=f.range(5,120);
            s.speed=f.range(1,200); s.snow=f.range(0,240); s.fall=f.range(1,200); s.detail=f.range(0,3);
            s.ink=f.number(); s.halo=f.number(); s.bg=f.number(); s.tints[0]=f.number();
            s.motion=f.flag(); f.next(); s.shimmer=f.flag(); s.invert=f.flag();
            s.photo=f.next();
            if ((s.shape==PHOTO || !s.photo.isEmpty()) && !s.photo.matches("[0-9a-f-]{36}")) return new Scene();
            if (f.i==f.fields.length) return s;
            if (!f.next().equals("2")) return new Scene();
            s.season=f.range(0,3); s.framing=f.range(0,2); s.alignX=f.range(0,100); s.alignY=f.range(0,100);
            s.starCount=f.range(1,600); s.rate=f.range(1,3600);
            if (java.util.Arrays.binarySearch(RATES,s.rate)<0) return new Scene();
            s.anchor=Long.parseLong(f.next()); s.epoch=Double.parseDouble(f.next());
            if (!Double.isFinite(s.epoch) || s.epoch<0 || s.epoch>1e14) return new Scene();
            s.lift=f.range(0,35); s.spaceMotion=f.flag(); s.stars=f.flag(); s.moons=f.flag();
            s.twinkle=f.flag(); s.drift=f.flag(); s.moonColor=f.number();
            for (int i=1;i<s.tints.length;i++) s.tints[i]=f.number();
            for (int i=0;i<s.params.length;i++) for (int j=0;j<3;j++)
                s.params[i][j]=(i==1 && j==0)?f.range(1,4):f.range(0,200);
            for (int[] row:s.palettes) for (int j=0;j<row.length;j++) row[j]=f.number();
            s.phaseAt=Long.parseLong(f.next());
            s.motionTime=Double.parseDouble(f.next()); s.fallTime=Double.parseDouble(f.next());
            if (!(s.motionTime>=0 && s.motionTime<1e10 && s.fallTime>=0 && s.fallTime<1e10)) return new Scene();
            s.palette(s.palettes[s.bank()]);
            return f.i==f.fields.length?s:new Scene();
        } catch (IllegalArgumentException | IndexOutOfBoundsException error) {
            return new Scene();
        }
    }
}
