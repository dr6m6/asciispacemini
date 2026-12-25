package dev.dr6m6.asciispacemini;

import android.content.Context;
import android.content.SharedPreferences;
import android.provider.Settings;
import android.graphics.*;
import android.os.*;
import android.util.Log;
import android.view.SurfaceHolder;
import java.io.*;

// Both the studio and each wallpaper engine own a loop. The UI only submits
// snapshots. A generation change drops unfinished work before surface access.
final class RenderLoop {
    // Monotonic anchors are shared by the draft and wallpaper, but expire
    // on reboot. Rebase once, before either surface reads its first frame.
    static SharedPreferences preferences(Context context) {
        SharedPreferences prefs=context.getSharedPreferences("space",Context.MODE_PRIVATE);
        int boot=Settings.Global.getInt(context.getContentResolver(),Settings.Global.BOOT_COUNT,-1);
        if (prefs.getInt("boot",-1)!=boot) {
            SharedPreferences.Editor edit=prefs.edit().putInt("boot",boot);
            for (String key:new String[]{"draft","active"}) if (prefs.contains(key)) {
                Scene saved=Scene.unpack(prefs.getString(key,null));
                saved.resetClocks();
                edit.putString(key,saved.pack());
            }
            edit.apply();
        }
        return prefs;
    }

    private final Context app;
    private final HandlerThread thread=new HandlerThread("asciispace");
    private final Handler worker;
    private final Paint paint=new Paint(Paint.FILTER_BITMAP_FLAG);
    private final Rect rect=new Rect();
    private volatile int generation;
    private Renderer renderer;
    private Bitmap bitmap;
    private String photoId="";
    private Photo photo;
    private int lastLift;
    private long slideStart;
    private int fromLift;

    RenderLoop(Context context) {
        app=context.getApplicationContext();
        thread.start();
        worker=new Handler(thread.getLooper());
    }

    void update(SurfaceHolder holder, String packed, boolean visible) {
        update(holder,packed,visible,false,0,0,false);
    }

    void update(SurfaceHolder holder,String packed,boolean visible,boolean locked,int screenW,int screenH,boolean inspect) {
        int token=++generation;
        worker.removeCallbacksAndMessages(null);
        if (!visible || holder==null || !holder.getSurface().isValid()) {
            worker.post(()->{ renderer=null; bitmap=null; photo=null; photoId=""; });
            return;
        }
        Rect bounds=holder.getSurfaceFrame();
        int width=bounds.width(), height=bounds.height();
        if (width<1 || height<1) return;
        boolean screen=screenW>0 && screenH>0;
        if (screen) { width=screenW; height=screenH; }
        // Bound memory use on high-resolution phones and tablets.
        double factor=minScale(width,height);
        int w=Math.max(1,(int)(width*factor)), h=Math.max(1,(int)(height*factor));
        worker.post(new Runnable() {
            final Scene scene=Scene.unpack(packed);
            final String source=scene.shape==Scene.PHOTO?scene.photo:"";
            @Override public void run() {
                if (token!=generation) return;
                long start=SystemClock.uptimeMillis();
                if (bitmap==null || bitmap.getWidth()!=w || bitmap.getHeight()!=h) {
                    renderer=new Renderer(w,h);
                    bitmap=Bitmap.createBitmap(w,h,Bitmap.Config.ARGB_8888);
                    bitmap.setHasAlpha(false);
                }
                if (!source.equals(photoId)) {
                    photoId=source;
                    photo=null;
                    if (!photoId.isEmpty()) {
                        try { photo=Photo.read(new File(app.getFilesDir(),photoId)); }
                        catch (IOException e) { Log.e("asciispace","photo unavailable",e); }
                    }
                }
                int lift=locked?scene.lockLift(w,h):0;
                if (lift!=lastLift) {
                    slideStart=start;
                    fromLift=lastLift;
                    lastLift=lift;
                }
                long now=System.nanoTime();
                int fps=renderer.draw(scene,photo,scene.phase(now,false),scene.phase(now,true),
                    scene.frameUtc(now,System.currentTimeMillis()),(start-slideStart)*.001,fromLift,lift);
                if (token!=generation) return;
                bitmap.setPixels(renderer.pixels,0,w,0,0,w,h);
                Canvas c=null;
                try {
                    c=holder.lockCanvas();
                    if (c!=null) {
                        if (screen) {
                            c.drawColor(Color.BLACK);
                            float scale=inspect?1:Math.min((float)c.getWidth()/w,(float)c.getHeight()/h);
                            int dw=Math.round(w*scale),dh=Math.round(h*scale);
                            int x=(c.getWidth()-dw)/2, y=(c.getHeight()-dh)/2;
                            rect.set(x,y,x+dw,y+dh);
                        } else rect.set(0,0,c.getWidth(),c.getHeight());
                        c.drawBitmap(bitmap,null,rect,paint);
                    }
                } catch (IllegalArgumentException | IllegalStateException error) {
                    Log.w("asciispace","surface changed",error);
                } finally {
                    if (c!=null) holder.unlockCanvasAndPost(c);
                }
                if (token==generation && (fps>0 || c==null))
                    worker.postAtTime(this,Math.max(start+Math.round(1000f/(fps==0?scene.fps:fps)),SystemClock.uptimeMillis()+1));
            }
        });
    }

    private static double minScale(int w,int h) {
        return Math.min(1.,Math.min(3000./Math.max(w,h),Math.sqrt(2800000./w/h)));
    }

    void close() {
        generation++;
        thread.quit();
    }
}
