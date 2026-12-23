package com.jappstudio.ferro;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.Intent;
import android.media.AudioAttributes;
import android.media.AudioFocusRequest;
import android.media.AudioManager;
import android.os.IBinder;
import android.os.PowerManager;
import androidx.core.app.NotificationCompat;

/** Ce que partagent les services qui continuent téléphone verrouillé (séances chronométrées, GPS). */
abstract class BaseService extends Service {

    static final String STOP = "stop";
    static final AudioAttributes SONS = new AudioAttributes.Builder()
        .setUsage(AudioAttributes.USAGE_MEDIA)
        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
        .build();

    AudioManager am;
    PowerManager.WakeLock veille;
    private AudioFocusRequest focus;

    @Override
    public IBinder onBind(Intent i) {
        return null;
    }

    void preparer(String canal, String nom) {
        am = getSystemService(AudioManager.class);
        veille = getSystemService(PowerManager.class).newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "ferro:" + canal);
        veille.setReferenceCounted(false);
        NotificationChannel c = new NotificationChannel(canal, nom, NotificationManager.IMPORTANCE_LOW);
        c.setLockscreenVisibility(Notification.VISIBILITY_PUBLIC);
        getSystemService(NotificationManager.class).createNotificationChannel(c);
    }

    NotificationCompat.Builder notification(String canal, String titre) {
        PendingIntent ouvrir = PendingIntent.getActivity(this, 0,
            new Intent(this, MainActivity.class).setFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP),
            PendingIntent.FLAG_IMMUTABLE);
        return new NotificationCompat.Builder(this, canal)
            .setSmallIcon(R.drawable.ic_repos)
            .setContentTitle(titre)
            .setOngoing(true)
            .setSilent(true)
            .setShowWhen(true)
            .setUsesChronometer(true)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setForegroundServiceBehavior(NotificationCompat.FOREGROUND_SERVICE_IMMEDIATE)
            .setContentIntent(ouvrir);
    }

    /** Baisse la musique des autres applis ; rendreSon la remonte. */
    void baisserMusique() {
        if (focus != null) return;
        focus = new AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK).setAudioAttributes(SONS).build();
        am.requestAudioFocus(focus);
    }

    void rendreSon() {
        if (focus != null) am.abandonAudioFocusRequest(focus);
        focus = null;
    }
}
