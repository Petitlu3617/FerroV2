package com.jappstudio.ferro;

import android.Manifest;
import android.app.Activity;
import android.content.ClipData;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.location.LocationManager;
import android.media.AudioAttributes;
import android.media.AudioFocusRequest;
import android.media.AudioManager;
import android.net.Uri;
import android.os.Build;
import android.speech.RecognizerIntent;
import android.speech.tts.TextToSpeech;
import android.speech.tts.UtteranceProgressListener;
import android.util.Base64;
import android.util.Log;
import android.view.WindowManager;
import androidx.activity.result.ActivityResult;
import androidx.core.content.ContextCompat;
import androidx.core.content.FileProvider;
import androidx.core.location.LocationManagerCompat;
import com.getcapacitor.JSArray;
import com.getcapacitor.JSObject;
import com.getcapacitor.PermissionState;
import com.getcapacitor.Plugin;
import com.getcapacitor.PluginCall;
import com.getcapacitor.PluginMethod;
import com.getcapacitor.annotation.ActivityCallback;
import com.getcapacitor.annotation.CapacitorPlugin;
import com.getcapacitor.annotation.Permission;
import com.getcapacitor.annotation.PermissionCallback;
import java.io.File;
import java.io.FileOutputStream;
import java.io.OutputStream;
import java.util.ArrayList;
import java.util.Locale;

/** Pont entre Ferro (page web) et le téléphone : minuteur, écran allumé, voix, fichiers, partage. */
@CapacitorPlugin(name = "Ferro", permissions = {
    @Permission(alias = "notif", strings = { Manifest.permission.POST_NOTIFICATIONS }),
    @Permission(alias = "gps", strings = { Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION })
})
public class FerroPlugin extends Plugin {

    private TextToSpeech voix;
    private boolean voixPrete;
    private String[] enAttente;
    // Les services de sons tournent dans un autre processus : on retient ici ce que la page a lancé.
    private boolean repos;
    private String seance = ""; // « tabata » ou « wod » : un arrêt ne concerne que la séance qui l'a lancée

    /* ---------- Minuteur de repos ---------- */

    @PluginMethod
    public void repos(PluginCall call) {
        if (Build.VERSION.SDK_INT >= 33 && getPermissionState("notif") == PermissionState.PROMPT) {
            requestPermissionForAlias("notif", call, "apresPermission");
            return;
        }
        demarrer(call);
    }

    @PermissionCallback
    private void apresPermission(PluginCall call) {
        demarrer(call); // même en cas de refus, le minuteur sonne : seule la notification est masquée
    }

    private void demarrer(PluginCall call) {
        long fin = call.getData().optLong("fin", 0); // getDouble ignore les grands entiers
        long reste = fin - System.currentTimeMillis();
        if (reste <= 0) {
            call.reject("Repos déjà terminé");
            return;
        }
        Intent i = new Intent(getContext(), ReposService.class)
            .putExtra("fin", fin)
            .putExtra("bip", Boolean.TRUE.equals(call.getBoolean("bip", true)))
            .putExtra("son", call.getString("son", "rock"))
            .putExtra("titre", call.getString("titre", "Repos en cours"));
        try {
            ContextCompat.startForegroundService(getContext(), i);
            repos = true;
            call.resolve();
        } catch (RuntimeException e) {
            call.reject("Le minuteur n'a pas pu démarrer : " + e.getMessage());
        }
    }

    @PluginMethod
    public void reposStop(PluginCall call) {
        if (repos) {
            try {
                getContext().startService(new Intent(getContext(), ReposService.class).setAction(ReposService.STOP));
            } catch (RuntimeException e) {
                getContext().stopService(new Intent(getContext(), ReposService.class));
            }
            repos = false;
        } else {
            getContext().stopService(new Intent(getContext(), ReposService.class)); // lancé avant une réouverture de Ferro
        }
        call.resolve();
    }

    /** Prévient un service déjà lancé qu'il doit s'arrêter. */
    private void arreter(Class<?> service) {
        Intent i = new Intent(getContext(), service);
        try {
            getContext().startService(i.setAction(BaseService.STOP));
        } catch (RuntimeException e) {
            getContext().stopService(i);
        }
    }

    /* ---------- Tabata et WOD ---------- */

    @PluginMethod
    public void seance(PluginCall call) {
        Intent i = new Intent(getContext(), SeanceService.class)
            .putExtra("fin", call.getData().optLong("fin", 0))
            .putExtra("sons", String.valueOf(call.getData().optJSONArray("sons")))
            .putExtra("finale", call.getString("finale", ""))
            .putExtra("titre", call.getString("titre", "Ferro"));
        try {
            ContextCompat.startForegroundService(getContext(), i);
            seance = call.getString("cle", "");
            call.resolve();
        } catch (RuntimeException e) {
            call.reject("Les bips n'ont pas pu démarrer : " + e.getMessage());
        }
    }

    @PluginMethod
    public void seanceStop(PluginCall call) {
        if (seance.isEmpty()) {
            getContext().stopService(new Intent(getContext(), SeanceService.class)); // lancée avant une réouverture de Ferro
        } else if (seance.equals(call.getString("cle"))) {
            arreter(SeanceService.class);
            seance = "";
        }
        call.resolve();
    }

    /* ---------- Sortie GPS ---------- */

    @PluginMethod
    public void gps(PluginCall call) {
        if (getPermissionState("gps") != PermissionState.GRANTED && !gpsPermis()) {
            requestPermissionForAlias("gps", call, "apresGps");
            return;
        }
        lancerGps(call);
    }

    private boolean gpsPermis() {
        return ContextCompat.checkSelfPermission(getContext(), Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED;
    }

    @PermissionCallback
    private void apresGps(PluginCall call) {
        if (gpsPermis()) lancerGps(call);
        else call.reject("Localisation refusée", "refus");
    }

    private void lancerGps(PluginCall call) {
        if (!LocationManagerCompat.isLocationEnabled(getContext().getSystemService(LocationManager.class))) {
            call.reject("Localisation du téléphone coupée", "eteint");
            return;
        }
        SortieService.nouveau = () -> notifyListeners("gps", new JSObject());
        Intent i = new Intent(getContext(), SortieService.class)
            .putExtra("titre", call.getString("titre", "Sortie en cours"))
            .putExtra("debut", call.getData().optLong("debut", System.currentTimeMillis()));
        try {
            ContextCompat.startForegroundService(getContext(), i);
            SortieService.actif = true;
            call.resolve();
        } catch (RuntimeException e) {
            call.reject("Le GPS n'a pas pu démarrer : " + e.getMessage(), "echec");
        }
    }

    @PluginMethod
    public void gpsLire(PluginCall call) {
        JSArray a = new JSArray();
        for (SortieService.Point p : SortieService.depuis(call.getData().optLong("depuis", 0))) {
            JSObject o = new JSObject();
            o.put("n", p.n);
            o.put("t", p.t);
            o.put("lat", p.lat);
            o.put("lon", p.lon);
            if (p.aAlt) o.put("alt", p.alt);
            o.put("acc", p.precision);
            a.put(o);
        }
        JSObject r = new JSObject();
        r.put("points", a);
        call.resolve(r);
    }

    @PluginMethod
    public void gpsStop(PluginCall call) {
        if (SortieService.actif) arreter(SortieService.class);
        call.resolve();
    }

    /* ---------- Écran allumé ---------- */

    @PluginMethod
    public void ecran(PluginCall call) {
        boolean allume = Boolean.TRUE.equals(call.getBoolean("allume", false));
        getActivity().runOnUiThread(() -> {
            if (allume) getActivity().getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
            else getActivity().getWindow().clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
            call.resolve();
        });
    }

    /* ---------- Voix (annonces de course) ---------- */

    @PluginMethod
    public void parler(PluginCall call) {
        String texte = call.getString("texte", ""), langue = call.getString("langue", "fr-FR");
        getActivity().runOnUiThread(() -> {
            if (voix == null) {
                enAttente = new String[] { texte, langue };
                voix = new TextToSpeech(getContext(), etat -> getActivity().runOnUiThread(() -> {
                    voixPrete = etat == TextToSpeech.SUCCESS;
                    if (voixPrete && voix != null && enAttente != null) dire(enAttente[0], enAttente[1]);
                    enAttente = null;
                }));
            } else if (voixPrete) {
                dire(texte, langue);
            } else {
                enAttente = new String[] { texte, langue };
            }
            call.resolve();
        });
    }

    private void dire(String texte, String langue) {
        if (texte.isEmpty()) return;
        Log.i("FerroVoix", texte);
        AudioManager am = getContext().getSystemService(AudioManager.class);
        AudioFocusRequest baisse = new AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK).build();
        voix.setOnUtteranceProgressListener(new UtteranceProgressListener() {
            @Override
            public void onStart(String id) {}

            @Override
            public void onDone(String id) {
                am.abandonAudioFocusRequest(baisse);
            }

            @Override
            public void onError(String id) {
                am.abandonAudioFocusRequest(baisse);
            }

            @Override
            public void onStop(String id, boolean coupe) {
                am.abandonAudioFocusRequest(baisse);
            }
        });
        am.requestAudioFocus(baisse);
        voix.setAudioAttributes(new AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_ASSISTANCE_NAVIGATION_GUIDANCE)
            .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
            .build());
        voix.setLanguage(Locale.forLanguageTag(langue));
        if (voix.speak(texte, TextToSpeech.QUEUE_FLUSH, null, "ferro") != TextToSpeech.SUCCESS) am.abandonAudioFocusRequest(baisse);
    }

    /* ---------- Dictée : la fenêtre d'écoute du téléphone, sans autorisation micro pour Ferro ---------- */

    @PluginMethod
    public void ecouter(PluginCall call) {
        String langue = call.getString("langue", "fr-FR");
        Intent i = new Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH)
            .putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            .putExtra(RecognizerIntent.EXTRA_LANGUAGE, langue)
            .putExtra(RecognizerIntent.EXTRA_PROMPT, call.getString("invite", ""))
            .putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1);
        try {
            startActivityForResult(call, i, "dicteeFinie");
        } catch (RuntimeException e) {
            call.reject("Aucune dictée sur ce téléphone", "absente");
        }
    }

    @ActivityCallback
    private void dicteeFinie(PluginCall call, ActivityResult r) {
        if (call == null) return;
        int code = r.getResultCode();
        if (code == Activity.RESULT_CANCELED) {
            call.reject("Annulé", "declined");
            return;
        }
        ArrayList<String> textes = r.getData() == null ? null : r.getData().getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS);
        if (code != Activity.RESULT_OK && code != RecognizerIntent.RESULT_NO_MATCH) {
            call.reject("Dictée interrompue : " + code, "echec");
            return;
        }
        JSObject o = new JSObject();
        o.put("texte", textes == null || textes.isEmpty() ? "" : textes.get(0));
        call.resolve(o);
    }

    /* ---------- Fichiers : sauvegardes, CSV, images ---------- */

    @PluginMethod
    public void enregistrer(PluginCall call) {
        Intent i = new Intent(Intent.ACTION_CREATE_DOCUMENT)
            .addCategory(Intent.CATEGORY_OPENABLE)
            .setType(call.getString("mime", "application/octet-stream"))
            .putExtra(Intent.EXTRA_TITLE, call.getString("nom", "ferro"));
        try {
            startActivityForResult(call, i, "fichierChoisi");
        } catch (RuntimeException e) {
            call.reject("Aucune appli de fichiers disponible");
        }
    }

    @ActivityCallback
    private void fichierChoisi(PluginCall call, ActivityResult r) {
        if (call == null) return;
        Uri u = r.getResultCode() == Activity.RESULT_OK && r.getData() != null ? r.getData().getData() : null;
        if (u == null) {
            call.reject("Annulé", "declined");
            return;
        }
        try (OutputStream o = getContext().getContentResolver().openOutputStream(u, "wt")) {
            o.write(Base64.decode(call.getString("base64", ""), Base64.DEFAULT));
            call.resolve();
        } catch (Exception e) {
            call.reject("Écriture impossible : " + e.getMessage());
        }
    }

    @PluginMethod
    public void partager(PluginCall call) {
        try {
            Intent i = new Intent(Intent.ACTION_SEND);
            String texte = call.getString("texte", ""), b64 = call.getString("base64");
            if (!texte.isEmpty()) i.putExtra(Intent.EXTRA_TEXT, texte);
            if (b64 != null) {
                File d = new File(getContext().getCacheDir(), "partage");
                d.mkdirs();
                File f = new File(d, new File(call.getString("nom", "ferro.png")).getName());
                try (FileOutputStream o = new FileOutputStream(f)) {
                    o.write(Base64.decode(b64, Base64.DEFAULT));
                }
                Uri u = FileProvider.getUriForFile(getContext(), getContext().getPackageName() + ".fileprovider", f);
                i.setType(call.getString("mime", "image/png")).putExtra(Intent.EXTRA_STREAM, u);
                i.setClipData(ClipData.newRawUri("", u));
                i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
            } else {
                i.setType("text/plain");
            }
            getActivity().startActivity(Intent.createChooser(i, null));
            call.resolve();
        } catch (Exception e) {
            call.reject("Partage impossible : " + e.getMessage());
        }
    }

    @Override
    protected void handleOnDestroy() {
        SortieService.nouveau = null;
        if (voix != null) voix.shutdown();
        voix = null;
    }
}
