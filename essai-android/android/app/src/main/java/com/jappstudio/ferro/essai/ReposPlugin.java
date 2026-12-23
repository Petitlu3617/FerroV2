package com.jappstudio.ferro.essai;

import android.Manifest;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Build;
import androidx.core.content.ContextCompat;
import com.getcapacitor.JSObject;
import com.getcapacitor.PermissionState;
import com.getcapacitor.Plugin;
import com.getcapacitor.PluginCall;
import com.getcapacitor.PluginMethod;
import com.getcapacitor.annotation.CapacitorPlugin;
import com.getcapacitor.annotation.Permission;
import com.getcapacitor.annotation.PermissionCallback;

/** Pont entre la page web et le minuteur natif. */
@CapacitorPlugin(name = "Repos", permissions = @Permission(alias = "notif", strings = { Manifest.permission.POST_NOTIFICATIONS }))
public class ReposPlugin extends Plugin {

    @PluginMethod
    public void lancer(PluginCall call) {
        if (Build.VERSION.SDK_INT >= 33 && getPermissionState("notif") == PermissionState.PROMPT) {
            requestPermissionForAlias("notif", call, "apresPermission");
            return;
        }
        demarrer(call);
    }

    @PermissionCallback
    private void apresPermission(PluginCall call) {
        demarrer(call); // même si c'est refusé, le minuteur sonne : seule la notification est masquée
    }

    private void demarrer(PluginCall call) {
        int secondes = Math.max(6, Math.min(3600, call.getInt("secondes", 60)));
        long fin = System.currentTimeMillis() + secondes * 1000L;
        Intent i = new Intent(getContext(), ReposService.class)
            .putExtra("duree", secondes * 1000L)
            .putExtra("bip", Boolean.TRUE.equals(call.getBoolean("bip", true)));
        try {
            ContextCompat.startForegroundService(getContext(), i);
            JSObject r = new JSObject();
            r.put("fin", fin);
            call.resolve(r);
        } catch (Exception e) {
            call.reject("Le minuteur n'a pas pu démarrer : " + e.getMessage());
        }
    }

    @PluginMethod
    public void arreter(PluginCall call) {
        getContext().stopService(new Intent(getContext(), ReposService.class));
        call.resolve();
    }

    /** Compte rendu de la dernière sonnerie, pour vérifier ce qui s'est passé téléphone verrouillé. */
    @PluginMethod
    public void bilan(PluginCall call) {
        SharedPreferences p = getContext().getSharedPreferences(ReposService.PREFS, Context.MODE_PRIVATE);
        JSObject r = new JSObject();
        r.put("quand", p.getLong("quand", 0));
        r.put("retard", p.getLong("retard", 0));
        r.put("ecranEteint", p.getBoolean("ecranEteint", false));
        r.put("musique", p.getBoolean("musique", false));
        r.put("baisse", p.getBoolean("baisse", false));
        r.put("erreur", p.getString("erreur", ""));
        call.resolve(r);
    }
}
