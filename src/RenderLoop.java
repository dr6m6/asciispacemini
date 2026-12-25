package dev.dr6m6.asciispacemini;

import android.content.Context;
import android.graphics.*;
import android.os.*;
import android.util.Log;
import android.view.SurfaceHolder;
import java.io.*;

// Both the studio and each wallpaper engine own a loop. The UI only submits
// snapshots. A generation change drops unfinished work before surface access.
final class RenderLoop {
    private static byte[] grids;
    static synchronized byte[] assets(Context context) {
        if (grids==null) {
            byte[] data=new byte[Renderer.BYTES];
            try (DataInputStream stream=new DataInputStream(context.getAssets().open("grids"))) {
                stream.readFully(data);
            } catch (IOException e) { throw new IllegalStateException(e); }
            grids=data;
        }
        return grids;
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
    private long previous;
    private double time,fall;

    RenderLoop(Context context) {
        app=context.getApplicationContext();
        thread.start();
        worker=new Handler(thread.getLooper());
    }

    void update(SurfaceHolder holder, String packed, boolean visible) {
        int token=++generation;
        worker.removeCallbacksAndMessages(null);
        if (!visible || holder==null || !holder.getSurface().isValid()) {
            worker.post(()->{ previous=0; renderer=null; bitmap=null; photo=null; photoId=""; });
            return;
        }
        Rect bounds=holder.getSurfaceFrame();
        int width=bounds.width(), height=bounds.height();
        if (width<1 || height<1) return;
        // Bound memory use on high-resolution phones and tablets.
        double factor=minScale(width,height);
        int w=Math.max(1,(int)(width*factor)), h=Math.max(1,(int)(height*factor));
        worker.post(new Runnable() {
            final Scene scene=Scene.unpack(packed);
            @Override public void run() {
                if (token!=generation) return;
                long start=SystemClock.uptimeMillis();
                if (bitmap==null || bitmap.getWidth()!=w || bitmap.getHeight()!=h) {
                    renderer=new Renderer(assets(app),w,h);
                    bitmap=Bitmap.createBitmap(w,h,Bitmap.Config.ARGB_8888);
                    bitmap.setHasAlpha(false);
                }
                if (!scene.photo.equals(photoId)) {
                    photoId=scene.photo;
                    photo=null;
                    if (!photoId.isEmpty()) {
                        try { photo=Photo.read(new File(app.getFilesDir(),photoId)); }
                        catch (IOException e) { Log.e("asciispace","photo unavailable",e); }
                    }
                }
                double elapsed=previous==0 ? 0 : Math.min(.25,(start-previous)/1000.);
                previous=start;
                time+=elapsed*scene.speed*.01;
                fall+=elapsed*scene.fall*.01;
                renderer.draw(scene,photo,time,fall);
                if (token!=generation) return;
                bitmap.setPixels(renderer.pixels,0,w,0,0,w,h);
                Canvas c=null;
                try {
                    c=holder.lockCanvas();
                    if (c!=null) {
                        rect.set(0,0,c.getWidth(),c.getHeight());
                        c.drawBitmap(bitmap,null,rect,paint);
                    }
                } catch (IllegalArgumentException | IllegalStateException error) {
                    Log.w("asciispace","surface changed",error);
                } finally {
                    if (c!=null) holder.unlockCanvasAndPost(c);
                }
                if (token==generation && (scene.animated() || c==null))
                    worker.postAtTime(this,Math.max(start+Math.round(1000f/scene.fps),SystemClock.uptimeMillis()+1));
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
