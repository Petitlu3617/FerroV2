package com.jappstudio.ferro;

import android.content.Intent;
import android.content.pm.ServiceInfo;
import android.media.AudioFormat;
import android.media.AudioTrack;
import android.media.MediaPlayer;
import android.os.Handler;
import android.os.Looper;
import android.os.VibrationEffect;
import android.os.Vibrator;
import android.util.Log;
import androidx.core.app.ServiceCompat;
import org.json.JSONArray;
import org.json.JSONException;

/**
 * Bips du Tabata et des WOD. La page calcule toute la suite des sons au lancement, ce service la joue
 * à l'heure, même téléphone verrouillé. Un son = [heure, fréquence, durée en s, volume, vibration...].
 */
public class SeanceService extends BaseService {

    static volatile String active = ""; // « tabata » ou « wod » : un arrêt ne concerne que la séance qui l'a lancée
    private static final String CANAL = "seance";
    private static final int SR = 44100;

    private final Handler h = new Handler(Looper.getMainLooper());
    private JSONArray sons = new JSONArray();
    private String finale = "";
    private long finaleA;
    private MediaPlayer lecteur;
    private int dernier;

    @Override
    public void onCreate() {
        super.onCreate();
        preparer(CANAL, "Tabata et WOD");
    }

    @Override
    public int onStartCommand(Intent i, int flags, int startId) {
        nettoyer();
        dernier = startId;
        if (i == null || STOP.equals(i.getAction())) {
            finir();
            return START_NOT_STICKY;
        }
        long fin = i.getLongExtra("fin", 0);
        String titre = i.getStringExtra("titre");
        ServiceCompat.startForeground(this, 2,
            notification(CANAL, titre).setWhen(fin).setChronometerCountDown(true).build(),
            ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK);
        try {
            sons = new JSONArray(i.getStringExtra("sons"));
        } catch (JSONException | NullPointerException e) {
            Log.e("FerroSeance", "suite illisible", e);
            finir();
            return START_NOT_STICKY;
        }
        finale = String.valueOf(i.getStringExtra("finale"));
        finaleA = fin;
        veille.acquire(Math.max(0, fin - System.currentTimeMillis()) + 20000);
        suivant(0);
        return START_NOT_STICKY;
    }

    private void suivant(int n) {
        long now = System.currentTimeMillis();
        while (n < sons.length() && heure(n) < now - 700) n++; // trop tard : on passe
        if (n >= sons.length()) {
            h.postDelayed(this::terminer, Math.max(0, finaleA - now));
            return;
        }
        final int k = n;
        h.postDelayed(() -> {
            jouer(k);
            suivant(k + 1);
        }, Math.max(0, heure(k) - now));
    }

    private long heure(int n) {
        JSONArray s = sons.optJSONArray(n);
        return s == null ? 0 : s.optLong(0);
    }

    private void jouer(int n) {
        JSONArray s = sons.optJSONArray(n);
        if (s == null) return;
        double d = Math.min(2, s.optDouble(2, .3));
        if (s.length() > 4) {
            long[] motif = new long[s.length() - 3];
            for (int k = 4; k < s.length(); k++) motif[k - 3] = s.optLong(k);
            vibrer(motif);
        }
        h.removeCallbacks(rendre);
        baisserMusique();
        try {
            AudioTrack t = son(s.optDouble(1, 880), d, s.optDouble(3, .25));
            t.play();
            Log.i("FerroSeance", "bip " + s.optInt(1) + " retard=" + (System.currentTimeMillis() - s.optLong(0)));
            h.postDelayed(t::release, (long) (d * 1000) + 400);
        } catch (RuntimeException e) {
            Log.e("FerroSeance", "son impossible", e);
        }
        // 3, 2, 1 : la musique reste basse jusqu'au dernier bip de la série
        long prochain = n + 1 < sons.length() ? heure(n + 1) : finaleA;
        if (prochain - System.currentTimeMillis() > 1500) h.postDelayed(rendre, (long) (d * 1000) + 150);
    }

    private final Runnable rendre = this::rendreSon;

    /** Même bip que la page web : onde carrée qui s'éteint progressivement. */
    private static AudioTrack son(double f, double d, double v) {
        int n = (int) (SR * (d + .05));
        short[] b = new short[n];
        for (int k = 0; k < n; k++) {
            double t = (double) k / SR;
            double g = t < .01 ? 1e-4 * Math.pow(v / 1e-4, t / .01) : t < d ? v * Math.pow(1e-4 / v, (t - .01) / (d - .01)) : 0;
            b[k] = (short) ((((t * f) % 1) < .5 ? g : -g) * 32767);
        }
        AudioTrack a = new AudioTrack.Builder()
            .setAudioAttributes(SONS)
            .setAudioFormat(new AudioFormat.Builder()
                .setEncoding(AudioFormat.ENCODING_PCM_16BIT).setSampleRate(SR).setChannelMask(AudioFormat.CHANNEL_OUT_MONO).build())
            .setTransferMode(AudioTrack.MODE_STATIC)
            .setBufferSizeInBytes(n * 2)
            .build();
        a.write(b, 0, n);
        return a;
    }

    private void terminer() {
        if (finale.isEmpty()) {
            h.postDelayed(this::finir, 900);
            return;
        }
        vibrer(0, 400, 150, 400, 150, 800);
        h.removeCallbacks(rendre);
        baisserMusique();
        h.postDelayed(this::finir, 7000);
        try {
            lecteur = MediaPlayer.create(this, ReposService.sonnerie(finale), SONS, am.generateAudioSessionId());
            lecteur.setOnCompletionListener(m -> finir());
            lecteur.start();
            Log.i("FerroSeance", "finale lecture=" + lecteur.isPlaying());
        } catch (RuntimeException e) {
            Log.e("FerroSeance", "son impossible", e);
        }
    }

    private void vibrer(long... motif) {
        try {
            getSystemService(Vibrator.class).vibrate(VibrationEffect.createWaveform(motif, -1));
        } catch (RuntimeException ignore) {}
    }

    private void finir() {
        nettoyer();
        active = "";
        stopForeground(STOP_FOREGROUND_REMOVE);
        stopSelf(dernier);
    }

    private void nettoyer() {
        h.removeCallbacksAndMessages(null);
        if (lecteur != null) lecteur.release();
        lecteur = null;
        rendreSon();
        if (veille.isHeld()) veille.release();
    }

    @Override
    public void onDestroy() {
        nettoyer();
        super.onDestroy();
    }
}
