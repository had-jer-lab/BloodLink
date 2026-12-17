package com.example.bloodlink.requests;

import android.content.Intent;
import android.content.res.ColorStateList;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Matrix;
import android.media.ExifInterface;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.ImageView;
import android.widget.ProgressBar;
import android.widget.TextView;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.PickVisualMediaRequest;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;

import com.example.bloodlink.R;
import com.example.bloodlink.core.LocaleHelper;
import com.example.bloodlink.core.SessionManager;
import com.example.bloodlink.core.SupabaseConfig;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.chip.Chip;
import com.google.android.material.chip.ChipGroup;
import com.google.android.material.datepicker.CalendarConstraints;
import com.google.android.material.datepicker.DateValidatorPointForward;
import com.google.android.material.datepicker.MaterialDatePicker;
import com.google.android.material.textfield.MaterialAutoCompleteTextView;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;
import com.google.android.material.timepicker.MaterialTimePicker;
import com.google.android.material.timepicker.TimeFormat;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Locale;
import java.util.TimeZone;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Écran "Publier une demande".
 *  - groupes compatibles affichés sous le groupe sanguin ;
 *  - date et heure limite ("needed_by") ;
 *  - téléphone de contact, pré-rempli depuis le profil et masqué si show_phone = false ;
 *  - photo d'ordonnance (optionnelle) envoyée dans le bucket privé "prescriptions" ;
 *  - création de la ligne dans public.requests.
 */
public class PublishRequestActivity extends AppCompatActivity {

    private static final String[] BLOOD_GROUPS = {"A+", "A-", "B+", "B-", "AB+", "AB-", "O+", "O-"};
    private static final String[] CITIES = {"Tlemcen", "Maghnia", "Remchi", "Ghazaouet", "Sebdou",
            "Sidi Bel Abbès", "Oran", "Alger"};

    // Ordonnance : assez grande pour rester lisible, assez petite pour un envoi rapide
    private static final String BUCKET = "prescriptions";
    private static final int PREVIEW_MAX_SIDE = 700;
    private static final int UPLOAD_MAX_SIDE = 1400;
    private static final int JPEG_QUALITY = 80;

    private TextInputLayout groupLayout, hospitalLayout, quantityLayout, deadlineLayout, phoneLayout;
    private MaterialAutoCompleteTextView groupInput, cityInput;
    private TextInputEditText hospitalInput, quantityInput, deadlineInput, phoneInput, messageInput;
    private TextView phoneHiddenNote;
    private ChipGroup urgencyGroup;
    private MaterialButton btnPublish;
    private ProgressBar progress;
    private TextView tvError;

    private View btnAddPrescription, previewBox;
    private ImageView ivPrescription;

    private Uri prescriptionUri = null;   // null = pas d'ordonnance
    private Calendar deadline = null;     // date et heure limite choisies
    private boolean phoneVisible = true;  // false si l'utilisateur a désactivé "Afficher mon numéro"

    private SimpleDateFormat displayFormat;   // cree dans onCreate (depend de la langue)

    private final ExecutorService executor = Executors.newSingleThreadExecutor();
    private final Handler mainHandler = new Handler(Looper.getMainLooper());

    // Sélecteur de photo du système : aucune permission à demander
    private final ActivityResultLauncher<PickVisualMediaRequest> imagePicker =
            registerForActivityResult(new ActivityResultContracts.PickVisualMedia(), uri -> {
                if (uri != null) showPrescriptionPreview(uri);
            });

    // =====================================================================
    // Les seuls points qui dépendent du code de votre amie (package core).
    // =====================================================================
    private String supabaseUrl() { return SupabaseConfig.URL; }
    private String anonKey()     { return SupabaseConfig.ANON_KEY; }
    private String accessToken() { return SessionManager.getToken(this); }
    private String currentUserId() { return SessionManager.getUserId(this); }
    // =====================================================================

    /** Toutes les données envoyées dans la table requests. */
    private static class RequestData {
        String group, hospital, city, urgency, message, neededBy, phone, prescriptionPath;
        int quantity;
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_publish_request);
        displayFormat = new SimpleDateFormat(getString(R.string.pub_date_fmt), LocaleHelper.locale(this));

        findViewById(R.id.btnBack).setOnClickListener(v -> finish());

        groupLayout = findViewById(R.id.groupLayout);
        hospitalLayout = findViewById(R.id.hospitalLayout);
        quantityLayout = findViewById(R.id.quantityLayout);
        deadlineLayout = findViewById(R.id.deadlineLayout);
        phoneLayout = findViewById(R.id.phoneLayout);
        groupInput = findViewById(R.id.groupInput);
        cityInput = findViewById(R.id.cityInput);
        hospitalInput = findViewById(R.id.hospitalInput);
        quantityInput = findViewById(R.id.quantityInput);
        deadlineInput = findViewById(R.id.deadlineInput);
        phoneInput = findViewById(R.id.phoneInput);
        phoneHiddenNote = findViewById(R.id.phoneHiddenNote);
        messageInput = findViewById(R.id.messageInput);
        urgencyGroup = findViewById(R.id.urgencyGroup);
        btnPublish = findViewById(R.id.btnPublish);
        progress = findViewById(R.id.progress);
        tvError = findViewById(R.id.tvError);
        btnAddPrescription = findViewById(R.id.btnAddPrescription);
        previewBox = findViewById(R.id.previewBox);
        ivPrescription = findViewById(R.id.ivPrescription);

        // Groupe sanguin + groupes compatibles
        groupInput.setAdapter(new ArrayAdapter<>(this, android.R.layout.simple_list_item_1, BLOOD_GROUPS));
        groupInput.setText(BLOOD_GROUPS[2], false); // B+ par défaut, comme la maquette
        groupInput.setOnItemClickListener((parent, view, position, id) -> updateCompatibility());
        updateCompatibility();

        // Ville
        cityInput.setAdapter(new ArrayAdapter<>(this, android.R.layout.simple_list_item_1, CITIES));
        cityInput.setText(CITIES[0], false);        // Tlemcen par défaut

        // Date limite : par défaut dans 24 heures
        Calendar tomorrow = Calendar.getInstance();
        tomorrow.add(Calendar.HOUR_OF_DAY, 24);
        tomorrow.set(Calendar.MINUTE, 0);
        tomorrow.set(Calendar.SECOND, 0);
        tomorrow.set(Calendar.MILLISECOND, 0);
        setDeadline(tomorrow);
        deadlineInput.setOnClickListener(v -> pickDeadline());
        deadlineLayout.setEndIconOnClickListener(v -> pickDeadline());

        styleUrgencyChips();

        // Ordonnance
        btnAddPrescription.setOnClickListener(v -> openImagePicker());
        findViewById(R.id.tvChangePrescription).setOnClickListener(v -> openImagePicker());
        findViewById(R.id.tvRemovePrescription).setOnClickListener(v -> clearPrescription());

        btnPublish.setOnClickListener(v -> onPublishClicked());

        // Téléphone et ville du profil, réglage "Afficher mon numéro"
        loadDefaultsFromProfile();
    }

    // ------------------------------------------------------------------
    // Groupes compatibles
    // ------------------------------------------------------------------

    /** Groupes dont un donneur peut donner à une personne du groupe demandé. */
    private String compatibleDonors(String recipient) {
        switch (recipient) {
            case "O-":  return "O-";
            case "O+":  return "O+, O-";
            case "A-":  return "A-, O-";
            case "A+":  return "A+, A-, O+, O-";
            case "B-":  return "B-, O-";
            case "B+":  return "B+, B-, O+, O-";
            case "AB-": return "AB-, A-, B-, O-";
            case "AB+": return getString(R.string.pub_compat_all);
            default:    return "";
        }
    }

    private void updateCompatibility() {
        String group = text(groupInput);
        String donors = compatibleDonors(group);
        groupLayout.setHelperText(donors.isEmpty() ? null
                : getString(R.string.pub_compat, LocaleHelper.ltr(group), LocaleHelper.ltr(donors)));
    }

    // ------------------------------------------------------------------
    // Date et heure limite
    // ------------------------------------------------------------------

    private void setDeadline(Calendar value) {
        deadline = value;
        deadlineInput.setText(displayFormat.format(value.getTime()));
        deadlineLayout.setError(null);
    }

    private void pickDeadline() {
        final Calendar base = deadline != null ? deadline : Calendar.getInstance();

        // Le sélecteur de date travaille en UTC à minuit : on lui donne le jour choisi en UTC
        Calendar utc = Calendar.getInstance(TimeZone.getTimeZone("UTC"));
        utc.clear();
        utc.set(base.get(Calendar.YEAR), base.get(Calendar.MONTH), base.get(Calendar.DAY_OF_MONTH));

        CalendarConstraints constraints = new CalendarConstraints.Builder()
                .setValidator(DateValidatorPointForward.now())  // pas de date passée
                .build();

        MaterialDatePicker<Long> datePicker = MaterialDatePicker.Builder.datePicker()
                .setTitleText(getString(R.string.pub_date_title))
                .setSelection(utc.getTimeInMillis())
                .setCalendarConstraints(constraints)
                .build();

        datePicker.addOnPositiveButtonClickListener(selection -> {
            Calendar picked = Calendar.getInstance(TimeZone.getTimeZone("UTC"));
            picked.setTimeInMillis(selection);
            pickTime(picked.get(Calendar.YEAR), picked.get(Calendar.MONTH),
                    picked.get(Calendar.DAY_OF_MONTH), base);
        });
        datePicker.show(getSupportFragmentManager(), "deadline_date");
    }

    private void pickTime(int year, int month, int day, Calendar base) {
        MaterialTimePicker timePicker = new MaterialTimePicker.Builder()
                .setTimeFormat(TimeFormat.CLOCK_24H)
                .setHour(base.get(Calendar.HOUR_OF_DAY))
                .setMinute(base.get(Calendar.MINUTE))
                .setTitleText(getString(R.string.pub_time_title))
                .build();

        timePicker.addOnPositiveButtonClickListener(v -> {
            Calendar result = Calendar.getInstance();
            result.clear();
            result.set(year, month, day, timePicker.getHour(), timePicker.getMinute(), 0);
            setDeadline(result);
        });
        timePicker.show(getSupportFragmentManager(), "deadline_time");
    }

    // ------------------------------------------------------------------
    // Profil : téléphone, ville, réglage "Afficher mon numéro"
    // ------------------------------------------------------------------

    private void loadDefaultsFromProfile() {
        final String token = accessToken();
        final String userId = currentUserId();
        if (token == null || token.isEmpty() || userId == null || userId.isEmpty()) return;

        executor.execute(() -> {
            String phone = "";
            String city = "";
            boolean showPhone = true; // valeur par défaut de la table user_settings

            try {
                JSONArray profiles = new JSONArray(
                        httpGet("/rest/v1/profiles?id=eq." + userId + "&select=phone,city", token));
                if (profiles.length() > 0) {
                    JSONObject p = profiles.getJSONObject(0);
                    phone = p.isNull("phone") ? "" : p.getString("phone");
                    city = p.isNull("city") ? "" : p.getString("city");
                }
            } catch (JSONException ignored) { }

            try {
                JSONArray settings = new JSONArray(
                        httpGet("/rest/v1/user_settings?user_id=eq." + userId + "&select=show_phone", token));
                if (settings.length() > 0 && !settings.getJSONObject(0).isNull("show_phone")) {
                    showPhone = settings.getJSONObject(0).getBoolean("show_phone");
                }
            } catch (JSONException ignored) { }

            final String fPhone = phone, fCity = city;
            final boolean fShowPhone = showPhone;
            mainHandler.post(() -> {
                if (isDestroyed()) return;
                phoneVisible = fShowPhone;
                if (fShowPhone) {
                    phoneLayout.setVisibility(View.VISIBLE);
                    phoneHiddenNote.setVisibility(View.GONE);
                    if (text(phoneInput).isEmpty()) phoneInput.setText(fPhone);
                } else {
                    phoneLayout.setVisibility(View.GONE);
                    phoneHiddenNote.setVisibility(View.VISIBLE);
                }
                if (!fCity.isEmpty()) cityInput.setText(fCity, false);
            });
        });
    }

    /** GET Supabase. Retourne "[]" si la lecture échoue (le formulaire reste utilisable). */
    private String httpGet(String pathAndQuery, String token) {
        HttpURLConnection conn = null;
        try {
            conn = (HttpURLConnection) new URL(supabaseUrl() + pathAndQuery).openConnection();
            conn.setRequestMethod("GET");
            conn.setConnectTimeout(15000);
            conn.setReadTimeout(15000);
            conn.setRequestProperty("apikey", anonKey());
            conn.setRequestProperty("Authorization", "Bearer " + token);
            conn.setRequestProperty("Accept", "application/json");
            int code = conn.getResponseCode();
            if (code >= 200 && code < 300) return readAll(conn.getInputStream());
        } catch (IOException ignored) {
        } finally {
            if (conn != null) conn.disconnect();
        }
        return "[]";
    }

    // ------------------------------------------------------------------
    // Ordonnance : choix, aperçu, suppression
    // ------------------------------------------------------------------

    private void openImagePicker() {
        imagePicker.launch(new PickVisualMediaRequest.Builder()
                .setMediaType(ActivityResultContracts.PickVisualMedia.ImageOnly.INSTANCE)
                .build());
    }

    private void showPrescriptionPreview(Uri uri) {
        prescriptionUri = uri;
        btnAddPrescription.setVisibility(View.GONE);
        previewBox.setVisibility(View.VISIBLE);
        tvError.setVisibility(View.GONE);

        // Réduction de l'image hors du thread principal pour ne pas bloquer l'écran
        executor.execute(() -> {
            Bitmap preview = null;
            try {
                preview = loadBitmap(uri, PREVIEW_MAX_SIDE);
            } catch (IOException ignored) { }
            final Bitmap result = preview;
            mainHandler.post(() -> {
                if (isDestroyed()) return;
                if (result == null) {
                    clearPrescription();
                    showError(getString(R.string.pub_err_unreadable));
                } else {
                    ivPrescription.setImageBitmap(result);
                }
            });
        });
    }

    private void clearPrescription() {
        prescriptionUri = null;
        ivPrescription.setImageDrawable(null);
        previewBox.setVisibility(View.GONE);
        btnAddPrescription.setVisibility(View.VISIBLE);
    }

    /** Charge l'image réduite (côté le plus long <= maxSide) et corrigée selon son orientation. */
    private Bitmap loadBitmap(Uri uri, int maxSide) throws IOException {
        BitmapFactory.Options bounds = new BitmapFactory.Options();
        bounds.inJustDecodeBounds = true;
        try (InputStream in = getContentResolver().openInputStream(uri)) {
            if (in == null) throw new IOException("Fichier introuvable");
            BitmapFactory.decodeStream(in, null, bounds);
        }
        int longest = Math.max(bounds.outWidth, bounds.outHeight);
        if (longest <= 0) throw new IOException("Image illisible");

        int sample = 1;
        while (longest / (sample * 2) >= maxSide) sample *= 2;

        BitmapFactory.Options opts = new BitmapFactory.Options();
        opts.inSampleSize = sample;
        Bitmap decoded;
        try (InputStream in = getContentResolver().openInputStream(uri)) {
            if (in == null) throw new IOException("Fichier introuvable");
            decoded = BitmapFactory.decodeStream(in, null, opts);
        }
        if (decoded == null) throw new IOException("Image illisible");

        float scale = Math.min(1f, (float) maxSide / Math.max(decoded.getWidth(), decoded.getHeight()));
        Matrix matrix = new Matrix();
        matrix.postScale(scale, scale);
        int degrees = readRotation(uri);
        if (degrees != 0) matrix.postRotate(degrees);

        Bitmap result = Bitmap.createBitmap(decoded, 0, 0, decoded.getWidth(), decoded.getHeight(), matrix, true);
        if (result != decoded) decoded.recycle();
        return result;
    }

    private int readRotation(Uri uri) {
        try (InputStream in = getContentResolver().openInputStream(uri)) {
            if (in == null) return 0;
            ExifInterface exif = new ExifInterface(in);
            switch (exif.getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)) {
                case ExifInterface.ORIENTATION_ROTATE_90:  return 90;
                case ExifInterface.ORIENTATION_ROTATE_180: return 180;
                case ExifInterface.ORIENTATION_ROTATE_270: return 270;
                default: return 0;
            }
        } catch (IOException e) {
            return 0;
        }
    }

    private byte[] compressToJpeg(Uri uri) throws IOException {
        Bitmap bitmap = loadBitmap(uri, UPLOAD_MAX_SIDE);
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        bitmap.compress(Bitmap.CompressFormat.JPEG, JPEG_QUALITY, out);
        bitmap.recycle();
        return out.toByteArray();
    }

    // ------------------------------------------------------------------
    // Formulaire
    // ------------------------------------------------------------------

    // Puces d'urgence : rouge quand elles sont sélectionnées, couleur de surface du thème sinon (clair/sombre)
    private void styleUrgencyChips() {
        int red = ContextCompat.getColor(this, R.color.pub_red);
        int text = ContextCompat.getColor(this, R.color.pub_text);
        int line = ContextCompat.getColor(this, R.color.pub_line);
        int white = 0xFFFFFFFF;
        int surface = ContextCompat.getColor(this, R.color.pub_surface);
        int[][] states = {{android.R.attr.state_checked}, {}};
        ColorStateList bg = new ColorStateList(states, new int[]{red, surface});
        ColorStateList fg = new ColorStateList(states, new int[]{white, text});
        float density = getResources().getDisplayMetrics().density;

        for (int i = 0; i < urgencyGroup.getChildCount(); i++) {
            Chip chip = (Chip) urgencyGroup.getChildAt(i);
            chip.setChipBackgroundColor(bg);
            chip.setTextColor(fg);
            chip.setCheckedIconVisible(false);
            chip.setChipStrokeColor(ColorStateList.valueOf(line));
            chip.setChipStrokeWidth(density);
        }
    }

    private String urgencyValue() {
        int id = urgencyGroup.getCheckedChipId();
        if (id == R.id.chipNormal) return "Normal";
        if (id == R.id.chipVeryUrgent) return "Très urgent";
        return "Urgent";
    }

    private static String text(TextView v) {
        CharSequence s = v.getText();
        return s == null ? "" : s.toString().trim();
    }

    private void onPublishClicked() {
        tvError.setVisibility(View.GONE);

        String group = text(groupInput);
        String city = text(cityInput);
        String hospital = text(hospitalInput);
        String message = text(messageInput);

        // --- Validation du formulaire ---
        boolean ok = true;

        if (hospital.isEmpty()) {
            hospitalLayout.setError(getString(R.string.pub_err_hospital));
            ok = false;
        } else {
            hospitalLayout.setError(null);
        }

        int quantity = 0;
        try {
            quantity = Integer.parseInt(text(quantityInput));
        } catch (NumberFormatException ignored) { }
        if (quantity < 1 || quantity > 20) {
            quantityLayout.setError(getString(R.string.pub_err_quantity));
            ok = false;
        } else {
            quantityLayout.setError(null);
        }

        if (deadline == null || deadline.getTimeInMillis() <= System.currentTimeMillis()) {
            deadlineLayout.setError(getString(R.string.pub_err_deadline));
            ok = false;
        } else {
            deadlineLayout.setError(null);
        }

        String phone = "";
        if (phoneVisible) {
            phone = com.example.bloodlink.auth.AuthRules.latinDigits(text(phoneInput)).replace(" ", "");
            if (phone.isEmpty()) {
                phoneLayout.setError(getString(R.string.pub_err_phone_required));
                ok = false;
            } else if (!phone.matches("^\\+?[0-9]{8,15}$")) {
                phoneLayout.setError(getString(R.string.pub_err_phone_invalid));
                ok = false;
            } else {
                phoneLayout.setError(null);
            }
        }

        if (group.isEmpty() || city.isEmpty()) {
            showError(getString(R.string.pub_err_group_city));
            ok = false;
        }
        if (!ok) return;

        // --- Session de l'utilisateur connecté ---
        final String token = accessToken();
        final String userId = currentUserId();
        if (token == null || token.isEmpty() || userId == null || userId.isEmpty()) {
            showError(getString(R.string.err_session_expired_dot));
            return;
        }

        // --- Données à envoyer ---
        SimpleDateFormat iso = new SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US);
        iso.setTimeZone(TimeZone.getTimeZone("UTC"));

        final RequestData data = new RequestData();
        data.group = group;
        data.hospital = hospital;
        data.city = city;
        data.urgency = urgencyValue();
        data.message = message;
        data.quantity = quantity;
        data.neededBy = iso.format(deadline.getTime());
        data.phone = phone; // vide si le numéro est masqué
        final Uri fPrescription = prescriptionUri;

        // --- Envoi (en arrière-plan) : d'abord la photo, puis la demande ---
        setLoading(true);
        executor.execute(() -> {
            String error = null;

            if (fPrescription != null) {
                try {
                    byte[] jpeg = compressToJpeg(fPrescription);
                    String path = userId + "/" + System.currentTimeMillis() + ".jpg";
                    String uploadError = uploadPrescription(token, path, jpeg);
                    if (uploadError == null) {
                        data.prescriptionPath = path;
                    } else {
                        error = getString(R.string.pub_err_rx_upload, uploadError);
                    }
                } catch (IOException e) {
                    error = getString(R.string.pub_err_rx_read);
                }
            }

            if (error == null) {
                error = sendToSupabase(token, userId, data);
            }

            final String finalError = error;
            mainHandler.post(() -> {
                if (isDestroyed()) return;
                setLoading(false);
                if (finalError == null) {
                    startActivity(new Intent(this, RequestPublishedActivity.class));
                    finish();
                } else {
                    showError(finalError);
                }
            });
        });
    }

    // ------------------------------------------------------------------
    // Réseau (Supabase Storage + REST)
    // ------------------------------------------------------------------

    /** Envoie la photo dans le bucket privé. Retourne null si OK, sinon le message d'erreur. */
    private String uploadPrescription(String token, String path, byte[] data) {
        HttpURLConnection conn = null;
        try {
            conn = (HttpURLConnection) new URL(supabaseUrl() + "/storage/v1/object/" + BUCKET + "/" + path)
                    .openConnection();
            conn.setRequestMethod("POST");
            conn.setConnectTimeout(15000);
            conn.setReadTimeout(30000);
            conn.setDoOutput(true);
            conn.setFixedLengthStreamingMode(data.length);
            conn.setRequestProperty("apikey", anonKey());
            conn.setRequestProperty("Authorization", "Bearer " + token);
            conn.setRequestProperty("Content-Type", "image/jpeg");
            conn.setRequestProperty("x-upsert", "false");

            try (OutputStream os = conn.getOutputStream()) {
                os.write(data);
            }

            int code = conn.getResponseCode();
            if (code >= 200 && code < 300) return null;
            return errorFromResponse(code, readAll(conn.getErrorStream()));
        } catch (IOException e) {
            return getString(R.string.err_no_internet_check);
        } finally {
            if (conn != null) conn.disconnect();
        }
    }

    /** Crée la demande. Retourne null si tout s'est bien passé, sinon le message d'erreur. */
    private String sendToSupabase(String token, String userId, RequestData d) {
        HttpURLConnection conn = null;
        try {
            JSONObject body = new JSONObject();
            body.put("user_id", userId);
            body.put("hospital", d.hospital);
            body.put("blood_group", d.group);
            body.put("city", d.city);
            body.put("urgency", d.urgency);
            body.put("message", d.message.isEmpty() ? JSONObject.NULL : d.message);
            body.put("status", "en_attente");
            body.put("quantity", d.quantity);
            body.put("needed_by", d.neededBy);
            if (d.phone != null && !d.phone.isEmpty()) {
                body.put("contact_phone", d.phone);
            }
            if (d.prescriptionPath != null) {
                body.put("prescription_path", d.prescriptionPath);
            }

            conn = (HttpURLConnection) new URL(supabaseUrl() + "/rest/v1/requests").openConnection();
            conn.setRequestMethod("POST");
            conn.setConnectTimeout(15000);
            conn.setReadTimeout(15000);
            conn.setDoOutput(true);
            conn.setRequestProperty("apikey", anonKey());
            conn.setRequestProperty("Authorization", "Bearer " + token);
            conn.setRequestProperty("Content-Type", "application/json");
            conn.setRequestProperty("Prefer", "return=minimal");

            try (OutputStream os = conn.getOutputStream()) {
                os.write(body.toString().getBytes(StandardCharsets.UTF_8));
            }

            int code = conn.getResponseCode();
            if (code >= 200 && code < 300) return null; // 201 Created : succès

            return errorFromResponse(code, readAll(conn.getErrorStream()));
        } catch (IOException e) {
            return getString(R.string.err_no_internet_check);
        } catch (JSONException e) {
            return getString(R.string.err_internal, e.getMessage());
        } finally {
            if (conn != null) conn.disconnect();
        }
    }

    private String errorFromResponse(int code, String raw) {
        if (code == 401) return getString(R.string.err_session_expired_dot);
        String msg = raw;
        try {
            msg = new JSONObject(raw).optString("message", raw);
        } catch (JSONException ignored) { }
        if (code == 403 || raw.contains("42501")) {
            return getString(R.string.err_rls, msg);
        }
        return getString(R.string.err_generic_code, String.valueOf(code), msg);
    }

    private static String readAll(InputStream in) throws IOException {
        if (in == null) return "";
        StringBuilder sb = new StringBuilder();
        try (BufferedReader r = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8))) {
            String line;
            while ((line = r.readLine()) != null) sb.append(line);
        }
        return sb.toString();
    }

    private void setLoading(boolean loading) {
        btnPublish.setEnabled(!loading);
        progress.setVisibility(loading ? View.VISIBLE : View.GONE);
    }

    private void showError(String message) {
        tvError.setText(message);
        tvError.setVisibility(View.VISIBLE);
    }

    @Override
    protected void onDestroy() {
        executor.shutdownNow();
        super.onDestroy();
    }
}