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
    private static final int TEXT=Color.WHITE, MUTED=0xffb5b5b5,
        PANEL=0xff1d1d1d, DARK=Color.BLACK, MATCH=-1, WRAP=-2;
    private static final String[] TABS={"scene","color","motion","seasons"};
    private final ExecutorService io=Executors.newSingleThreadExecutor();
    private final Bitmap[] icons=new Bitmap[Scene.NAMES.length];
    private Scene scene;
    private SharedPreferences prefs;
    private RenderLoop loop;
    private SurfaceView preview;
    private ImageView expand;
    private LinearLayout header,editor,tabs,controls,footer;
    private ScrollView scroll;
    private TextView apply,extraAction;
    private boolean running,full;
    private Uri pending;
    private static boolean cleaned;
    private int tab,group;
    private boolean inspect;
    private TextView zoom;
    private float density;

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
            shape(bg,15,border),shape(TEXT,15,0)));
        view.setOnClickListener(v->callback.run());
        view.setFocusable(true);
    }

    private TextView button(String name,boolean primary,Runnable callback) {
        TextView t=label(name,15,primary?DARK:TEXT);
        t.setTypeface(Typeface.create("sans-serif-medium",Typeface.NORMAL));
        t.setGravity(Gravity.CENTER);
        t.setPadding(dp(8),0,dp(8),0);
        action(t,primary?TEXT:PANEL,0,callback);
        return t;
    }

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        density=getResources().getDisplayMetrics().density;
        prefs=RenderLoop.preferences(this);
        scene=Scene.unpack(prefs.getString("draft",prefs.getString("active",null)));
        group=scene.group();
        if (state!=null) {
            tab=state.getInt("tab");
            group=state.getInt("group");
            inspect=state.getBoolean("inspect");
        }
        loop=new RenderLoop(this);

        LinearLayout root=box(false);
        header=box(true);
        header.setPadding(dp(18),0,dp(16),0);
        ImageView mark=new ImageView(this);
        mark.setImageResource(R.drawable.sparkles);
        add(header,mark,26,26,0,0);
        TextView brand=label("",19,TEXT);
        brand.setTypeface(Typeface.MONOSPACE,Typeface.BOLD);
        SpannableString title=new SpannableString("asciispace mini");
        title.setSpan(new android.text.style.RelativeSizeSpan(.69f),10,title.length(),0);
        title.setSpan(new android.text.style.ForegroundColorSpan(MUTED),10,title.length(),0);
        brand.setText(title);
        brand.setMaxLines(1);
        brand.setPadding(0,0,dp(8),0);
        brand.setAutoSizeTextTypeUniformWithConfiguration(11,19,1,android.util.TypedValue.COMPLEX_UNIT_SP);
        add(header,brand,0,MATCH,1,8);
        TextView library=button("templates",false,()->library(false));
        library.setTextSize(14);
        add(header,library,WRAP,40,0,0);
        add(root,header,MATCH,56,0,0);

        boolean wide=getResources().getConfiguration().orientation==android.content.res.Configuration.ORIENTATION_LANDSCAPE;
        LinearLayout body=box(wide);
        add(root,body,MATCH,0,1,0);
        preview=new SurfaceView(this);
        preview.setContentDescription("open full-screen preview");
        preview.getHolder().setFormat(PixelFormat.RGBA_8888);
        preview.getHolder().addCallback(this);
        preview.setOnClickListener(v->fullscreen(!full));
        FrameLayout stage=new FrameLayout(this);
        stage.addView(preview,new FrameLayout.LayoutParams(MATCH,MATCH));
        expand=new ImageView(this);
        expand.setImageResource(R.drawable.expand);
        expand.setPadding(dp(13),dp(13),dp(13),dp(13));
        expand.setBackground(shape(0x99000000,24,0));
        expand.setContentDescription("open full-screen preview");
        expand.setOnClickListener(v->fullscreen(true));
        FrameLayout.LayoutParams corner=new FrameLayout.LayoutParams(dp(48),dp(48),Gravity.BOTTOM|Gravity.END);
        corner.setMargins(0,0,dp(12),dp(8));
        stage.addView(expand,corner);
        zoom=button(inspect?"fit":"100%",false,()->{
            inspect=!inspect; zoom.setText(inspect?"fit":"100%"); refresh();
        });
        zoom.setTextSize(13);
        FrameLayout.LayoutParams left=new FrameLayout.LayoutParams(dp(60),dp(40),Gravity.BOTTOM|Gravity.START);
        left.setMargins(dp(12),0,0,dp(12));
        stage.addView(zoom,left);
        add(body,stage,wide?0:MATCH,wide?MATCH:0,wide?.85f:1f,0);

        editor=box(false);
        editor.setPadding(dp(16),0,dp(16),0);
        tabs=box(true);
        add(editor,tabs,MATCH,44,0,8);
        controls=box(false);
        controls.setGravity(Gravity.TOP);
        scroll=new ScrollView(this);
        scroll.addView(controls,new ScrollView.LayoutParams(MATCH,WRAP));
        add(editor,scroll,MATCH,0,1,6);
        // Both actions stay fully visible even when the controls need scrolling.
        extraAction=button("",false,()->{ if (tab==0) pick(); else library(true); });
        add(editor,extraAction,MATCH,48,0,8);
        add(body,editor,wide?0:MATCH,wide?MATCH:200,wide?1:.55f,0);

        footer=box(true);
        footer.setPadding(dp(16),dp(10),dp(16),dp(14));
        apply=button("set wallpaper",true,this::install);
        apply.setTextSize(16);
        add(footer,apply,0,54,1,0);
        add(root,footer,MATCH,WRAP,0,0);
        setContentView(root);
        rebuild();
        if (state!=null && state.getBoolean("full")) fullscreen(true);
        if (!cleaned) {
            cleaned=true;
            io.execute(this::prunePhotos);
        }
        io.execute(this::thumbnails);
        if (state!=null && state.containsKey("pending")) importPhoto(state.getParcelable("pending"));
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
        for (View v:new View[]{header,editor,footer,expand,zoom}) v.setVisibility(full?View.GONE:View.VISIBLE);
        preview.setContentDescription(full?"back to editor":"open full-screen preview");
        getWindow().getDecorView().setSystemUiVisibility(full ?
            View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY|View.SYSTEM_UI_FLAG_HIDE_NAVIGATION|View.SYSTEM_UI_FLAG_FULLSCREEN : 0);
    }

    @Override public void onBackPressed() {
        if (full) fullscreen(false); else super.onBackPressed();
    }

    private void thumbnails() {
        Renderer r=new Renderer(420,420);
        for (int[] ids:Scene.GROUP_IDS) for (int i:ids) {
            if (isDestroyed()) return;
            Scene s=new Scene();
            s.select(i); s.motion=s.spaceMotion=false; s.snow=0; s.scale=100;
            if (i==Scene.JUPITER) s.original();
            r.draw(s,null,0,0);
            Bitmap raw=Bitmap.createBitmap(r.pixels,420,420,Bitmap.Config.ARGB_8888);
            Bitmap small=Bitmap.createScaledBitmap(raw,150,150,true);
            raw.recycle();
            runOnUiThread(()->{
                icons[i]=small;
                ImageView icon=controls.findViewWithTag(i);
                if (icon!=null) icon.setImageBitmap(small);
            });
        }
    }

    private void rebuild() {
        extraAction.setVisibility(tab<2?View.VISIBLE:View.GONE);
        extraAction.setText(tab==1?"my palettes":scene.shape==Scene.PHOTO?"replace photo":"+  choose photo");
        tabs.removeAllViews();
        controls.removeAllViews();
        scroll.scrollTo(0,0);
        for (int i=0;i<TABS.length;i++) {
            final int index=i;
            TextView t=label(TABS[i],14,i==tab?TEXT:MUTED);
            t.setGravity(Gravity.CENTER);
            t.setSelected(i==tab);
            action(t,i==tab?0xff292929:0,0,()->{ tab=index; rebuild(); });
            add(tabs,t,0,MATCH,1,0);
        }
        switch (tab) {
            case 0: sources(); break;
            case 1: paletteControls(); break;
            case 2:
                if (scene.model()) toggle("animate scene",scene.spaceMotion,v->scene.spaceMotion=v);
                else if (scene.shape==Scene.JUPITER) {
                    String[] rates=new String[Scene.RATES.length];
                    for (int i=0;i<rates.length;i++) rates[i]=Scene.RATES[i]+"×";
                    add(controls,button("orbit speed   "+scene.rate+"×",false,()->
                        new AlertDialog.Builder(this,R.style.Dialog).setTitle("orbit speed")
                        .setItems(rates,(d,i)->{
                            scene.setRate(Scene.RATES[i],System.nanoTime(),System.currentTimeMillis());
                            changed(); rebuild();
                        }).show()),MATCH,46,0,6);
                } else if (scene.shape!=Scene.PHOTO)
                    toggle(Scene.MOTIONS[scene.shape],scene.motion,v->scene.motion=v);
                if (scene.isSpace() && scene.stars) {
                    toggle("star twinkle",scene.twinkle,v->scene.twinkle=v);
                    toggle("star drift",scene.drift,v->scene.drift=v);
                }
                toggle("shimmer",scene.shimmer,v->scene.shimmer=v);
                slider(scene.shape==Scene.JUPITER?"fx speed":"speed",scene.speed,1,200,"%",v->scene.speed(v,false));
                slider("frame limit",scene.fps,5,120," fps",v->scene.fps=v);
                if (scene.shape!=Scene.PHOTO) {
                    slider("lock lift",scene.lift,0,35,"%",v->scene.lift=v);
                    add(controls,label("smaller figures can move higher on the lock screen",13,MUTED),MATCH,WRAP,0,2);
                }
                break;
            case 3:
                choices(Scene.SEASONS,scene.season,v->scene.season=v);
                slider("amount",scene.snow,0,240,"",v->scene.snow=v);
                slider("fall speed",scene.fall,1,200,"%",v->scene.speed(v,true));
                color(controls,Scene.SEASONS[scene.season]+" color",scene.tints[scene.season],v->scene.tints[scene.season]=v);
                break;
        }
    }

    private void choices(String[] names,int selected,IntConsumer change) {
        LinearLayout row=box(true);
        add(controls,row,MATCH,44,0,6);
        for (int i=0;i<names.length;i++) {
            int index=i;
            TextView t=button(names[i],i==selected,()->{
                int y=scroll.getScrollY();
                change.accept(index); changed(); rebuild();
                scroll.post(()->scroll.scrollTo(0,y));
            });
            t.setPadding(dp(2),0,dp(2),0);
            t.setMaxLines(1);
            t.setAutoSizeTextTypeUniformWithConfiguration(10,14,1,android.util.TypedValue.COMPLEX_UNIT_SP);
            t.setSelected(i==selected);
            add(row,t,0,MATCH,1,i==0?0:4);
        }
    }

    private void sceneTiles() {
        int[] ids=Scene.GROUP_IDS[group];
        int columns=ids.length<=6?ids.length:5;
        LinearLayout row=null;
        for (int i=0;i<ids.length;i++) {
            if (i%columns==0) {
                row=box(true);
                row.setWeightSum(columns);
                add(controls,row,MATCH,72,0,5);
            }
            int index=ids[i];
            boolean selected=scene.shape==index;
            LinearLayout tile=box(false);
            tile.setGravity(Gravity.CENTER);
            ImageView image=new ImageView(this);
            image.setTag(index);
            image.setImageBitmap(icons[index]);
            image.setBackground(shape(DARK,9,0));
            image.setClipToOutline(true);
            add(tile,image,40,40,0,0);
            TextView name=label(Scene.NAMES[index],12,selected?TEXT:MUTED);
            name.setGravity(Gravity.CENTER);
            name.setMaxLines(1);
            name.setAutoSizeTextTypeUniformWithConfiguration(9,12,1,android.util.TypedValue.COMPLEX_UNIT_SP);
            add(tile,name,MATCH,18,0,3);
            action(tile,selected?0xff292929:0xff151515,selected?TEXT:0,()->{
                scene.select(index);
                changed(); rebuild();
            });
            tile.setSelected(selected);
            add(row,tile,0,MATCH,1,i%columns==0?0:4);
        }
    }

    private void sources() {
        String[] groups=scene.photo.isEmpty()?Scene.GROUPS:new String[]{"shapes","live","nature","space","photo"};
        choices(groups,group,v->{
            group=v;
            if (v==Scene.GROUPS.length) scene.select(Scene.PHOTO);
        });
        if (group<Scene.GROUPS.length) sceneTiles();
        if (scene.shape==Scene.PHOTO) {
            choices(new String[]{"fit","crop","stretch"},scene.framing,v->{ scene.framing=v; scene.scale=100; });
            slider("horizontal",scene.alignX,0,100,"%",v->scene.alignX=v);
            slider("vertical",scene.alignY,0,100,"%",v->scene.alignY=v);
            add(controls,button("center image",false,()->{
                scene.alignX=scene.alignY=50; changed(); rebuild();
            }),MATCH,44,0,2);
            toggle("invert image",scene.invert,v->scene.invert=v);
        }
        slider("scale",scene.scale,25,200,"%",v->scene.scale=v);
        choices(new String[]{"12×18","6×9","4×6","3×4"},scene.detail,v->scene.detail=v);
        if (scene.model()) {
            int model=scene.shape-Scene.FIRST_MODEL;
            for (int j=0;j<3;j++) {
                int k=j;
                boolean planets=model==1 && j==0;
                slider(Scene.CONTROLS[model][k],scene.params[model][k],planets?1:0,planets?4:200,
                    planets?"":"%",v->scene.params[model][k]=v);
            }
        }
        if (scene.shape==Scene.JUPITER) toggle("moons and shadows",scene.moons,v->scene.moons=v);
        if (scene.isSpace()) {
            toggle("stars",scene.stars,v->scene.stars=v);
            slider("star count",scene.starCount,1,600,"",v->scene.starCount=v);
        }
    }

    private void slider(String name,int value,int min,int max,String suffix,IntConsumer change) {
        LinearLayout row=box(true);
        add(row,label(name,15,TEXT),0,WRAP,1,0);
        TextView amount=label(value+suffix,14,TEXT);
        amount.setTypeface(Typeface.MONOSPACE);
        add(row,amount,WRAP,WRAP,0,0);
        boolean compact=tab==2 || tab==0;
        if (!compact) add(controls,row,MATCH,WRAP,0,8);
        SeekBar bar=new SeekBar(this);
        bar.setContentDescription(name);
        bar.setMin(min); bar.setMax(max); bar.setProgress(value);
        bar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            public void onProgressChanged(SeekBar b,int v,boolean user) {
                if (user) { amount.setText(v+suffix); change.accept(v); changed(); }
            }
            public void onStartTrackingTouch(SeekBar b) {}
            public void onStopTrackingTouch(SeekBar b) {}
        });
        if (compact) {
            row.getChildAt(0).setLayoutParams(new LinearLayout.LayoutParams(dp(102),WRAP));
            row.addView(bar,1,new LinearLayout.LayoutParams(0,dp(48),1));
            amount.setMinWidth(dp(60));
            amount.setGravity(Gravity.END|Gravity.CENTER_VERTICAL);
            add(controls,row,MATCH,WRAP,0,0);
        } else add(controls,bar,MATCH,44,0,0);
    }

    private void toggle(String name,boolean value,Consumer<Boolean> setter) {
        Switch sw=new Switch(this);
        sw.setText(name); sw.setTextSize(15); sw.setTextColor(TEXT); sw.setChecked(value);
        sw.setOnCheckedChangeListener((v,checked)->{ setter.accept(checked); changed(); });
        add(controls,sw,MATCH,46,0,0);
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
        HorizontalScrollView strip=new HorizontalScrollView(this);
        strip.setHorizontalScrollBarEnabled(false);
        LinearLayout row=box(true);
        strip.addView(row);
        int selected=0;
        List<String> keys=paletteKeys();
        for (int i=0;i<keys.size();i++) {
            String key=keys.get(i);
            int[] p=paletteFor(key);
            boolean match=Arrays.equals(Arrays.copyOf(p,6),scene.colors());
            if (match) selected=i;
            TextView t=button((key.equals(prefs.getString("favorite",""))?"★ ":"")+key.substring(8),match,()->{ scene.palette(p); changed(); rebuild(); });
            t.setSelected(match); t.setMaxLines(2); t.setEllipsize(TextUtils.TruncateAt.END);
            add(row,t,90,54,0,i==0?0:7);
        }
        int offset=dp(Math.max(0,selected-1)*97);
        strip.post(()->strip.scrollTo(offset,0));
        if (!keys.isEmpty()) add(controls,strip,MATCH,WRAP,0,8);
        slider("glow",scene.glow,0,200,"%",v->scene.glow=v);
        LinearLayout colors=box(true);
        add(controls,colors,MATCH,52,0,4);
        color(colors,"text",scene.ink,v->scene.ink=v);
        color(colors,"glow",scene.halo,v->scene.halo=v);
        color(colors,"bg",scene.bg,v->scene.bg=v);
        if (scene.isSpace()) {
            boolean model=scene.model();
            int tint=model?scene.accent:scene.moonColor;
            linkedColor(model?"accent":"moon color",tint,v->{ if (model) scene.accent=v; else scene.moonColor=v; });
            linkedColor("star color",scene.starColor,v->scene.starColor=v);
            add(controls,button("original colors",false,()->{
                scene.original(); changed(); rebuild();
            }),MATCH,46,0,8);
        }
    }

    private void linkedColor(String name,int value,IntConsumer setter) {
        LinearLayout row=box(true);
        add(controls,row,MATCH,50,0,8);
        color(row,name,value==0?scene.ink:value,setter);
        TextView link=button("follow text color",value==0,()->{ setter.accept(0); changed(); rebuild(); });
        link.setTextSize(13);
        add(row,link,0,MATCH,1,6);
    }

    private void color(LinearLayout parent,String name,int rgb,IntConsumer change) {
        LinearLayout tile=box(true);
        tile.setGravity(Gravity.CENTER);
        View swatch=new View(this);
        swatch.setBackground(shape(rgb,14,0xff808080));
        add(tile,swatch,22,22,0,0);
        add(tile,label(name,14,TEXT),WRAP,WRAP,0,7);
        action(tile,PANEL,0,()->editColor(name,rgb,change));
        if (parent==controls) add(parent,tile,MATCH,52,0,12);
        else add(parent,tile,0,MATCH,1,parent.getChildCount()==0?0:6);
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
                save.dismiss(); library(palette);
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
                add(list,button(name,false,()->{ scene=preset; group=scene.group(); changed(); rebuild(); dialog.dismiss(); }),MATCH,48,0,8);
            }
        }
        List<String> keys=new ArrayList<>();
        if (palette) keys=paletteKeys();
        else for (String key:new TreeSet<>(prefs.getAll().keySet())) if (key.startsWith(prefix)) keys.add(key);
        for (String key:keys) {
            String name=key.substring(prefix.length());
            LinearLayout row=box(true);
            add(row,button(name,false,()->{
                if (palette) scene.palette(paletteFor(key));
                else {
                    scene=Scene.unpack(prefs.getString(key,null));
                    scene.resetClocks();
                    group=scene.group();
                }
                changed(); rebuild(); dialog.dismiss();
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
                    tab=0; changed(); rebuild();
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
