package com.rohan.greetingwidget;

import android.Manifest;
import android.app.PendingIntent;
import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProvider;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.location.Location;
import android.location.LocationManager;
import android.widget.RemoteViews;

import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.Calendar;
import java.util.List;
import java.util.Locale;

public class GreetingWidgetProvider extends AppWidgetProvider {

    public static final String ACTION_REFRESH = "com.rohan.greetingwidget.ACTION_REFRESH";

    @Override
    public void onReceive(Context context, Intent intent) {
        super.onReceive(context, intent);
        if (ACTION_REFRESH.equals(intent.getAction())) {
            AppWidgetManager manager = AppWidgetManager.getInstance(context);
            ComponentName cn = new ComponentName(context, GreetingWidgetProvider.class);
            int[] ids = manager.getAppWidgetIds(cn);
            if (ids != null && ids.length > 0) {
                onUpdate(context, manager, ids);
            }
        }
    }

    @Override
    public void onUpdate(Context context, AppWidgetManager appWidgetManager, int[] appWidgetIds) {
        final PendingResult pendingResult = goAsync();
        final Context appContext = context.getApplicationContext();

        new Thread(() -> {
            try {
                String greeting = getGreeting();
                String weatherLine = fetchWeatherLine(appContext);

                for (int widgetId : appWidgetIds) {
                    RemoteViews views = new RemoteViews(appContext.getPackageName(), R.layout.widget_greeting);
                    views.setTextViewText(R.id.tv_hello, "Hello Rohan,");
                    views.setTextViewText(R.id.tv_greeting, greeting);
                    views.setTextViewText(R.id.tv_weather, weatherLine);

                    Intent refreshIntent = new Intent(appContext, GreetingWidgetProvider.class);
                    refreshIntent.setAction(ACTION_REFRESH);
                    PendingIntent pi = PendingIntent.getBroadcast(
                            appContext,
                            0,
                            refreshIntent,
                            PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE
                    );
                    views.setOnClickPendingIntent(R.id.widget_root, pi);

                    appWidgetManager.updateAppWidget(widgetId, views);
                }
            } finally {
                pendingResult.finish();
            }
        }).start();
    }

    private String getGreeting() {
        int hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY);
        if (hour < 12) return "Good Morning";
        if (hour < 17) return "Good Afternoon";
        return "Good Evening";
    }

    private String fetchWeatherLine(Context context) {
        if (context.checkSelfPermission(Manifest.permission.ACCESS_COARSE_LOCATION)
                != PackageManager.PERMISSION_GRANTED) {
            return "The weather today is unavailable (open app to allow location)";
        }

        Location loc = getBestLastKnownLocation(context);
        if (loc == null) {
            return "The weather today is unavailable (no location yet)";
        }

        HttpURLConnection conn = null;
        try {
            String urlStr = String.format(
                    Locale.US,
                    "https://api.open-meteo.com/v1/forecast?latitude=%.4f&longitude=%.4f&current=temperature_2m,weather_code",
                    loc.getLatitude(),
                    loc.getLongitude()
            );
            conn = (HttpURLConnection) new URL(urlStr).openConnection();
            conn.setConnectTimeout(7000);
            conn.setReadTimeout(7000);
            conn.setRequestMethod("GET");

            int code = conn.getResponseCode();
            if (code != 200) {
                return "The weather today is unavailable";
            }

            BufferedReader reader = new BufferedReader(new InputStreamReader(conn.getInputStream()));
            StringBuilder sb = new StringBuilder();
            String line;
            while ((line = reader.readLine()) != null) {
                sb.append(line);
            }
            reader.close();

            JSONObject json = new JSONObject(sb.toString());
            JSONObject current = json.getJSONObject("current");
            long temp = Math.round(current.getDouble("temperature_2m"));
            int weatherCode = current.getInt("weather_code");

            return "The weather today is " + mapWeatherCode(weatherCode) + ", " + temp + "°C";
        } catch (Exception e) {
            return "The weather today is unavailable";
        } finally {
            if (conn != null) conn.disconnect();
        }
    }

    private Location getBestLastKnownLocation(Context context) {
        try {
            LocationManager lm = (LocationManager) context.getSystemService(Context.LOCATION_SERVICE);
            if (lm == null) return null;
            List<String> providers = lm.getProviders(true);
            Location best = null;
            for (String p : providers) {
                Location l = lm.getLastKnownLocation(p);
                if (l == null) continue;
                if (best == null || l.getAccuracy() < best.getAccuracy()) {
                    best = l;
                }
            }
            return best;
        } catch (SecurityException e) {
            return null;
        }
    }

    private String mapWeatherCode(int code) {
        if (code == 0) return "clear";
        if (code <= 3) return "partly cloudy";
        if (code <= 48) return "foggy";
        if (code <= 57) return "drizzling";
        if (code <= 67) return "rainy";
        if (code <= 77) return "snowy";
        if (code <= 82) return "showers";
        if (code <= 86) return "snow showers";
        if (code <= 99) return "stormy";
        return "calm";
    }
}
