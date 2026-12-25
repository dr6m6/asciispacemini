package dev.dr6m6.asciispacemini;

import android.app.KeyguardManager;
import android.content.*;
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
        private final SharedPreferences prefs=RenderLoop.preferences(SpaceWallpaper.this);
        private boolean visible;
        private final KeyguardManager keyguard=getSystemService(KeyguardManager.class);
        private final BroadcastReceiver unlock=new BroadcastReceiver() {
            @Override public void onReceive(Context context,Intent intent) { refresh(); }
        };

        @Override public void onCreate(SurfaceHolder holder) {
            super.onCreate(holder);
            holder.setFormat(android.graphics.PixelFormat.RGBA_8888);
            if (!isPreview()) installed++;
            setOffsetNotificationsEnabled(false);
            registerReceiver(unlock,new IntentFilter(Intent.ACTION_USER_PRESENT));
            prefs.registerOnSharedPreferenceChangeListener(this);
        }

        private void refresh() {
            loop.update(getSurfaceHolder(),prefs.getString("active",null),visible,!isPreview() && keyguard.isKeyguardLocked(),0,0,false);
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
            unregisterReceiver(unlock);
            prefs.unregisterOnSharedPreferenceChangeListener(this);
            loop.close();
            super.onDestroy();
        }
    }
}
