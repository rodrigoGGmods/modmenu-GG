package com.android.support;

import android.app.ActivityManager;
import android.app.Service;
import android.content.Intent;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import android.view.View;

public class Launcher extends Service {

    private Menu menu;
    private final Handler handler = new Handler(Looper.getMainLooper());

    //Hides the menu while the game is not on the screen
    private final Runnable visibilityCheck = new Runnable() {
        @Override
        public void run() {
            menu.setVisibility(isInGame() ? View.VISIBLE : View.INVISIBLE);
            handler.postDelayed(this, 1000);
        }
    };

    //When this Class is called the code in this function will be executed
    @Override
    public void onCreate() {
        super.onCreate();

        menu = new Menu(this);
        menu.SetWindowManagerWindowService();
        menu.ShowMenu();
        handler.post(visibilityCheck);
    }

    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }

    static boolean isInGame() {
        ActivityManager.RunningAppProcessInfo info = new ActivityManager.RunningAppProcessInfo();
        ActivityManager.getMyMemoryState(info);
        return info.importance == ActivityManager.RunningAppProcessInfo.IMPORTANCE_FOREGROUND;
    }

    //Destroy our View
    @Override
    public void onDestroy() {
        handler.removeCallbacks(visibilityCheck);
        menu.onDestroy();
        super.onDestroy();
    }

    //Same as above so it wont crash in the background and therefore use alot of Battery life
    @Override
    public void onTaskRemoved(Intent intent) {
        super.onTaskRemoved(intent);
        stopSelf();
    }

    //Override our Start Command so the Service doesnt try to recreate itself when the App is closed
    @Override
    public int onStartCommand(Intent intent, int i, int i2) {
        return Service.START_NOT_STICKY;
    }
}
