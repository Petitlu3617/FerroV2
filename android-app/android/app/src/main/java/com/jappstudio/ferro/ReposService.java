package com.jappstudio.ferro;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.Intent;
import android.content.pm.ServiceInfo;
import android.media.AudioAttributes;
import android.media.AudioFocusRequest;
import android.media.AudioManager;
import android.media.MediaPlayer;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import android.os.PowerManager;
import android.os.VibrationEffect;
import android.os.Vibrator;
import android.util.Log;
import androidx.core.app.NotificationCompat;
import androidx.core.app.ServiceCompat;

/**
 * Minuteur de repos natif. Il continue téléphone verrouillé, ne prend le son qu'au moment de sonner,
 * et demande alors à Android de baisser la musique des autres applis puis de la remonter.
 */
public class ReposService extends Service {

    static final String STOP = "stop";
    static volatile boolean actif;
    private static final String CANAL = "repos";
    private static final int ID = 1;

    private final Handler h = new Handler(Looper.getMainLooper());
    private PowerManager.WakeLock veille;
    private AudioManager am;
    private AudioFocusRequest focus;
    private MediaPlayer lecteur;
    private String son = "rock";
    private int dernier;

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
        dernier = startId;
        long fin = i == null ? 0 : i.getLongExtra("fin", 0);
        boolean stop = i == null || STOP.equals(i.getAction());
        if (stop) {
            finir();
            return START_NOT_STICKY;
        }
        String titre = i.getStringExtra("titre");
        ServiceCompat.startForeground(this, ID, notification(titre, fin), ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK);
        actif = true;
        son = String.valueOf(i.getStringExtra("son"));
        long duree = Math.max(0, fin - System.currentTimeMillis());
        veille.acquire(duree + 15000);
        if (i.getBooleanExtra("bip", true) && duree > 5300) h.postDelayed(this::petitBip, duree - 5000);
        h.postDelayed(this::sonner, duree);
        return START_NOT_STICKY;
    }

    private void finir() {
        actif = false;
        stopForeground(STOP_FOREGROUND_REMOVE);
        stopSelf(dernier); // ne coupe pas un nouveau repos lancé entre-temps
    }

    private Notification notification(String titre, long fin) {
        PendingIntent ouvrir = PendingIntent.getActivity(this, 0,
            new Intent(this, MainActivity.class).setFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP),
            PendingIntent.FLAG_IMMUTABLE);
        return new NotificationCompat.Builder(this, CANAL)
            .setSmallIcon(R.drawable.ic_repos)
            .setContentTitle(titre)
            .setWhen(fin)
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

    /** Joue un son par-dessus la musique, puis rend le son aux autres applis. */
    private void jouer(int res, Runnable apres) {
        if (lecteur != null) lecteur.release();
        lecteur = null;
        try {
            baisserMusique();
            MediaPlayer m = MediaPlayer.create(this, res, attributs, am.generateAudioSessionId());
            if (m == null) throw new IllegalStateException("son illisible");
            lecteur = m;
            m.setOnCompletionListener(x -> {
                if (lecteur != x) return;
                rendreSon();
                apres.run();
            });
            m.start();
            Log.i("FerroRepos", (res == R.raw.bip ? "bip" : "sonnerie") + " lecture=" + m.isPlaying());
        } catch (RuntimeException e) {
            Log.e("FerroRepos", "son impossible", e);
            rendreSon();
            apres.run();
        }
    }

    private void vibrer(long... motif) {
        try {
            getSystemService(Vibrator.class).vibrate(VibrationEffect.createWaveform(motif, -1));
        } catch (RuntimeException ignore) {}
    }

    private void petitBip() {
        vibrer(0, 150);
        jouer(R.raw.bip, () -> {});
    }

    static int sonnerie(String nom) {
        switch (nom) {
            case "piano": return R.raw.son_piano;
            case "hiphop": return R.raw.son_hiphop;
            case "electro": return R.raw.son_electro;
            case "fanfare": return R.raw.son_fanfare;
            default: return R.raw.son_rock;
        }
    }

    private void sonner() {
        vibrer(0, 400, 150, 400, 150, 800);
        h.postDelayed(this::finir, 7000); // filet de sécurité
        jouer(sonnerie(son), this::finir);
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
        actif = false;
        nettoyer();
        super.onDestroy();
    }
}
