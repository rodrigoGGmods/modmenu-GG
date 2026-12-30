package com.android.support;

import android.annotation.SuppressLint;
import android.app.Activity;
import android.app.AlertDialog;
import android.content.Context;
import android.content.DialogInterface;
import android.content.Intent;
import android.net.Uri;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;
import android.view.Window;
import android.view.WindowManager;
import android.widget.Toast;

public class DialogHelper {

    /** Dark dialog, so it looks the same regardless of the game's theme */
    public static AlertDialog.Builder builder(Context context) {
        return new AlertDialog.Builder(context, android.R.style.Theme_Material_Dialog_Alert);
    }

    /**
     * Shows a dialog from an Activity or from a Service.
     * A Service has no window token, so its dialogs must be overlay windows, otherwise the app crashes.
     *
     * @return false if the system refused to show it
     */
    public static boolean show(Context context, AlertDialog dialog) {
        Window window = dialog.getWindow();
        if (window != null && !(context instanceof Activity)) {
            window.setType(Build.VERSION.SDK_INT >= Build.VERSION_CODES.O
                    ? WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
                    : WindowManager.LayoutParams.TYPE_PHONE);
        }
        try {
            dialog.show();
            return true;
        } catch (RuntimeException e) { //BadTokenException, SecurityException...
            Log.e(Menu.TAG, "Could not show dialog", e);
            return false;
        }
    }

    //Called from Jni.cpp
    public static void showDialogWithLink(final Context context, String title, String message, String LinkBtnTitle, String CloseBtnTitle, int sec, final String url) {
        AlertDialog.Builder builder = builder(context)
                .setTitle(title)
                .setMessage(message)
                .setNegativeButton(CloseBtnTitle, null);

        if (url != null) {
            builder.setPositiveButton(LinkBtnTitle, new DialogInterface.OnClickListener() {
                @Override
                public void onClick(DialogInterface dialog, int which) {
                    openUrlSafely(context, url);
                }
            });
        }

        AlertDialog dialog = builder.create();
        if (show(context, dialog) && sec > 0) startCountdown(dialog, CloseBtnTitle, sec);
    }

    private static void startCountdown(final AlertDialog dialog, final String CloseBtnTitle, final int seconds) {
        final Handler handler = new Handler(Looper.getMainLooper());
        handler.post(new Runnable() {
            int remainingTime = seconds;

            @SuppressLint("SetTextI18n")
            @Override
            public void run() {
                if (!dialog.isShowing()) return;
                if (remainingTime > 0) {
                    dialog.getButton(AlertDialog.BUTTON_NEGATIVE)
                            .setText(CloseBtnTitle + " (" + remainingTime + ")");
                    remainingTime--;
                    handler.postDelayed(this, 1000);
                } else {
                    try {
                        dialog.dismiss();
                    } catch (IllegalArgumentException ignored) { //Its activity is already gone
                    }
                }
            }
        });
    }

    public static void openUrlSafely(Context context, String url) {
        if (url == null || url.trim().isEmpty()) return;
        if (!url.contains("://")) url = "https://" + url;

        try {
            //Don't use resolveActivity here. Since Android 11 it returns null for apps not declared in <queries>
            context.startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(url))
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
        } catch (RuntimeException e) {
            Log.e(Menu.TAG, "Could not open " + url, e);
            Toast.makeText(context, Lang.t("Could not open the link"), Toast.LENGTH_SHORT).show();
        }
    }
}
