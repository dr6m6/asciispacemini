package dev.dr6m6.asciispacemini;

import android.content.SharedPreferences;
import android.service.wallpaper.WallpaperService;
import android.view.SurfaceHolder;

public final class SpaceWallpaper extends WallpaperService {
    // The studio and all engines run in one process on the main looper.
    // Preview engines must never count as a wallpaper already installed.
    private static int installed;
    static boolean active() { return installed>0; }

    @Override public Engine onCreateEngine() { return new SpaceEngine(); }

    private final class SpaceEngine extends Engine implements SharedPreferences.OnSharedPreferenceChangeListener {
        private final RenderLoop loop=new RenderLoop(SpaceWallpaper.this);
        private final SharedPreferences prefs=getSharedPreferences("space",MODE_PRIVATE);
        private boolean visible;

        @Override public void onCreate(SurfaceHolder holder) {
            super.onCreate(holder);
            holder.setFormat(android.graphics.PixelFormat.RGBA_8888);
            if (!isPreview()) installed++;
            setOffsetNotificationsEnabled(false);
            prefs.registerOnSharedPreferenceChangeListener(this);
        }

        private void refresh() {
            loop.update(getSurfaceHolder(),prefs.getString("active",null),visible);
        }

        @Override public void onSharedPreferenceChanged(SharedPreferences p,String key) {
            if ("active".equals(key)) refresh();
        }

        @Override public void onVisibilityChanged(boolean value) {
            visible=value;
            refresh();
        }

        @Override public void onSurfaceChanged(SurfaceHolder holder,int format,int width,int height) {
            refresh();
        }

        @Override public void onSurfaceRedrawNeeded(SurfaceHolder holder) { refresh(); }

        @Override public void onSurfaceDestroyed(SurfaceHolder holder) {
            loop.update(null,null,false);
            super.onSurfaceDestroyed(holder);
        }

        @Override public void onDestroy() {
            if (!isPreview()) installed--;
            prefs.unregisterOnSharedPreferenceChangeListener(this);
            loop.close();
            super.onDestroy();
        }
    }
}
