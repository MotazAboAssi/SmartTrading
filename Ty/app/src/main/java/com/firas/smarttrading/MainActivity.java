package com.firas.smarttrading;

import android.Manifest;
import android.app.Activity;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;
import androidx.work.Constraints;
import androidx.work.Data;
import androidx.work.NetworkType;
import androidx.work.PeriodicWorkRequest;
import androidx.work.WorkManager;
import java.util.Locale;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

public class MainActivity extends Activity {
    private final ExecutorService executor = Executors.newSingleThreadExecutor();
    private Spinner coins;
    private TextView status, price, change, volume;
    private String[] ids = {"bitcoin", "ethereum", "solana", "ripple", "dogecoin", "cardano", "chainlink", "litecoin"};
    private String[] names = {"بيتكوين (BTC)", "إيثيريوم (ETH)", "سولانا (SOL)", "ريبل (XRP)", "دوجكوين (DOGE)", "كاردانو (ADA)", "تشين لينك (LINK)", "لايتكوين (LTC)"};

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        if (Build.VERSION.SDK_INT >= 33 && checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED)
            requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS}, 44);
        buildUi();
    }

    private void buildUi() {
        LinearLayout root = new LinearLayout(this); root.setOrientation(LinearLayout.VERTICAL); root.setPadding(28, 36, 28, 24); root.setBackgroundColor(0xFFF5F7F6);
        TextView title = text("التداول الذكي", 28, 0xFF123D34); title.setGravity(Gravity.CENTER); root.addView(title);
        TextView subtitle = text("مراقبة بيانات السوق العالمي", 15, 0xFF52645F); subtitle.setGravity(Gravity.CENTER); root.addView(subtitle);
        coins = new Spinner(this); coins.setAdapter(new ArrayAdapter<>(this, android.R.layout.simple_spinner_dropdown_item, names)); root.addView(coins);
        Button refresh = new Button(this); refresh.setText("تحديث السعر الآن"); root.addView(refresh);
        Button monitor = new Button(this); monitor.setText("تفعيل تنبيهات الخلفية"); root.addView(monitor);
        Button stop = new Button(this); stop.setText("إيقاف تنبيهات الخلفية"); root.addView(stop);
        status = text("اختر العملة ثم حدّث السعر", 15, 0xFF52645F); root.addView(status);
        price = text("السعر: —", 23, 0xFF123D34); root.addView(price);
        change = text("التغير خلال 24 ساعة: —", 18, 0xFF123D34); root.addView(change);
        volume = text("حجم التداول خلال 24 ساعة: —", 15, 0xFF52645F); root.addView(volume);
        TextView disclaimer = text("تنبيه: هذه بيانات ومؤشرات معلوماتية وليست توصية شراء أو بيع. لا توجد ضمانات للربح أو لمنع التصفية.", 13, 0xFF8A4B20); root.addView(disclaimer);
        setContentView(root);
        refresh.setOnClickListener(v -> refreshQuote());
        monitor.setOnClickListener(v -> scheduleMonitoring());
        stop.setOnClickListener(v -> {
            WorkManager.getInstance(this).cancelUniqueWork("market_watch");
            Toast.makeText(this, "تم إيقاف تنبيهات الخلفية", Toast.LENGTH_SHORT).show();
        });
    }

    private TextView text(String s, int size, int color) { TextView t = new TextView(this); t.setText(s); t.setTextSize(size); t.setTextColor(color); t.setPadding(0, 14, 0, 14); return t; }

    private String selectedId() { return ids[Math.max(0, coins.getSelectedItemPosition())]; }

    private void refreshQuote() {
        String coin = selectedId(); status.setText("جارٍ الاتصال بمصدر بيانات السوق العالمي...");
        executor.execute(() -> {
            try {
                MarketQuote q = MarketApi.fetch(coin);
                runOnUiThread(() -> {
                    price.setText(String.format(Locale.US, "السعر: $%,.6f", q.price));
                    change.setText(String.format(Locale.US, "التغير خلال 24 ساعة: %+.2f%%", q.change24h));
                    volume.setText(String.format(Locale.US, "حجم التداول خلال 24 ساعة: $%,.0f", q.volume24h));
                    status.setText("تم التحديث من CoinGecko • بيانات مجمعة من السوق");
                });
            } catch (Exception e) { runOnUiThread(() -> status.setText("فشل جلب السعر: " + e.getMessage())); }
        });
    }

    private void scheduleMonitoring() {
        Constraints constraints = new Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build();
        Data data = new Data.Builder().putString("coin", selectedId()).build();
        PeriodicWorkRequest request = new PeriodicWorkRequest.Builder(AlertWorker.class, 15, TimeUnit.MINUTES)
                .setConstraints(constraints).setInputData(data).build();
        WorkManager.getInstance(this).enqueueUniquePeriodicWork("market_watch", androidx.work.ExistingPeriodicWorkPolicy.UPDATE, request);
        Toast.makeText(this, "تم تفعيل مراقبة " + names[coins.getSelectedItemPosition()] +
                ". الفحص كل 15 دقيقة كحد أدنى وقد يتأخر بسبب قيود أندرويد.", Toast.LENGTH_LONG).show();
    }

    @Override protected void onDestroy() { super.onDestroy(); executor.shutdown(); }
}
