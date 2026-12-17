package com.example.bloodlink.requests;

import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.text.InputFilter;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;

import com.example.bloodlink.R;
import com.example.bloodlink.core.ApiCallback;
import com.example.bloodlink.core.LocaleHelper;
import com.example.bloodlink.core.SessionManager;
import com.example.bloodlink.core.SupabaseClient;
import com.example.bloodlink.core.models.InterestedDonor;
import com.example.bloodlink.core.models.RequestItem;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Options d'une demande, partagees par l'Accueil, les Notifications et « Mes demandes » :
 *  - auteur : donneurs interesses (accepter / appeler), lieu, terminer, annuler, supprimer ;
 *  - autre utilisateur : « Je suis intéressé », lieu, appeler le demandeur.
 *
 * Cycle de vie : en_attente -> (accepter un donneur) accepte -> (terminer) termine.
 * « Terminer » enregistre un don dans l'historique de chaque donneur accepte et le remercie
 * (fonction SQL complete_request, voir supabase/step_phase2_lifecycle.sql).
 */
public final class RequestActions {
    private RequestActions() {}

    /** @param onChanged appele apres un changement (statut, suppression, donneur accepte) ; peut etre null */
    public static void show(final Context ctx, final RequestItem r, final Runnable onChanged) {
        final String uid = SessionManager.getUserId(ctx);
        final boolean mine = uid != null && uid.equals(r.user_id);

        final List<String> labels = new ArrayList<>();
        final List<Runnable> actions = new ArrayList<>();

        if (mine) {
            labels.add(ctx.getString(R.string.act_interested));
            actions.add(() -> showInterested(ctx, r, onChanged));
        } else if ("en_attente".equals(r.status) && !r.isExpired()) {
            labels.add(ctx.getString(R.string.act_im_interested));
            actions.add(() -> respond(ctx, r));
        }
        if (!mine) {
            labels.add(ctx.getString(R.string.act_view_requester));
            actions.add(() -> showProfile(ctx, r.user_id, null));
        }
        labels.add(ctx.getString(R.string.act_view_map));
        actions.add(() -> openMap(ctx, r));
        if (!mine && r.contact_phone != null && !r.contact_phone.trim().isEmpty()) {
            labels.add(ctx.getString(R.string.act_call_requester));
            actions.add(() -> dial(ctx, r.contact_phone));
        }
        if (mine) {
            if (r.isOpen()) {
                labels.add(ctx.getString(R.string.act_complete));
                actions.add(() -> confirmComplete(ctx, r, onChanged));
                labels.add(ctx.getString(R.string.act_cancel_request));
                actions.add(() -> setStatus(ctx, r, "annule", onChanged));
            }
            if (!"supprime".equals(r.status)) {
                labels.add(ctx.getString(R.string.act_delete));
                actions.add(() -> confirmDelete(ctx, r, onChanged));
            }
        }

        new AlertDialog.Builder(ctx).setTitle(ctx.getString(R.string.act_dialog_title, LocaleHelper.ltr(r.blood_group), r.city))
                .setItems(labels.toArray(new String[0]), (d, which) -> actions.get(which).run())
                .show();
    }

    /** Liste des donneurs interesses par ma demande (telephone fourni par le serveur seulement s'il n'est pas masque). */
    public static void showInterested(final Context ctx, final RequestItem r, final Runnable onChanged) {
        Map<String, Object> body = new HashMap<>();
        body.put("p_request_id", r.id);
        SupabaseClient.api(ctx).interestedDonors(body).enqueue(new ApiCallback<List<InterestedDonor>>(ctx) {
            @Override public void onSuccess(final List<InterestedDonor> list) {
                if (list == null || list.isEmpty()) {
                    Toast.makeText(ctx, ctx.getString(R.string.no_interested), Toast.LENGTH_LONG).show();
                    return;
                }
                String[] rows = new String[list.size()];
                for (int i = 0; i < rows.length; i++) {
                    InterestedDonor d = list.get(i);
                    rows[i] = d.fullName(ctx) + " • " + LocaleHelper.ltr(d.blood_group == null ? "?" : d.blood_group)
                            + " • " + (d.city == null ? "-" : d.city)
                            + ("accepte".equals(d.response_status) ? ctx.getString(R.string.donor_accepted_tag)
                               : Boolean.FALSE.equals(d.is_available) ? ctx.getString(R.string.donor_unavailable_tag) : ctx.getString(R.string.donor_available_tag));
                }
                new AlertDialog.Builder(ctx).setTitle(ctx.getString(R.string.act_interested))
                        .setItems(rows, (dlg, which) -> showDonor(ctx, r, list.get(which), onChanged))
                        .setNeutralButton(ctx.getString(R.string.act_request_options), (dlg, w) -> show(ctx, r, onChanged))
                        .setNegativeButton(ctx.getString(R.string.close), null)
                        .show();
            }
        });
    }

    /** Fiche du donneur : infos + appeler, message, lieu, accepter. */
    private static void showDonor(final Context ctx, final RequestItem r, final InterestedDonor d, final Runnable onChanged) {
        final List<String> labels = new ArrayList<>();
        final List<Runnable> actions = new ArrayList<>();
        addContact(ctx, d, r.id, labels, actions);
        if (!"accepte".equals(d.response_status) && r.isOpen()) {
            labels.add(ctx.getString(R.string.act_accept));
            actions.add(() -> acceptDonor(ctx, r, d, onChanged));
        }
        if (r.isOpen()) {
            labels.add(ctx.getString(R.string.act_complete));
            actions.add(() -> confirmComplete(ctx, r, onChanged));
            labels.add(ctx.getString(R.string.act_cancel_request));
            actions.add(() -> setStatus(ctx, r, "annule", onChanged));
        }
        if (!"supprime".equals(r.status)) {
            labels.add(ctx.getString(R.string.act_delete_request));
            actions.add(() -> confirmDelete(ctx, r, onChanged));
        }
        card(ctx, d, labels, actions);
    }

    /** Profil d'un utilisateur lie a une demande ou a un message (fonction SQL public_profile). */
    public static void showProfile(final Context ctx, final String userId, final String requestId) {
        Map<String, Object> body = new HashMap<>();
        body.put("p_user", userId);
        SupabaseClient.api(ctx).publicProfile(body).enqueue(new ApiCallback<List<InterestedDonor>>(ctx) {
            @Override public void onSuccess(List<InterestedDonor> list) {
                if (list == null || list.isEmpty()) {
                    Toast.makeText(ctx, ctx.getString(R.string.profile_unavailable), Toast.LENGTH_SHORT).show();
                    return;
                }
                List<String> labels = new ArrayList<>();
                List<Runnable> actions = new ArrayList<>();
                addContact(ctx, list.get(0), requestId, labels, actions);
                card(ctx, list.get(0), labels, actions);
            }
        });
    }

    private static void addContact(Context ctx, InterestedDonor d, String requestId,
                                   List<String> labels, List<Runnable> actions) {
        if (d.phone != null && !d.phone.trim().isEmpty()) {
            labels.add(ctx.getString(R.string.act_call));
            actions.add(() -> dial(ctx, d.phone));
        }
        if (requestId != null) {
            labels.add(ctx.getString(R.string.act_message));
            actions.add(() -> writeMessage(ctx, d.donor_id, requestId));
        }
        if (d.city != null && !d.city.trim().isEmpty()) {
            labels.add(ctx.getString(R.string.act_view_city));
            actions.add(() -> openPlace(ctx, d.city));
        }
    }

    private static void card(Context ctx, InterestedDonor d, List<String> labels, List<Runnable> actions) {
        TextView head = new TextView(ctx);
        int pad = (int) (20 * ctx.getResources().getDisplayMetrics().density);
        head.setPadding(pad, pad, pad, 0);
        head.setTextSize(17);
        head.setText(d.fullName(ctx)
                + ctx.getString(R.string.card_blood, LocaleHelper.ltr(d.blood_group == null ? "?" : d.blood_group))
                + ctx.getString(R.string.card_city, d.city == null ? "-" : d.city)
                + ctx.getString(R.string.card_phone, d.phone == null || d.phone.trim().isEmpty()
                        ? ctx.getString(R.string.card_phone_hidden) : LocaleHelper.ltr(d.phone)));
        new AlertDialog.Builder(ctx).setCustomTitle(head)
                .setItems(labels.toArray(new String[0]), (x, which) -> actions.get(which).run())
                .setNegativeButton(ctx.getString(R.string.close), null)
                .show();
    }

    private static void writeMessage(Context ctx, String to, String requestId) {
        EditText input = new EditText(ctx);
        input.setHint(ctx.getString(R.string.your_message));
        input.setFilters(new InputFilter[]{new InputFilter.LengthFilter(500)});
        new AlertDialog.Builder(ctx).setTitle(ctx.getString(R.string.act_message)).setView(input)
                .setNegativeButton(ctx.getString(R.string.cancel), null)
                .setPositiveButton(ctx.getString(R.string.send), (x, w) -> {
                    String text = input.getText().toString().trim();
                    if (text.isEmpty()) return;
                    Map<String, Object> body = new HashMap<>();
                    body.put("p_request_id", requestId);
                    body.put("p_to", to);
                    body.put("p_text", text);
                    SupabaseClient.api(ctx).sendMessage(body).enqueue(new ApiCallback<Void>(ctx) {
                        @Override public void onSuccess(Void v) {
                            Toast.makeText(ctx, ctx.getString(R.string.msg_sent), Toast.LENGTH_SHORT).show();
                        }
                    });
                }).show();
    }

    /** accept_donor : reponse -> accepte, demande -> accepte, notification envoyee au donneur. */
    private static void acceptDonor(final Context ctx, RequestItem r, InterestedDonor d, final Runnable onChanged) {
        Map<String, Object> body = new HashMap<>();
        body.put("p_request_id", r.id);
        body.put("p_donor_id", d.donor_id);
        SupabaseClient.api(ctx).acceptDonor(body).enqueue(new ApiCallback<Void>(ctx) {
            @Override public void onSuccess(Void x) {
                Toast.makeText(ctx, ctx.getString(R.string.donor_accepted_toast), Toast.LENGTH_LONG).show();
                if (onChanged != null) onChanged.run();
            }
        });
    }

    private static void confirmComplete(final Context ctx, final RequestItem r, final Runnable onChanged) {
        new AlertDialog.Builder(ctx)
                .setMessage(ctx.getString(R.string.confirm_complete_msg))
                .setNegativeButton(ctx.getString(R.string.no), null)
                .setPositiveButton(ctx.getString(R.string.btn_complete), (d, w) -> {
                    Map<String, Object> body = new HashMap<>();
                    body.put("p_request_id", r.id);
                    SupabaseClient.api(ctx).completeRequest(body).enqueue(new ApiCallback<Void>(ctx) {
                        @Override public void onSuccess(Void x) {
                            Toast.makeText(ctx, ctx.getString(R.string.request_completed), Toast.LENGTH_LONG).show();
                            if (onChanged != null) onChanged.run();
                        }
                    });
                }).show();
    }

    /** Le trigger SQL notify_interest prévient l'auteur de la demande. */
    private static void respond(final Context ctx, RequestItem r) {
        Map<String, Object> body = new HashMap<>();
        body.put("request_id", r.id);
        SupabaseClient.api(ctx).respondToRequest(body).enqueue(new ApiCallback<Void>(ctx) {
            @Override public void onSuccess(Void x) {
                Toast.makeText(ctx, ctx.getString(R.string.interest_thanks), Toast.LENGTH_LONG).show();
            }
            @Override public void onFail(String m) {
                if (m != null && m.contains("409"))
                    Toast.makeText(ctx, ctx.getString(R.string.interest_already), Toast.LENGTH_LONG).show();
                else super.onFail(m);
            }
        });
    }

    /** Ouvre le composeur (aucune permission necessaire, l'utilisateur lance l'appel lui-meme). */
    private static void dial(Context ctx, String phone) {
        try { ctx.startActivity(new Intent(Intent.ACTION_DIAL, Uri.parse("tel:" + phone.trim()))); }
        catch (Exception e) { Toast.makeText(ctx, ctx.getString(R.string.cant_open_dialer), Toast.LENGTH_SHORT).show(); }
    }

    private static void openMap(Context ctx, RequestItem r) {
        openPlace(ctx, (r.hospital == null || r.hospital.isEmpty() ? "" : r.hospital + ", ") + r.city);
    }

    private static void openPlace(Context ctx, String place) {
        Intent i = new Intent(Intent.ACTION_VIEW, Uri.parse("geo:0,0?q=" + Uri.encode(place)));
        try { ctx.startActivity(i); }
        catch (Exception e) { Toast.makeText(ctx, ctx.getString(R.string.no_map_app), Toast.LENGTH_SHORT).show(); }
    }

    private static void setStatus(final Context ctx, RequestItem r, String status, final Runnable onChanged) {
        Map<String, Object> body = new HashMap<>();
        body.put("status", status);
        SupabaseClient.api(ctx).updateRequest("eq." + r.id, body).enqueue(new ApiCallback<Void>(ctx) {
            @Override public void onSuccess(Void x) { if (onChanged != null) onChanged.run(); }
        });
    }

    private static void confirmDelete(final Context ctx, final RequestItem r, final Runnable onChanged) {
        new AlertDialog.Builder(ctx).setMessage(ctx.getString(R.string.confirm_delete_request))
                .setNegativeButton(ctx.getString(R.string.no), null)
                .setPositiveButton(ctx.getString(R.string.act_delete), (d, w) ->
                        setStatus(ctx, r, "supprime", onChanged)).show();
    }
}
