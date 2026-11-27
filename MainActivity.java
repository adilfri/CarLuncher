package com.carlauncher;

import android.Manifest;
import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.location.Location;
import android.location.LocationListener;
import android.location.LocationManager;
import android.media.AudioManager;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.view.KeyEvent;
import android.view.View;
import android.widget.Toast;

public class MainActivity extends Activity implements LocationListener {

    // Nom de paquet de l'appli radio de l'autoradio (laisser vide = ouvre la liste des applis)
    static final String RADIO_PACKAGE = "";

    static final int A_PREV = 0, A_PLAY = 1, A_NEXT = 2, A_APPS = 3,
            A_NAV = 4, A_RADIO = 5, A_MUSIC = 6, A_SETTINGS = 7;

    private DashView dash;
    private LocationManager lm;

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        dash = new DashView(this);
        setContentView(dash);
        if (Build.VERSION.SDK_INT >= 23
                && checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION)
                != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[]{Manifest.permission.ACCESS_FINE_LOCATION}, 1);
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        getWindow().getDecorView().setSystemUiVisibility(
                View.SYSTEM_UI_FLAG_LAYOUT_STABLE
                        | View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
                        | View.SYSTEM_UI_FLAG_FULLSCREEN
                        | View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY);
        startGps();
    }

    @Override
    protected void onPause() {
        super.onPause();
        try {
            if (lm != null) lm.removeUpdates(this);
        } catch (Exception ignored) {
        }
    }

    @Override
    public void onRequestPermissionsResult(int code, String[] perms, int[] res) {
        super.onRequestPermissionsResult(code, perms, res);
        startGps();
    }

    private void startGps() {
        try {
            if (Build.VERSION.SDK_INT >= 23
                    && checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION)
                    != PackageManager.PERMISSION_GRANTED) {
                return;
            }
            lm = (LocationManager) getSystemService(Context.LOCATION_SERVICE);
            lm.removeUpdates(this);
            lm.requestLocationUpdates(LocationManager.GPS_PROVIDER, 1000, 0, this);
        } catch (Exception ignored) {
        }
    }

    // Le bouton retour ne fait rien : on reste sur l'accueil
    @Override
    public void onBackPressed() {
    }

    // ---- GPS ----
    @Override
    public void onLocationChanged(Location l) {
        float kmh = l.hasSpeed() ? l.getSpeed() * 3.6f : 0f;
        if (kmh < 2f) kmh = 0f;
        dash.setSpeed(kmh);
    }

    @Override public void onStatusChanged(String p, int s, Bundle e) { }
    @Override public void onProviderEnabled(String p) { }
    @Override public void onProviderDisabled(String p) { }

    // ---- Actions des boutons ----
    public void onDashAction(int action) {
        switch (action) {
            case A_PREV:
                sendMedia(KeyEvent.KEYCODE_MEDIA_PREVIOUS);
                break;
            case A_PLAY:
                sendMedia(KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE);
                break;
            case A_NEXT:
                sendMedia(KeyEvent.KEYCODE_MEDIA_NEXT);
                break;
            case A_APPS:
                launch(new Intent(this, AppsActivity.class));
                break;
            case A_NAV:
                launch(Intent.makeMainSelectorActivity(Intent.ACTION_MAIN, Intent.CATEGORY_APP_MAPS));
                break;
            case A_RADIO:
                if (RADIO_PACKAGE.length() > 0) {
                    Intent i = getPackageManager().getLaunchIntentForPackage(RADIO_PACKAGE);
                    if (i != null) {
                        launch(i);
                        break;
                    }
                }
                launch(new Intent(this, AppsActivity.class));
                break;
            case A_MUSIC:
                launch(Intent.makeMainSelectorActivity(Intent.ACTION_MAIN, Intent.CATEGORY_APP_MUSIC));
                break;
            case A_SETTINGS:
                launch(new Intent(Settings.ACTION_SETTINGS));
                break;
        }
    }

    private void sendMedia(int code) {
        AudioManager am = (AudioManager) getSystemService(Context.AUDIO_SERVICE);
        am.dispatchMediaKeyEvent(new KeyEvent(KeyEvent.ACTION_DOWN, code));
        am.dispatchMediaKeyEvent(new KeyEvent(KeyEvent.ACTION_UP, code));
    }

    private void launch(Intent i) {
        try {
            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            startActivity(i);
        } catch (Exception e) {
            Toast.makeText(this, "Application introuvable", Toast.LENGTH_SHORT).show();
        }
    }
}
