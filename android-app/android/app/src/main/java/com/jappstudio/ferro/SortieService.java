package com.jappstudio.ferro;

import android.annotation.SuppressLint;
import android.content.Intent;
import android.content.pm.ServiceInfo;
import android.location.Location;
import android.location.LocationListener;
import android.location.LocationManager;
import android.os.Build;
import android.os.Bundle;
import android.os.Looper;
import android.os.SystemClock;
import android.util.Log;
import androidx.core.app.ServiceCompat;
import java.util.ArrayList;
import java.util.List;

/** GPS d'une sortie : continue téléphone verrouillé et garde les positions jusqu'à ce que la page les lise. */
public class SortieService extends BaseService implements LocationListener {

    static final class Point {
        long n, t;
        double lat, lon, alt;
        boolean aAlt;
        float precision;
    }

    private static final int MAX = 30000; // plus de 8 h à une position par seconde
    private static final List<Point> points = new ArrayList<>();
    private static long numero;
    static volatile boolean actif;
    static volatile Runnable nouveau;
    private static final String CANAL = "sortie";

    private LocationManager lm;
    private int dernier;

    static List<Point> depuis(long n) {
        synchronized (points) {
            int k = points.size();
            while (k > 0 && points.get(k - 1).n > n) k--;
            return new ArrayList<>(points.subList(k, points.size()));
        }
    }

    @Override
    public void onCreate() {
        super.onCreate();
        preparer(CANAL, "Sortie GPS");
        lm = getSystemService(LocationManager.class);
    }

    @SuppressLint({ "MissingPermission", "WakelockTimeout" })
    @Override
    public int onStartCommand(Intent i, int flags, int startId) {
        dernier = startId;
        if (i == null || STOP.equals(i.getAction())) {
            finir();
            return START_NOT_STICKY;
        }
        try {
            ServiceCompat.startForeground(this, 3,
                notification(CANAL, i.getStringExtra("titre")).setWhen(i.getLongExtra("debut", System.currentTimeMillis())).build(),
                ServiceInfo.FOREGROUND_SERVICE_TYPE_LOCATION);
            lm.removeUpdates(this);
            boolean fusion = Build.VERSION.SDK_INT >= 31 && lm.hasProvider(LocationManager.FUSED_PROVIDER);
            String source = lm.isProviderEnabled(LocationManager.GPS_PROVIDER) || !fusion ? LocationManager.GPS_PROVIDER : LocationManager.FUSED_PROVIDER;
            lm.requestLocationUpdates(source, 1000, 0, this, Looper.getMainLooper());
            actif = true;
            veille.acquire();
        } catch (RuntimeException e) {
            Log.e("FerroGPS", "GPS impossible", e);
            finir();
        }
        return START_NOT_STICKY;
    }

    @Override
    public void onLocationChanged(Location l) {
        Point p = new Point();
        p.t = System.currentTimeMillis() - Math.max(0, (SystemClock.elapsedRealtimeNanos() - l.getElapsedRealtimeNanos()) / 1000000);
        p.lat = l.getLatitude();
        p.lon = l.getLongitude();
        p.alt = l.getAltitude();
        p.aAlt = l.hasAltitude();
        p.precision = l.hasAccuracy() ? l.getAccuracy() : 999;
        synchronized (points) {
            p.n = ++numero;
            points.add(p);
            if (points.size() > MAX) points.subList(0, MAX / 10).clear();
        }
        Runnable r = nouveau;
        if (r != null) r.run();
    }

    @Override
    public void onProviderEnabled(String s) {}

    @Override
    public void onProviderDisabled(String s) {}

    @Override
    public void onStatusChanged(String s, int i, Bundle b) {}

    private void finir() {
        actif = false;
        lm.removeUpdates(this);
        if (veille.isHeld()) veille.release();
        synchronized (points) {
            points.clear();
        }
        stopForeground(STOP_FOREGROUND_REMOVE);
        stopSelf(dernier);
    }

    @Override
    public void onDestroy() {
        actif = false;
        lm.removeUpdates(this);
        if (veille.isHeld()) veille.release();
        super.onDestroy();
    }
}
