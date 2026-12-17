package com.example.bloodlink.core;

import com.example.bloodlink.core.models.*;

import java.util.List;
import java.util.Map;

import okhttp3.RequestBody;
import retrofit2.Call;
import retrofit2.http.*;

/** Toutes les routes Supabase (REST). Les filtres s'ecrivent "eq.<valeur>". */
public interface SupabaseApi {

    // ---- Auth (utilise par AuthHelper ; reutilisable par le collegue du login)
    @POST("auth/v1/token?grant_type=password")
    Call<LoginResponse> login(@Body Map<String, Object> body);   // {email, password}

    @POST("auth/v1/signup")
    Call<LoginResponse> signUp(@Body Map<String, Object> body);  // {email, password, data:{...}}

    @POST("auth/v1/recover")
    Call<Void> recover(@Body Map<String, Object> body);

    @POST("auth/v1/verify")
    Call<LoginResponse> verifyCode(@Body Map<String, Object> body);

    @retrofit2.http.PUT("auth/v1/user")
    Call<Void> setPassword(@retrofit2.http.Header("Authorization") String bearer, @Body Map<String, Object> body);

    // ---- Profil
    @GET("rest/v1/profiles?select=*")
    Call<List<Profile>> getProfile(@Query("id") String idEq);

    @PATCH("rest/v1/profiles")
    Call<Void> updateProfile(@Query("id") String idEq, @Body Map<String, Object> body);

    // ---- Mes demandes
    @GET("rest/v1/requests?select=*&order=created_at.desc")
    Call<List<RequestItem>> getMyRequests(@Query("user_id") String userIdEq);

    @PATCH("rest/v1/requests")
    Call<Void> updateRequest(@Query("id") String idEq, @Body Map<String, Object> body);

    @DELETE("rest/v1/requests")
    Call<Void> deleteRequest(@Query("id") String idEq);

    // ---- Historique
    @GET("rest/v1/donations?select=*&order=donated_at.desc")
    Call<List<Donation>> getMyDonations(@Query("donor_id") String donorIdEq);

    // ---- Parametres
    @GET("rest/v1/user_settings?select=*")
    Call<List<UserSettings>> getSettings(@Query("user_id") String userIdEq);

    @PATCH("rest/v1/user_settings")
    Call<Void> updateSettings(@Query("user_id") String userIdEq, @Body Map<String, Object> body);

    @POST("rest/v1/rpc/delete_my_account")
    Call<Void> deleteAccount(@Body Map<String, Object> empty);

    // ---- Support
    @POST("rest/v1/support_messages")
    Call<Void> sendSupport(@Body Map<String, Object> body);

    // ---- Photo de profil (Storage)
    @Headers("x-upsert: true")
    @POST("storage/v1/object/avatars/{path}")
    Call<Void> uploadAvatar(@Path(value = "path", encoded = true) String path, @Body RequestBody body);

    // =====================================================================
    // ROUTES POUR LES COLLEGUES (Accueil, Recherche, Publier, Notifications)
    // Filtres a passer dans la Map : "blood_group" -> "eq.O+", "city" -> "eq.Tlemcen", "status" -> "eq.en_attente"
    // Pas de filtre : passer new HashMap<>()
    // =====================================================================
    @POST("rest/v1/requests")
    Call<Void> createRequest(@Body Map<String, Object> body);

    @GET("rest/v1/requests?select=*&order=created_at.desc&limit=50")
    Call<List<RequestItem>> getRequests(@QueryMap Map<String, String> filters);

    @GET("rest/v1/profiles?select=id,first_name,last_name,phone,blood_group,city,avatar_url,is_available&is_available=eq.true&limit=100")
    Call<List<Profile>> searchDonors(@QueryMap Map<String, String> filters);

    @POST("rest/v1/request_responses")
    Call<Void> respondToRequest(@Body Map<String, Object> body);   // {"request_id": "..."} (409 = deja repondu)

    @GET("rest/v1/notifications?select=*&order=created_at.desc&limit=100")
    Call<List<Notification>> getNotifications(@Query("user_id") String userIdEq);

    @PATCH("rest/v1/notifications")
    Call<Void> markNotificationRead(@Query("id") String idEq, @Body Map<String, Object> body);   // {"is_read": true}

    // "Tout marquer comme lu" : user_id -> "eq.<uid>", is_read -> "eq.false", corps {"is_read": true}
    @PATCH("rest/v1/notifications")
    Call<Void> markAllNotificationsRead(@Query("user_id") String userIdEq, @Query("is_read") String isReadEq,
                                        @Body Map<String, Object> body);

    // Donneurs interesses par MA demande (fonction SQL interested_donors) : corps {"p_request_id": "<uuid>"}
    @POST("rest/v1/rpc/interested_donors")
    Call<List<InterestedDonor>> interestedDonors(@Body Map<String, Object> body);

    @POST("rest/v1/rpc/public_profile")
    Call<List<InterestedDonor>> publicProfile(@Body Map<String, Object> body);   // {"p_user": "<uuid>"}

    @POST("rest/v1/rpc/send_message")
    Call<Void> sendMessage(@Body Map<String, Object> body);

    // L'auteur accepte un donneur : {"p_request_id": "...", "p_donor_id": "..."} (fonction SQL accept_donor)
    @POST("rest/v1/rpc/accept_donor")
    Call<Void> acceptDonor(@Body Map<String, Object> body);

    // L'auteur termine sa demande : enregistre les dons + remercie les donneurs acceptes (fonction SQL complete_request)
    @POST("rest/v1/rpc/complete_request")
    Call<Void> completeRequest(@Body Map<String, Object> body);   // {"p_request_id": "..."}
}