package ru.openru.search;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.SharedPreferences;
import android.util.Log;

/** Keeps the last crash so the user can copy it and send it to the developer. */
final class CrashReport {
    static void install(Context context) {
        SharedPreferences prefs = context.getApplicationContext()
                .getSharedPreferences("crash", Context.MODE_PRIVATE);
        Thread.UncaughtExceptionHandler previous = Thread.getDefaultUncaughtExceptionHandler();
        if (previous instanceof Handler) return;
        Thread.setDefaultUncaughtExceptionHandler(new Handler(prefs, previous));
    }

    static void showLast(Activity activity) {
        SharedPreferences prefs = activity.getApplicationContext()
                .getSharedPreferences("crash", Context.MODE_PRIVATE);
        String report = prefs.getString("last", null);
        if (report == null) return;
        prefs.edit().remove("last").apply();
        new AlertDialog.Builder(activity)
                .setTitle("Приложение вылетело")
                .setMessage(report)
                .setPositiveButton("Копировать", (d, i) -> activity
                        .getSystemService(ClipboardManager.class)
                        .setPrimaryClip(ClipData.newPlainText("crash", report)))
                .setNegativeButton("Закрыть", null)
                .show();
    }

    private static final class Handler implements Thread.UncaughtExceptionHandler {
        private final SharedPreferences prefs;
        private final Thread.UncaughtExceptionHandler previous;

        Handler(SharedPreferences prefs, Thread.UncaughtExceptionHandler previous) {
            this.prefs = prefs;
            this.previous = previous;
        }

        @Override
        public void uncaughtException(Thread thread, Throwable error) {
            String trace = Log.getStackTraceString(error);
            prefs.edit().putString("last", trace.substring(0, Math.min(3000, trace.length())))
                    .commit();
            if (previous != null) previous.uncaughtException(thread, error);
        }
    }
}
