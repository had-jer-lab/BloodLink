package com.example.bloodlink.requests;

import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;

import com.example.bloodlink.core.ApiCallback;
import com.example.bloodlink.core.SessionManager;
import com.example.bloodlink.core.SupabaseClient;
import com.example.bloodlink.core.models.InterestedDonor;
import com.example.bloodlink.core.models.RequestItem;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Options d'une demande, partagees par l'Accueil et les Notifications :
 *  - auteur de la demande : lieu, terminer, annuler, supprimer (comme dans « Mes demandes ») ;
 *  - autre utilisateur    : « Je suis intéressé » (table request_responses) + lieu.
 */
public final class RequestActions {
    private RequestActions() {}

    /** @param onChanged appele apres un changement de statut / suppression (peut etre null) */
    public static void show(final Context ctx, final RequestItem r, final Runnable onChanged) {
        final String uid = SessionManager.getUserId(ctx);
        final boolean mine = uid != null && uid.equals(r.user_id);

        final List<String> labels = new ArrayList<>();
        final List<Runnable> actions = new ArrayList<>();

        if (mine) {
            labels.add("Donneurs intéressés");
            actions.add(() -> showInterested(ctx, r, onChanged));
        } else if ("en_attente".equals(r.status)) {
            labels.add("Je suis intéressé");
            actions.add(() -> respond(ctx, r));
        }
        labels.add("Voir le lieu sur la carte");
        actions.add(() -> openMap(ctx, r));
        if (!mine && r.contact_phone != null && !r.contact_phone.trim().isEmpty()) {
            labels.add("Appeler le demandeur");
            actions.add(() -> dial(ctx, r.contact_phone));
        }
        if (mine) {
            labels.add("Marquer comme terminé");
            actions.add(() -> setStatus(ctx, r, "termine", onChanged));
            labels.add("Annuler la demande");
            actions.add(() -> setStatus(ctx, r, "annule", onChanged));
            labels.add("Supprimer");
            actions.add(() -> confirmDelete(ctx, r, onChanged));
        }

        new AlertDialog.Builder(ctx).setTitle("Groupe " + r.blood_group + " • " + r.city)
                .setItems(labels.toArray(new String[0]), (d, which) -> actions.get(which).run())
                .show();
    }

    /** Liste des donneurs intéressés par ma demande (téléphone fourni par le serveur seulement s'il n'est pas masqué). */
    public static void showInterested(final Context ctx, final RequestItem r, final Runnable onChanged) {
        Map<String, Object> body = new HashMap<>();
        body.put("p_request_id", r.id);
        SupabaseClient.api(ctx).interestedDonors(body).enqueue(new ApiCallback<List<InterestedDonor>>(ctx) {
            @Override public void onSuccess(final List<InterestedDonor> list) {
                if (list == null || list.isEmpty()) {
                    Toast.makeText(ctx, "Aucun donneur intéressé pour le moment.", Toast.LENGTH_LONG).show();
                    return;
                }
                String[] rows = new String[list.size()];
                for (int i = 0; i < rows.length; i++) {
                    InterestedDonor d = list.get(i);
                    rows[i] = d.fullName() + " • " + (d.blood_group == null ? "?" : d.blood_group)
                            + " • " + (d.city == null ? "-" : d.city)
                            + (Boolean.FALSE.equals(d.is_available) ? " • indisponible" : " • disponible");
                }
                new AlertDialog.Builder(ctx).setTitle("Donneurs intéressés")
                        .setItems(rows, (dlg, which) -> showDonor(ctx, list.get(which)))
                        .setNeutralButton("Options de la demande", (dlg, w) -> show(ctx, r, onChanged))
                        .setNegativeButton("Fermer", null)
                        .show();
            }
        });
    }

    /** Fiche du donneur : identité, groupe, ville, disponibilité et bouton Appeler. */
    private static void showDonor(final Context ctx, final InterestedDonor d) {
        boolean hasPhone = d.phone != null && !d.phone.trim().isEmpty();
        String msg = "Groupe sanguin : " + (d.blood_group == null ? "?" : d.blood_group)
                + "\nVille : " + (d.city == null ? "-" : d.city)
                + "\nDisponibilité : " + (Boolean.FALSE.equals(d.is_available) ? "indisponible" : "disponible")
                + "\nTéléphone : " + (hasPhone ? d.phone.trim() : "masqué par le donneur");
        AlertDialog.Builder b = new AlertDialog.Builder(ctx).setTitle(d.fullName()).setMessage(msg)
                .setNegativeButton("Fermer", null);
        if (hasPhone) b.setPositiveButton("Appeler", (dlg, w) -> dial(ctx, d.phone));
        b.show();
    }

    /** Ouvre le composeur (aucune permission nécessaire, l'utilisateur lance l'appel lui-même). */
    private static void dial(Context ctx, String phone) {
        try { ctx.startActivity(new Intent(Intent.ACTION_DIAL, Uri.parse("tel:" + phone.trim()))); }
        catch (Exception e) { Toast.makeText(ctx, "Impossible d'ouvrir le composeur", Toast.LENGTH_SHORT).show(); }
    }

    /** Le trigger SQL notify_interest prévient l'auteur de la demande. */
    private static void respond(final Context ctx, RequestItem r) {
        Map<String, Object> body = new HashMap<>();
        body.put("request_id", r.id);
        SupabaseClient.api(ctx).respondToRequest(body).enqueue(new ApiCallback<Void>(ctx) {
            @Override public void onSuccess(Void x) {
                Toast.makeText(ctx, "Merci ! Le demandeur a été informé.", Toast.LENGTH_LONG).show();
            }
            @Override public void onFail(String m) {
                if (m != null && m.contains("409"))
                    Toast.makeText(ctx, "Vous avez déjà répondu à cette demande.", Toast.LENGTH_LONG).show();
                else super.onFail(m);
            }
        });
    }

    private static void openMap(Context ctx, RequestItem r) {
        String place = (r.hospital == null || r.hospital.isEmpty() ? "" : r.hospital + ", ") + r.city;
        Intent i = new Intent(Intent.ACTION_VIEW, Uri.parse("geo:0,0?q=" + Uri.encode(place)));
        try { ctx.startActivity(i); }
        catch (Exception e) { Toast.makeText(ctx, "Aucune application de carte", Toast.LENGTH_SHORT).show(); }
    }

    private static void setStatus(final Context ctx, RequestItem r, String status, final Runnable onChanged) {
        Map<String, Object> body = new HashMap<>();
        body.put("status", status);
        SupabaseClient.api(ctx).updateRequest("eq." + r.id, body).enqueue(new ApiCallback<Void>(ctx) {
            @Override public void onSuccess(Void x) { if (onChanged != null) onChanged.run(); }
        });
    }

    private static void confirmDelete(final Context ctx, final RequestItem r, final Runnable onChanged) {
        new AlertDialog.Builder(ctx).setMessage("Supprimer définitivement cette demande ?")
                .setNegativeButton("Non", null)
                .setPositiveButton("Supprimer", (d, w) ->
                        SupabaseClient.api(ctx).deleteRequest("eq." + r.id).enqueue(new ApiCallback<Void>(ctx) {
                            @Override public void onSuccess(Void x) { if (onChanged != null) onChanged.run(); }
                        })).show();
    }
}
