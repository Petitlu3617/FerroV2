package com.jappstudio.ferro;

import android.Manifest;
import android.app.Activity;
import android.content.ClipData;
import android.content.Intent;
import android.media.AudioAttributes;
import android.net.Uri;
import android.os.Build;
import android.speech.tts.TextToSpeech;
import android.util.Base64;
import android.view.WindowManager;
import androidx.activity.result.ActivityResult;
import androidx.core.content.ContextCompat;
import androidx.core.content.FileProvider;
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
import java.util.Locale;

/** Pont entre Ferro (page web) et le téléphone : minuteur, écran allumé, voix, fichiers, partage. */
@CapacitorPlugin(name = "Ferro", permissions = @Permission(alias = "notif", strings = { Manifest.permission.POST_NOTIFICATIONS }))
public class FerroPlugin extends Plugin {

    private TextToSpeech voix;
    private boolean voixPrete;
    private String[] enAttente;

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
            ReposService.actif = true;
            call.resolve();
        } catch (RuntimeException e) {
            call.reject("Le minuteur n'a pas pu démarrer : " + e.getMessage());
        }
    }

    @PluginMethod
    public void reposStop(PluginCall call) {
        if (ReposService.actif) {
            try {
                getContext().startService(new Intent(getContext(), ReposService.class).setAction(ReposService.STOP));
            } catch (RuntimeException e) {
                getContext().stopService(new Intent(getContext(), ReposService.class));
            }
        }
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
        voix.setAudioAttributes(new AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_ASSISTANCE_NAVIGATION_GUIDANCE)
            .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
            .build());
        voix.setLanguage(Locale.forLanguageTag(langue));
        voix.speak(texte, TextToSpeech.QUEUE_FLUSH, null, "ferro");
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
        if (voix != null) voix.shutdown();
        voix = null;
    }
}
