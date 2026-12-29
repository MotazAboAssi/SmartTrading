package com.firas.smarttrading;

import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.content.Context;
import android.os.Build;
import androidx.core.app.NotificationCompat;
import androidx.work.Worker;
import androidx.work.WorkerParameters;
import java.util.Locale;

/** Periodic background check. Android WorkManager periodic jobs have a 15-minute minimum interval. */
public class AlertWorker extends Worker {
    public AlertWorker(Context context, WorkerParameters params) { super(context, params); }

    @Override public Result doWork() {
        String coin = getInputData().getString("coin");
        if (coin == null) coin = "bitcoin";
        try {
            MarketQuote quote = MarketApi.fetch(coin);
            String label = coin.toUpperCase(Locale.ROOT);
            if (Math.abs(quote.change24h) >= 5.0) {
                Context c = getApplicationContext();
                NotificationManager nm = (NotificationManager) c.getSystemService(Context.NOTIFICATION_SERVICE);
                if (Build.VERSION.SDK_INT >= 26) nm.createNotificationChannel(new NotificationChannel("market_alerts", "تنبيهات السوق", NotificationManager.IMPORTANCE_DEFAULT));
                String direction = quote.change24h > 0 ? "ارتفاع ملحوظ" : "انخفاض ملحوظ";
                NotificationCompat.Builder b = new NotificationCompat.Builder(c, "market_alerts")
                        .setSmallIcon(android.R.drawable.ic_dialog_info).setContentTitle("تنبيه السوق: " + label)
                        .setContentText(direction + " خلال 24 ساعة: " + String.format(Locale.US, "%.2f%%", quote.change24h))
                        .setPriority(NotificationCompat.PRIORITY_DEFAULT).setAutoCancel(true);
                nm.notify(2001, b.build());
            }
            return Result.success();
        } catch (Exception e) { return Result.retry(); }
    }
}
