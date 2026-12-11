package com.example.bloodlink.auth;

import com.example.bloodlink.core.models.LoginResponse;

import java.util.Map;

import retrofit2.Call;
import retrofit2.http.Body;
import retrofit2.http.Header;
import retrofit2.http.POST;
import retrofit2.http.PUT;

/**
 * Routes d'authentification Supabase (module Connexion / Inscription).
 * Fichier SEPARE de core/SupabaseApi.java pour ne pas modifier le code de Dounia (pas de conflit au merge).
 */
public interface AuthApi {

    @POST("auth/v1/token?grant_type=password")
    Call<LoginResponse> login(@Body Map<String, Object> body);          // {email, password}

    @POST("auth/v1/token?grant_type=refresh_token")
    Call<LoginResponse> refresh(@Body Map<String, Object> body);        // {refresh_token}

    @POST("auth/v1/signup")
    Call<LoginResponse> signUp(@Body Map<String, Object> body);         // {email, password, data:{...}}

    @PUT("auth/v1/user")
    Call<Void> updatePassword(@Header("Authorization") String bearer,
                              @Body Map<String, Object> body);          // {password}
}
