package com.rohan.greetingwidget;

import android.Manifest;
import android.app.Activity;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Bundle;
import android.widget.Button;
import android.widget.TextView;

public class MainActivity extends Activity {

    private static final int REQ_LOCATION = 1001;
    private TextView tvStatus;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        tvStatus = findViewById(R.id.tv_status);
        Button btnPermission = findViewById(R.id.btn_permission);
        Button btnRefresh = findViewById(R.id.btn_refresh);

        btnPermission.setOnClickListener(v -> {
            if (checkSelfPermission(Manifest.permission.ACCESS_COARSE_LOCATION)
                    != PackageManager.PERMISSION_GRANTED) {
                requestPermissions(
                        new String[]{Manifest.permission.ACCESS_COARSE_LOCATION},
                        REQ_LOCATION
                );
            } else {
                refreshWidgets();
                tvStatus.setText("Location allowed! Widget refreshed. Add it from your home screen widgets picker.");
            }
        });

        btnRefresh.setOnClickListener(v -> {
            refreshWidgets();
            tvStatus.setText("Refresh triggered! Check your home screen widget.");
        });

        updateStatusText();
    }

    private void updateStatusText() {
        if (checkSelfPermission(Manifest.permission.ACCESS_COARSE_LOCATION)
                == PackageManager.PERMISSION_GRANTED) {
            tvStatus.setText("Location is allowed. Long-press your home screen -> Widgets -> Rohan Greeting Widget to place it.");
        }
    }

    private void refreshWidgets() {
        Intent intent = new Intent(this, GreetingWidgetProvider.class);
        intent.setAction(GreetingWidgetProvider.ACTION_REFRESH);
        sendBroadcast(intent);
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, String[] permissions, int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == REQ_LOCATION
                && grantResults.length > 0
                && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
            refreshWidgets();
            tvStatus.setText("Location granted and widget refreshed!");
        } else {
            tvStatus.setText("Location denied. You can enable it later in App Settings for live weather.");
        }
    }
}
