package dev.dr6m6.asciispacemini;

import android.app.*;
import android.content.*;
import android.content.res.ColorStateList;
import android.graphics.*;
import android.graphics.drawable.*;
import android.net.Uri;
import android.os.Bundle;
import android.text.*;
import android.view.*;
import android.widget.*;
import java.io.*;
import java.util.*;
import java.util.concurrent.*;
import java.util.function.*;

public final class Studio extends Activity implements SurfaceHolder.Callback {
    private static final int TEXT=Color.WHITE, MUTED=0xffaaaab0, LINE=0xff555559,
        PANEL=0xff1b1c1c, DARK=Color.BLACK, MATCH=-1, WRAP=-2;
    private static final int IMAGE=0, MOTION=1, MODEL=2, FRAMING=3, SEASONS=4, PALETTES=5;
    private static final String[] TABS={"image","motion","scene","framing","seasons","palettes"};
    private final ExecutorService io=Executors.newSingleThreadExecutor();
    private Scene scene;
    private SharedPreferences prefs;
    private RenderLoop loop;
    private SurfaceView preview;
    private LinearLayout header,toolbar,gallery,controls,footer,stage;
    private ScrollView scroll,sources;
    private TextView apply,title;
    private boolean running,full,inspect;
    private Uri pending;
    private static boolean cleaned;
    private int tab,group,margin,particles=44;
    private float density;

    // Match glyph even on OxygenOS, where "monospace" can be proportional.
    private static Typeface mono() {
        for (String file:new String[]{"/system/fonts/DroidSansMono.ttf","/system/fonts/RobotoMono-Regular.ttf"}) {
            try {
                if (new File(file).canRead()) return Typeface.createFromFile(file);
            } catch (RuntimeException ignored) {}
        }
        return Typeface.MONOSPACE;
    }
    private static final Typeface MONO=mono();

    private int dp(int value) { return Math.round(value*density); }

    private LinearLayout box(boolean horizontal) {
        LinearLayout l=new LinearLayout(this);
        l.setOrientation(horizontal?LinearLayout.HORIZONTAL:LinearLayout.VERTICAL);
        l.setGravity(Gravity.CENTER_VERTICAL);
        return l;
    }

    private void add(LinearLayout parent,View child,int w,int h,float weight,int gap) {
        LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(w>0?dp(w):w,h>0?dp(h):h,weight);
        if (parent.getOrientation()==LinearLayout.HORIZONTAL) lp.leftMargin=dp(gap);
        else lp.topMargin=dp(gap);
        parent.addView(child,lp);
    }

    private TextView label(String name,int size,int color) {
        TextView t=new TextView(this);
        t.setText(name);
        t.setTypeface(MONO);
        t.setTextSize(size);
        t.setTextColor(color);
        t.setGravity(Gravity.CENTER_VERTICAL);
        return t;
    }

    private GradientDrawable shape(int color,int radius,int border) {
        GradientDrawable d=new GradientDrawable();
        d.setCornerRadius(dp(radius));
        d.setColor(color);
        if (border!=0) d.setStroke(dp(1),border);
        return d;
    }

    private void action(View view,int bg,int border,Runnable callback) {
        view.setBackground(new RippleDrawable(ColorStateList.valueOf(0x44888888),
            shape(bg,6,border),shape(TEXT,6,0)));
        view.setOnClickListener(v->callback.run());
        view.setFocusable(true);
    }

    private void fitText(TextView view,int min,int max) {
        view.setMaxLines(1);
        view.setEllipsize(TextUtils.TruncateAt.END);
        // Honour the user's font scale up to the space available in the row.
        int preferred=Math.round(android.util.TypedValue.applyDimension(
            android.util.TypedValue.COMPLEX_UNIT_SP,max,getResources().getDisplayMetrics()));
        view.setAutoSizeTextTypeUniformWithConfiguration(dp(min),Math.max(dp(min)+1,preferred),1,
            android.util.TypedValue.COMPLEX_UNIT_PX);
    }

    private TextView button(String name,boolean primary,Runnable callback) {
        TextView t=label(name,13,primary?DARK:TEXT);
        t.setGravity(Gravity.CENTER);
        t.setPadding(dp(6),0,dp(6),0);
        action(t,primary?TEXT:Color.TRANSPARENT,primary?0:LINE,callback);
        return t;
    }

    private TextView option(String name,boolean selected,Runnable callback) {
        TextView t=button(name,selected,callback);
        t.setSelected(selected);
        t.setPadding(dp(2),0,dp(2),0);
        fitText(t,10,13);
        return t;
    }

    private void divider(LinearLayout parent,int gap) {
        View line=new View(this);
        line.setBackgroundColor(0xff303033);
        add(parent,line,MATCH,1,0,gap);
    }

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        density=getResources().getDisplayMetrics().density;
        prefs=RenderLoop.preferences(this);
        scene=Scene.unpack(prefs.getString("draft",prefs.getString("active",null)));
        group=scene.group();
        tab=defaultTab();
        if (state!=null) {
            tab=state.getInt("tab");
            group=state.getInt("group");
            inspect=state.getBoolean("inspect");
            particles=state.getInt("particles",44);
        }
        loop=new RenderLoop(this);

        int width=getResources().getConfiguration().screenWidthDp;
        int height=getResources().getConfiguration().screenHeightDp;
        boolean wide=width>=640 || (width>=520 && width>height);
        boolean split=wide && height>=500;
        boolean shortScreen=height<560;
        margin=width<360?12:18;
        LinearLayout root=box(false);
        header=box(false);
        header.setPadding(dp(margin),dp(shortScreen?4:14),dp(margin),0);
        LinearLayout top=box(true);
        add(header,top,MATCH,WRAP,0,0);
        LinearLayout heading=box(false);
        TextView brand=label("asciispace  /  mini",13,MUTED);
        fitText(brand,10,13);
        add(heading,brand,MATCH,19,0,0);
        title=label("",27,TEXT);
        title.setPaintFlags(title.getPaintFlags()|Paint.FAKE_BOLD_TEXT_FLAG);
        fitText(title,16,27);
        add(heading,title,MATCH,34,0,0);
        add(top,heading,0,WRAP,1,0);
        TextView library=button("templates",false,()->library(false));
        fitText(library,11,14);
        add(top,library,104,44,0,8);
        divider(header,shortScreen?4:12);
        add(root,header,MATCH,WRAP,0,0);

        LinearLayout body=box(wide);
        add(root,body,MATCH,0,1,0);
        LinearLayout left=box(false);
        add(body,left,wide?0:MATCH,wide?MATCH:0,wide?1:.43f,0);
        stage=box(false);
        preview=new SurfaceView(this);
        preview.setContentDescription("open full-screen preview");
        preview.getHolder().setFormat(PixelFormat.RGBA_8888);
        preview.getHolder().addCallback(this);
        preview.setOnClickListener(v->fullscreen(!full));
        add(stage,preview,MATCH,MATCH,0,0);
        add(left,stage,MATCH,0,1,0);
        framePreview();
        toolbar=box(true);
        toolbar.setPadding(dp(margin),0,dp(margin),0);
        add(left,toolbar,MATCH,42,0,8);

        // A tablet can show the complete source column next to the inspector.
        // On shorter screens keep the preview stationary while controls scroll.
        gallery=box(false);
        controls=box(false);
        LinearLayout content=box(false);
        content.setGravity(Gravity.TOP);
        if (split) {
            sources=new ScrollView(this);
            sources.setScrollBarStyle(View.SCROLLBARS_OUTSIDE_OVERLAY);
            sources.setPadding(dp(margin),0,dp(margin),0);
            sources.addView(gallery,new ScrollView.LayoutParams(MATCH,WRAP));
            add(left,sources,MATCH,0,1,8);
        } else {
            add(content,gallery,MATCH,WRAP,0,0);
            divider(content,14);
        }
        add(content,controls,MATCH,WRAP,0,split?0:14);
        scroll=new ScrollView(this);
        scroll.setScrollBarStyle(View.SCROLLBARS_OUTSIDE_OVERLAY);
        scroll.setPadding(wide?0:dp(margin),0,dp(margin),0);
        scroll.addView(content,new ScrollView.LayoutParams(MATCH,WRAP));
        add(body,scroll,wide?0:MATCH,wide?MATCH:0,wide?1.12f:.57f,wide?4:10);

        footer=box(false);
        footer.setPadding(dp(margin),0,dp(margin),dp(shortScreen?6:12));
        divider(footer,shortScreen?6:10);
        apply=button("set wallpaper",true,this::install);
        apply.setTextSize(15);
        apply.setPaintFlags(apply.getPaintFlags()|Paint.FAKE_BOLD_TEXT_FLAG);
        add(footer,apply,MATCH,shortScreen?44:50,0,shortScreen?6:10);
        add(root,footer,MATCH,WRAP,0,0);
        setContentView(root);
        rebuild();
        if (state!=null && state.getBoolean("full")) fullscreen(true);
        if (!cleaned) {
            cleaned=true;
            io.execute(this::prunePhotos);
        }
        if (state!=null && state.containsKey("pending")) importPhoto(state.getParcelable("pending"));
    }

    private void framePreview() {
        int pad=full?0:dp(margin);
        stage.setPadding(pad,full?0:dp(10),pad,0);
    }

    // Run once at startup, before imports. Files shared with a template or
    // the active wallpaper outlive subsequent edits to the draft.
    private void prunePhotos() {
        File[] files=getFilesDir().listFiles();
        if (files==null) return;
        Set<String> used=new HashSet<>();
        for (Object value:prefs.getAll().values())
            if (value instanceof String) used.add(Scene.unpack((String)value).photo);
        for (File file:files) {
            String name=file.getName();
            if (name.matches("[0-9a-f-]{36}") && !used.contains(name) && !file.delete())
                android.util.Log.w("asciispace","could not remove unused brightness map");
        }
    }

    private void fullscreen(boolean value) {
        full=value;
        for (View v:new View[]{header,toolbar,footer,scroll,sources}) {
            if (v!=null) v.setVisibility(full?View.GONE:View.VISIBLE);
        }
        framePreview();
        preview.setContentDescription(full?"back to editor":"open full-screen preview");
        getWindow().getDecorView().setSystemUiVisibility(full ?
            View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY|View.SYSTEM_UI_FLAG_HIDE_NAVIGATION|View.SYSTEM_UI_FLAG_FULLSCREEN : 0);
    }

    @Override public void onBackPressed() {
        if (full) fullscreen(false); else super.onBackPressed();
    }

    private int defaultTab() {
        return scene.shape==Scene.PHOTO?FRAMING:scene.isSpace()?MODEL:IMAGE;
    }

    private void updateToolbar() {
        toolbar.removeAllViews();
        boolean photo=scene.shape==Scene.PHOTO;
        TextView pick=label(photo?"replace photo":"choose photo",14,TEXT);
        pick.setGravity(Gravity.CENTER);
        fitText(pick,10,14);
        action(pick,PANEL,0,this::pick);
        add(toolbar,pick,0,MATCH,3.2f,0);
        for (int i=0;i<2;i++) {
            boolean crop=i==1;
            add(toolbar,option(crop?"100%":"fit",inspect==crop,()->{
                inspect=crop; updateToolbar(); refresh();
            }),0,MATCH,crop?1.15f:1,6);
        }
        ImageView expand=new ImageView(this);
        expand.setImageResource(R.drawable.expand);
        expand.setPadding(dp(10),dp(10),dp(10),dp(10));
        expand.setContentDescription("open full-screen preview");
        action(expand,0,LINE,()->fullscreen(true));
        add(toolbar,expand,44,MATCH,0,6);
    }

    private void galleryHeading(String name,int gap) {
        TextView heading=label(name,12,MUTED);
        heading.setAccessibilityHeading(true);
        add(gallery,heading,MATCH,WRAP,0,gap);
    }

    private void categories() {
        galleryHeading("categories",0);
        String[] names=scene.photo.isEmpty()?Scene.GROUPS:new String[]{"shapes","live","space","nature","photo"};
        LinearLayout tabs=box(true);
        add(gallery,tabs,MATCH,42,0,0);
        for (int i=0;i<names.length;i++) {
            int index=i;
            boolean selected=i==group;
            LinearLayout tab=box(false);
            TextView name=label(names[i],13,selected?TEXT:MUTED);
            name.setGravity(Gravity.CENTER);
            name.setPadding(dp(5),0,dp(5),0);
            fitText(name,10,13);
            if (selected) name.setPaintFlags(name.getPaintFlags()|Paint.FAKE_BOLD_TEXT_FLAG);
            add(tab,name,MATCH,0,1,0);
            View line=new View(this);
            line.setBackgroundColor(selected?TEXT:0xff303033);
            add(tab,line,MATCH,selected?2:1,0,0);
            tab.setSelected(selected);
            action(tab,0,0,()->{
                group=index;
                if (group==Scene.GROUPS.length) select(Scene.PHOTO);
                else rebuild();
            });
            add(tabs,tab,0,MATCH,names[i].length()>9?1.6f:1,0);
        }
    }

    private void rebuild() {
        title.setText(Scene.NAMES[scene.shape]);
        updateToolbar();
        gallery.removeAllViews();
        categories();
        if (group<Scene.GROUPS.length) {
            galleryHeading("scenes",12);
            int[] ids=Scene.GROUP_IDS[group];
            int columns=ids.length==8?4:3;
            for (int i=0;i<ids.length;i+=columns) {
                int start=i;
                String[] labels=new String[Math.min(columns,ids.length-start)];
                int selected=-1;
                for (int j=0;j<labels.length;j++) {
                    int id=ids[start+j];
                    labels[j]=Scene.NAMES[id];
                    if (scene.shape==id) selected=j;
                }
                row(gallery,labels,selected,j->select(ids[start+j]));
            }
        }
        if (sources!=null) quickTemplates();
        settings();
    }

    private void select(int id) {
        scene.select(id);
        if (scene.isSpace() || id==Scene.PHOTO || tab==MODEL || tab==FRAMING) tab=defaultTab();
        changed(); rebuild();
        scroll.scrollTo(0,0);
    }

    private void row(LinearLayout parent,String[] labels,int selected,IntConsumer change) {
        LinearLayout row=box(true);
        add(parent,row,MATCH,40,0,6);
        for (int i=0;i<labels.length;i++) {
            int index=i;
            TextView t=option(labels[i],i==selected,()->change.accept(index));
            add(row,t,0,MATCH,1,i==0?0:5);
        }
    }

    private void choices(String[] names,int selected,IntConsumer change) {
        row(controls,names,selected,v->{ change.accept(v); changed(); settings(); });
    }

    private void settings() {
        controls.removeAllViews();
        LinearLayout tabs=box(true);
        add(controls,tabs,MATCH,42,0,0);
        for (int i=0;i<TABS.length;i++) {
            if ((i==MODEL && !scene.isSpace()) || (i==FRAMING && scene.shape!=Scene.PHOTO)) continue;
            int index=i;
            TextView t=option(TABS[i],i==tab,()->{
                tab=index; settings();
                scroll.post(()->scroll.smoothScrollTo(0,controls.getTop()));
            });
            add(tabs,t,0,MATCH,TABS[i].length()+1,i==0?0:5);
        }
        switch (tab) {
            case IMAGE:
                color("text",scene.ink,v->scene.ink=v);
                color("glow",scene.halo,v->scene.halo=v);
                color("background",scene.bg,v->scene.bg=v);
                divider(controls,8);
                slider("glow level",scene.glow,0,200,"%",v->scene.glow=v);
                if (scene.shape==Scene.PHOTO) {
                    add(controls,button("framing · "+scene.scale+"%",false,()->{ tab=FRAMING; settings(); }),MATCH,42,0,6);
                    toggle("invert image",scene.invert,v->scene.invert=v);
                } else scale();
                add(controls,label("detail",13,MUTED),MATCH,WRAP,0,8);
                choices(new String[]{"coarse","classic","fine","ultra"},scene.detail,v->scene.detail=v);
                if (scene.isSpace()) add(controls,button("original colors",false,()->{
                    scene.original(); changed(); settings();
                }),MATCH,44,0,12);
                break;
            case MODEL: modelControls(); break;
            case FRAMING:
                choices(new String[]{"fit","crop","stretch"},scene.framing,v->{ scene.framing=v; scene.scale=100; });
                scale();
                divider(controls,6);
                slider("horizontal",scene.alignX,0,100,"%",v->scene.alignX=v);
                slider("vertical",scene.alignY,0,100,"%",v->scene.alignY=v);
                add(controls,button("center image",false,()->{
                    scene.alignX=scene.alignY=50; changed(); settings();
                }),MATCH,44,0,6);
                break;
            case MOTION: motionControls(); break;
            case SEASONS:
                Switch enabled=toggle("falling particles",scene.snow>0,v->{
                    if (v==(scene.snow>0)) return;
                    if (!v) particles=scene.snow;
                    scene.snow=v?particles:0;
                    settings();
                });
                slider("amount",scene.snow,0,240,"",v->{
                    scene.snow=v;
                    if (v>0) particles=v;
                    enabled.setChecked(v>0);
                });
                slider("fall speed",scene.fall,1,200,"%",v->scene.speed(v,true));
                choices(Scene.SEASONS,scene.season,v->scene.season=v);
                color(Scene.SEASONS[scene.season]+" color",scene.tints[scene.season],v->scene.tints[scene.season]=v);
                break;
            case PALETTES: paletteControls(); break;
        }
    }

    private void scale() {
        slider("scale",scene.scale,25,200,"%",v->scene.scale=v);
    }

    private void modelControls() {
        if (scene.model()) {
            int model=scene.shape-Scene.FIRST_MODEL;
            for (int j=0;j<3;j++) {
                int k=j;
                boolean planets=model==1 && j==0;
                slider(Scene.CONTROLS[model][k],scene.params[model][k],planets?1:0,planets?4:200,
                    planets?"":"%",v->scene.params[model][k]=v);
            }
            linkedColor("accent",scene.accent,v->scene.accent=v);
        } else {
            toggle("moons and shadows",scene.moons,v->{ scene.moons=v; settings(); });
            if (scene.moons) linkedColor("moon color",scene.moonColor,v->scene.moonColor=v);
        }
        divider(controls,8);
        toggle("stars",scene.stars,v->{ scene.stars=v; settings(); });
        if (scene.stars) {
            slider("amount",scene.starCount,1,600,"",v->scene.starCount=v);
            linkedColor("star color",scene.starColor,v->scene.starColor=v);
        }
    }

    private void motionControls() {
        if (scene.model()) toggle("animate scene",scene.spaceMotion,v->scene.spaceMotion=v);
        else if (scene.shape==Scene.JUPITER) {
            String[] rates=new String[Scene.RATES.length];
            for (int i=0;i<rates.length;i++) rates[i]=Scene.RATES[i]+"×";
            add(controls,button("orbit speed   "+scene.rate+"×",false,()->
                new AlertDialog.Builder(this,R.style.Dialog).setTitle("orbit speed")
                .setItems(rates,(d,i)->{
                    scene.setRate(Scene.RATES[i],System.nanoTime(),System.currentTimeMillis());
                    changed(); settings();
                }).show()),MATCH,46,0,8);
        } else if (scene.shape!=Scene.PHOTO)
            toggle(Scene.MOTIONS[scene.shape],scene.motion,v->scene.motion=v);
        toggle("shimmer",scene.shimmer,v->scene.shimmer=v);
        if (scene.isSpace() && scene.stars) {
            toggle("star twinkle",scene.twinkle,v->scene.twinkle=v);
            toggle("star drift",scene.drift,v->scene.drift=v);
        }
        slider(scene.shape==Scene.JUPITER?"fx speed":"speed",scene.speed,1,200,"%",v->scene.speed(v,false));
        divider(controls,4);
        slider("frame limit",scene.fps,5,120," fps",v->scene.fps=v);
        if (scene.shape!=Scene.PHOTO) slider("lock lift",scene.lift,0,35,"%",v->scene.lift=v);
    }

    private void slider(String name,int value,int min,int max,String suffix,IntConsumer change) {
        LinearLayout row=box(true);
        add(controls,row,MATCH,WRAP,0,2);
        add(row,label(name,14,TEXT),104,WRAP,0,0);
        SeekBar bar=new SeekBar(this);
        add(row,bar,0,48,1,0);
        TextView amount=label(value+suffix,13,TEXT);
        amount.setGravity(Gravity.END|Gravity.CENTER_VERTICAL);
        amount.setMinWidth(dp(56));
        add(row,amount,WRAP,WRAP,0,0);
        bar.setContentDescription(name);
        bar.setMin(min); bar.setMax(max); bar.setProgress(value);
        bar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            public void onProgressChanged(SeekBar b,int v,boolean user) {
                if (user) { amount.setText(v+suffix); change.accept(v); changed(); }
            }
            public void onStartTrackingTouch(SeekBar b) {}
            public void onStopTrackingTouch(SeekBar b) {}
        });
    }

    private Switch toggle(String name,boolean value,Consumer<Boolean> setter) {
        Switch sw=new Switch(this);
        sw.setText(name); sw.setTextSize(14); sw.setTextColor(TEXT); sw.setChecked(value);
        sw.setTypeface(MONO);
        sw.setOnCheckedChangeListener((v,checked)->{ setter.accept(checked); changed(); });
        add(controls,sw,MATCH,48,0,0);
        return sw;
    }

    private List<String> paletteKeys() {
        List<String> keys=new ArrayList<>();
        for (String name:Scene.PALETTES) if (!prefs.getBoolean("hidden:"+name,false)) keys.add("default:"+name);
        for (String key:new TreeSet<>(prefs.getAll().keySet())) if (key.startsWith("palette:")) keys.add(key);
        String favorite=prefs.getString("favorite","");
        if (keys.remove(favorite)) keys.add(0,favorite);
        return keys;
    }

    private int[] paletteFor(String key) {
        if (key.startsWith("default:")) return Scene.COLORS[Arrays.asList(Scene.PALETTES).indexOf(key.substring(8))];
        return Scene.unpack(prefs.getString(key,null)).colors();
    }

    private void paletteControls() {
        add(controls,button("my palettes",false,()->library(true)),MATCH,44,0,10);
        List<String> keys=paletteKeys();
        for (String key:keys) {
            int[] p=paletteFor(key);
            boolean match=Arrays.equals(Arrays.copyOf(p,6),scene.colors());
            String name=key.substring(8);
            TextView t=button((key.equals(prefs.getString("favorite",""))?"★ ":"")+name,match,()->{
                scene.palette(p); changed(); settings();
            });
            t.setSelected(match); t.setMaxLines(2); t.setEllipsize(TextUtils.TruncateAt.END);
            add(controls,t,MATCH,44,0,6);
        }
    }

    private void linkedColor(String name,int value,IntConsumer setter) {
        color(name,value==0?scene.ink:value,setter);
        if (value!=0) add(controls,button("follow text color",false,()->{
            setter.accept(0); changed(); settings();
        }),MATCH,42,0,4);
    }

    private void color(String name,int rgb,IntConsumer change) {
        LinearLayout row=box(true);
        View swatch=new View(this);
        swatch.setBackground(shape(rgb,5,0xff808080));
        add(row,swatch,23,23,0,0);
        add(row,label(name,14,TEXT),0,WRAP,1,12);
        add(row,label(String.format(Locale.ROOT,"#%06x",rgb&0xffffff),13,MUTED),WRAP,WRAP,0,4);
        add(row,label("›",20,TEXT),WRAP,WRAP,0,12);
        action(row,0,0,()->editColor(name,rgb,change));
        add(controls,row,MATCH,48,0,2);
    }

    private void editColor(String title,int current,IntConsumer change) {
        LinearLayout content=box(false);
        content.setPadding(dp(24),dp(12),dp(24),0);
        EditText hex=new EditText(this);
        hex.setSingleLine(true);
        hex.setHint("#rrggbb");
        hex.setText(String.format(Locale.ROOT,"#%06x",current&0xffffff));
        hex.setSelectAllOnFocus(true);
        add(content,hex,MATCH,WRAP,0,0);
        View swatch=new View(this);
        swatch.setBackground(shape(current,10,0));
        add(content,swatch,MATCH,44,0,10);
        SeekBar[] bars=new SeekBar[3];
        for (int i=0;i<3;i++) {
            int shift=16-i*8;
            SeekBar bar=bars[i]=new SeekBar(this);
            String channel=new String[]{"red","green","blue"}[i];
            bar.setContentDescription(channel);
            bar.setMax(255);
            bar.setProgress(current>>shift&255);
            bar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
                public void onStartTrackingTouch(SeekBar b) {}
                public void onStopTrackingTouch(SeekBar b) {}
                public void onProgressChanged(SeekBar b,int v,boolean user) {
                    if (user) hex.setText(String.format(Locale.ROOT,"#%02x%02x%02x",
                        bars[0].getProgress(),bars[1].getProgress(),bars[2].getProgress()));
                }
            });
            LinearLayout row=box(true);
            add(row,label(channel.substring(0,1),15,TEXT),22,MATCH,0,0);
            add(row,bar,0,MATCH,1,0);
            add(content,row,MATCH,52,0,0);
        }
        hex.addTextChangedListener(new TextWatcher() {
            public void beforeTextChanged(CharSequence t,int a,int b,int c) {}
            public void onTextChanged(CharSequence t,int a,int b,int c) {}
            public void afterTextChanged(Editable value) {
                String text=value.toString();
                if (!text.matches("#?[0-9a-fA-F]{6}")) return;
                int rgb=Color.parseColor("#"+text.replace("#",""));
                for (int i=0;i<3;i++) bars[i].setProgress(rgb>>(16-i*8)&255);
                swatch.setBackground(shape(rgb,10,0));
            }
        });
        AlertDialog dialog=new AlertDialog.Builder(this,R.style.Dialog).setTitle(title).setView(content)
            .setNegativeButton("cancel",null).setPositiveButton("done",null).show();
        dialog.getButton(-1).setOnClickListener(v->{
            String text=hex.getText().toString();
            if (!text.matches("#?[0-9a-fA-F]{6}")) { hex.setError("enter six hex digits"); return; }
            change.accept(Color.parseColor("#"+text.replace("#","")));
            changed(); rebuild(); dialog.dismiss();
        });
    }

    private void loadTemplate(String key) {
        scene=Scene.unpack(prefs.getString(key,null));
        scene.resetClocks();
        presentScene();
    }

    private void presentScene() {
        group=scene.group();
        tab=defaultTab();
        changed(); rebuild();
        scroll.scrollTo(0,0);
        if (sources!=null) sources.scrollTo(0,0);
    }

    private void quickTemplates() {
        LinearLayout row=box(true);
        for (String key:new TreeSet<>(prefs.getAll().keySet())) if (key.startsWith("template:")) {
            TextView t=button(key.substring(9),false,()->loadTemplate(key));
            t.setMaxLines(1); t.setEllipsize(TextUtils.TruncateAt.END);
            add(row,t,0,MATCH,1,row.getChildCount()==0?0:6);
            if (row.getChildCount()==3) break;
        }
        if (row.getChildCount()>0) {
            add(gallery,label("quick templates",13,MUTED),MATCH,WRAP,0,12);
            add(gallery,row,MATCH,40,0,6);
        }
    }

    private void library(boolean palette) {
        String prefix=palette?"palette:":"template:";
        LinearLayout list=box(false);
        list.setPadding(dp(18),0,dp(18),dp(12));
        ScrollView container=new ScrollView(this);
        container.addView(list);
        AlertDialog dialog=new AlertDialog.Builder(this,R.style.Dialog).setTitle(palette?"my palettes":"templates")
            .setView(container).setNegativeButton("close",null).create();
        add(list,button(palette?"+  save palette":"+  save scene",true,()->{
            dialog.dismiss();
            EditText field=new EditText(this);
            field.setHint("name"); field.setSingleLine(true);
            field.setFilters(new InputFilter[]{new InputFilter.LengthFilter(32)});
            AlertDialog save=new AlertDialog.Builder(this,R.style.Dialog).setTitle(palette?"new palette":"new template")
                .setView(field).setPositiveButton("save",null).setNegativeButton("cancel",null).show();
            save.getButton(-1).setOnClickListener(v->{
                String name=field.getText().toString().trim();
                if (name.isEmpty() || prefs.contains(prefix+name)) {
                    field.setError("enter a unique name"); return;
                }
                Scene item=Scene.unpack(scene.pack());
                if (palette) { item=new Scene(); item.palette(scene.colors()); }
                prefs.edit().putString(prefix+name,item.pack()).apply();
                save.dismiss(); rebuild(); library(palette);
            });
        }),MATCH,50,0,12);
        if (!palette) {
            for (int shape:new int[]{1,0,4,Scene.JUPITER}) {
                Scene preset=new Scene();
                preset.shape=shape;
                if (shape==1) preset.palette(Scene.COLORS[0]);
                if (shape==0) { preset.palette(Scene.COLORS[8]); preset.snow=44; preset.shimmer=true; }
                if (shape==4) { preset.palette(Scene.COLORS[5]); preset.snow=0; preset.shimmer=true; }
                if (shape==Scene.JUPITER) {
                    preset.original(); preset.scale=100; preset.glow=100; preset.snow=0;
                    preset.speed=preset.fall=100; preset.detail=1;
                }
                String name=shape==1?"dusk":shape==0?"frost":shape==4?"eclipse":"jupiter";
                add(list,button(name,false,()->{ scene=preset; presentScene(); dialog.dismiss(); }),MATCH,48,0,8);
            }
        }
        List<String> keys=new ArrayList<>();
        if (palette) keys=paletteKeys();
        else for (String key:new TreeSet<>(prefs.getAll().keySet())) if (key.startsWith(prefix)) keys.add(key);
        for (String key:keys) {
            String name=key.substring(prefix.length());
            LinearLayout row=box(true);
            add(row,button(name,false,()->{
                if (palette) { scene.palette(paletteFor(key)); changed(); settings(); }
                else loadTemplate(key);
                dialog.dismiss();
            }),0,50,1,0);
            if (palette) {
                boolean preferred=key.equals(prefs.getString("favorite",""));
                TextView star=button(preferred?"★":"☆",preferred,()->{
                    prefs.edit().putString("favorite",preferred?"":key).apply();
                    scene.palette(paletteFor(key));
                    changed(); rebuild(); dialog.dismiss();
                });
                star.setContentDescription((preferred?"unfavorite ":"favorite ")+name);
                add(row,star,46,50,0,6);
            }
            TextView remove=button("×",false,()->new AlertDialog.Builder(this,R.style.Dialog)
                .setMessage("delete “"+name+"”?").setNegativeButton("cancel",null)
                .setPositiveButton("delete",(d,w)->{
                    SharedPreferences.Editor edit=prefs.edit();
                    if (key.startsWith("default:")) edit.putBoolean("hidden:"+name,true);
                    else edit.remove(key);
                    if (key.equals(prefs.getString("favorite",""))) edit.remove("favorite");
                    edit.apply(); list.removeView(row); rebuild();
                }).show());
            remove.setContentDescription("delete "+name);
            add(row,remove,50,50,0,8);
            add(list,row,MATCH,WRAP,0,8);
        }
        if (palette) add(list,button("restore defaults",false,()->{
            SharedPreferences.Editor edit=prefs.edit();
            for (String name:Scene.PALETTES) edit.remove("hidden:"+name);
            edit.apply(); rebuild(); dialog.dismiss(); library(true);
        }),MATCH,48,0,8);
        dialog.show();
    }

    private void pick() {
        try {
            startActivityForResult(new Intent(Intent.ACTION_OPEN_DOCUMENT).setType("image/*")
                .addCategory(Intent.CATEGORY_OPENABLE),1);
        } catch (ActivityNotFoundException e) { message("no file picker available"); }
    }

    @Override protected void onActivityResult(int request,int result,Intent data) {
        super.onActivityResult(request,result,data);
        if (request!=1 || result!=RESULT_OK || data==null || data.getData()==null) return;
        importPhoto(data.getData());
    }

    private void importPhoto(Uri uri) {
        pending=uri;
        io.execute(()->{
            String id=UUID.randomUUID().toString();
            try {
                Bitmap b=ImageDecoder.decodeBitmap(ImageDecoder.createSource(getContentResolver(),uri),(decoder,info,source)->{
                    decoder.setAllocator(ImageDecoder.ALLOCATOR_SOFTWARE);
                    int w=info.getSize().getWidth(),h=info.getSize().getHeight();
                    double k=Math.min(1.,(double)Photo.LIMIT/Math.max(w,h));
                    decoder.setTargetSize(Math.max(1,(int)(w*k)),Math.max(1,(int)(h*k)));
                });
                Photo p=new Photo(b.getWidth(),b.getHeight());
                int[] line=new int[p.w];
                for (int y=0;y<p.h;y++) {
                    b.getPixels(line,0,p.w,0,y,p.w,1);
                    for (int x=0;x<p.w;x++) {
                        int c=line[x];
                        p.gray[y*p.w+x]=(byte)((77*Color.red(c)+150*Color.green(c)+29*Color.blue(c))*Color.alpha(c)/65280);
                    }
                }
                b.recycle();
                p.save(new File(getFilesDir(),id));
                runOnUiThread(()->{
                    if (isDestroyed() || pending!=uri) return;
                    pending=null;
                    scene.select(Scene.PHOTO); group=scene.group(); scene.scale=100; scene.photo=id; scene.invert=false;
                    scene.framing=0; scene.alignX=scene.alignY=50;
                    presentScene();
                });
            } catch (IOException | RuntimeException e) {
                runOnUiThread(()->{
                    if (pending==uri && !isDestroyed()) { pending=null; message("couldn't open the photo"); }
                });
            }
        });
    }

    private void message(String text) { Toast.makeText(this,text,Toast.LENGTH_SHORT).show(); }

    private void install() {
        pending=null;
        prefs.edit().putString("active",scene.pack()).apply();
        if (SpaceWallpaper.active()) { message("wallpaper updated"); return; }
        Intent intent=new Intent(WallpaperManager.ACTION_CHANGE_LIVE_WALLPAPER)
            .putExtra(WallpaperManager.EXTRA_LIVE_WALLPAPER_COMPONENT,new ComponentName(this,SpaceWallpaper.class));
        try { startActivity(intent); }
        catch (ActivityNotFoundException | SecurityException error) {
            try { startActivity(new Intent(WallpaperManager.ACTION_LIVE_WALLPAPER_CHOOSER)); }
            catch (ActivityNotFoundException | SecurityException missing) {
                message("choose asciispace mini in live wallpaper settings");
            }
        }
    }

    private void changed() {
        pending=null;
        prefs.edit().putString("draft",scene.pack()).apply();
        refresh();
    }
    private void refresh() {
        Point size=new Point();
        if (!full && (inspect || scene.shape==Scene.PHOTO)) getWindowManager().getDefaultDisplay().getRealSize(size);
        loop.update(preview.getHolder(),scene.pack(),running,false,size.x,size.y,inspect);
    }

    @Override public void surfaceCreated(SurfaceHolder holder) { refresh(); }
    @Override public void surfaceChanged(SurfaceHolder holder,int f,int w,int h) { refresh(); }
    @Override public void surfaceDestroyed(SurfaceHolder holder) { loop.update(null,null,false); }
    @Override protected void onSaveInstanceState(Bundle state) {
        super.onSaveInstanceState(state);
        if (pending!=null) state.putParcelable("pending",pending);
        state.putInt("particles",particles);
        state.putInt("group",group); state.putBoolean("inspect",inspect);
        state.putInt("tab",tab); state.putBoolean("full",full);
    }
    @Override protected void onResume() {
        super.onResume();
        running=true;
        apply.setText(SpaceWallpaper.active()?"update wallpaper":"set wallpaper");
        refresh();
    }
    @Override public void onWindowFocusChanged(boolean focused) {
        super.onWindowFocusChanged(focused);
        if (focused && apply!=null)
            apply.setText(SpaceWallpaper.active()?"update wallpaper":"set wallpaper");
    }
    @Override protected void onPause() {
        running=false;
        refresh();
        super.onPause();
    }
    @Override protected void onDestroy() {
        io.shutdownNow();
        loop.close();
        super.onDestroy();
    }
}
