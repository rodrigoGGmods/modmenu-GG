package com.android.support;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.provider.Settings;
import android.util.Log;
import android.widget.Toast;

public class Main {

    private static final long PERMISSION_TIMEOUT_MS = 5 * 60 * 1000;
    private static boolean waitingPermission;

    //Load lib
    static {
        // When you change the lib name, change also on Android.mk file
        // Both must have same name
        System.loadLibrary("MyLibName");
    }

    //Starts the menu, or opens the permission screen if the permission is missing
    private static native void CheckOverlayPermission(Context context);

    public static void StartWithoutPermission(Context context) {
        CrashHandler.init(context);
        if (context instanceof Activity) {
            //Check if context is an Activity.
            Menu menu = new Menu(context);
            menu.SetWindowManagerActivity();
            menu.ShowMenu();
        } else {
            Toast.makeText(context, "Failed to launch the mod menu\n", Toast.LENGTH_LONG).show();
        }
    }

    public static void Start(Context context) {
        CrashHandler.init(context);
        CheckOverlayPermission(context);
        if (!canDrawOverlays(context)) waitForPermission(context.getApplicationContext());
    }

    private static boolean canDrawOverlays(Context context) {
        return Build.VERSION.SDK_INT < Build.VERSION_CODES.M || Settings.canDrawOverlays(context);
    }

    //Opens the menu as soon as the user grants the permission and returns, so the game doesn't need to be restarted
    private static void waitForPermission(final Context context) {
        if (waitingPermission) return;
        waitingPermission = true;
        final long deadline = SystemClock.elapsedRealtime() + PERMISSION_TIMEOUT_MS;
        final Handler handler = new Handler(Looper.getMainLooper());
        handler.postDelayed(new Runnable() {
            @Override
            public void run() {
                //Services can only be started while the app is on the screen
                if (canDrawOverlays(context) && Launcher.isInGame()) {
                    waitingPermission = false;
                    try {
                        context.startService(new Intent(context, Launcher.class));
                    } catch (IllegalStateException e) {
                        Log.e(Menu.TAG, "Could not start the menu", e);
                    }
                } else if (SystemClock.elapsedRealtime() < deadline) {
                    handler.postDelayed(this, 1000);
                } else {
                    waitingPermission = false;
                }
            }
        }, 1000);
    }
}
