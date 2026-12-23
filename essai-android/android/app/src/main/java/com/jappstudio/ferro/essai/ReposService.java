package com.jappstudio.ferro.essai;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.Context;
import android.content.Intent;
import android.content.pm.ServiceInfo;
import android.media.AudioAttributes;
import android.media.AudioFocusRequest;
import android.media.AudioManager;
import android.media.MediaPlayer;
import android.media.ToneGenerator;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import android.os.PowerManager;
import android.os.SystemClock;
import android.os.VibrationEffect;
import android.os.Vibrator;
import androidx.core.app.NotificationCompat;
import androidx.core.app.ServiceCompat;

/**
 * Minuteur de repos natif. Il continue téléphone verrouillé, ne prend le son qu'au moment de sonner,
 * et demande alors à Android de baisser la musique des autres applis puis de la remonter.
 */
public class ReposService extends Service {

    static final String PREFS = "repos";
    private static final String CANAL = "repos";
    private static final int ID = 1;

    private final Handler h = new Handler(Looper.getMainLooper());
    private PowerManager.WakeLock veille;
    private AudioManager am;
    private AudioFocusRequest focus;
    private MediaPlayer lecteur;
    private ToneGenerator bip;
    private long finPrevue;

    private final AudioAttributes attributs = new AudioAttributes.Builder()
        .setUsage(AudioAttributes.USAGE_MEDIA)
        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
        .build();

    @Override
    public IBinder onBind(Intent i) {
        return null;
    }

    @Override
    public void onCreate() {
        super.onCreate();
        am = getSystemService(AudioManager.class);
        veille = getSystemService(PowerManager.class).newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "ferro:repos");
        veille.setReferenceCounted(false);
        NotificationChannel c = new NotificationChannel(CANAL, "Minuteur de repos", NotificationManager.IMPORTANCE_LOW);
        c.setLockscreenVisibility(Notification.VISIBILITY_PUBLIC);
        getSystemService(NotificationManager.class).createNotificationChannel(c);
    }

    @Override
    public int onStartCommand(Intent i, int flags, int startId) {
        nettoyer();
        long duree = i == null ? 0 : i.getLongExtra("duree", 0);
        ServiceCompat.startForeground(this, ID, notification(duree), ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK);
        if (duree <= 0) {
            stopSelf();
            return START_NOT_STICKY;
        }
        finPrevue = SystemClock.elapsedRealtime() + duree;
        veille.acquire(duree + 15000);
        if (i.getBooleanExtra("bip", true) && duree > 5500) h.postDelayed(this::petitBip, duree - 5000);
        h.postDelayed(this::sonner, duree);
        return START_NOT_STICKY;
    }

    private Notification notification(long duree) {
        PendingIntent ouvrir = PendingIntent.getActivity(this, 0,
            new Intent(this, MainActivity.class).setFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP),
            PendingIntent.FLAG_IMMUTABLE);
        return new NotificationCompat.Builder(this, CANAL)
            .setSmallIcon(R.drawable.ic_repos)
            .setContentTitle("Repos en cours")
            .setContentText("Ferro sonnera à la fin")
            .setWhen(System.currentTimeMillis() + duree)
            .setShowWhen(true)
            .setUsesChronometer(true)
            .setChronometerCountDown(true)
            .setOngoing(true)
            .setSilent(true)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setForegroundServiceBehavior(NotificationCompat.FOREGROUND_SERVICE_IMMEDIATE)
            .setContentIntent(ouvrir)
            .build();
    }

    /** Baisse la musique des autres applis (elle remonte avec rendreSon). */
    private boolean baisserMusique() {
        rendreSon();
        focus = new AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK).setAudioAttributes(attributs).build();
        return am.requestAudioFocus(focus) == AudioManager.AUDIOFOCUS_REQUEST_GRANTED;
    }

    private void rendreSon() {
        if (focus != null) am.abandonAudioFocusRequest(focus);
        focus = null;
    }

    private void petitBip() {
        try {
            baisserMusique();
            bip = new ToneGenerator(AudioManager.STREAM_MUSIC, 90);
            bip.startTone(ToneGenerator.TONE_PROP_BEEP2, 400);
        } catch (RuntimeException ignore) {}
        h.postDelayed(() -> {
            if (bip != null) bip.release();
            bip = null;
            rendreSon();
        }, 700);
    }

    private void sonner() {
        long retard = SystemClock.elapsedRealtime() - finPrevue;
        boolean musique = am.isMusicActive();
        boolean eteint = !getSystemService(PowerManager.class).isInteractive();
        boolean baisse = false;
        String erreur = "";
        try {
            baisse = baisserMusique();
            lecteur = MediaPlayer.create(this, R.raw.sonnerie, attributs, am.generateAudioSessionId());
            lecteur.setOnCompletionListener(m -> stopSelf());
            lecteur.start();
        } catch (RuntimeException e) {
            erreur = String.valueOf(e);
        }
        try {
            getSystemService(Vibrator.class).vibrate(VibrationEffect.createWaveform(new long[] { 0, 400, 150, 400, 150, 800 }, -1));
        } catch (RuntimeException ignore) {}
        getSharedPreferences(PREFS, MODE_PRIVATE).edit()
            .putLong("quand", System.currentTimeMillis())
            .putLong("retard", retard)
            .putBoolean("ecranEteint", eteint)
            .putBoolean("musique", musique)
            .putBoolean("baisse", baisse)
            .putString("erreur", erreur)
            .apply();
        h.postDelayed(this::stopSelf, 6000); // filet de sécurité
    }

    private void nettoyer() {
        h.removeCallbacksAndMessages(null);
        if (lecteur != null) lecteur.release();
        lecteur = null;
        if (bip != null) bip.release();
        bip = null;
        rendreSon();
        if (veille.isHeld()) veille.release();
    }

    @Override
    public void onDestroy() {
        nettoyer();
        super.onDestroy();
    }
}
