package com.example.bloodlink.core;

import android.content.Context;

import java.io.IOException;

import com.example.bloodlink.auth.SessionRefresher;

import okhttp3.Interceptor;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.Response;
import okhttp3.logging.HttpLoggingInterceptor;
import retrofit2.Retrofit;
import retrofit2.converter.gson.GsonConverterFactory;

public class SupabaseClient {
    private static SupabaseApi api;

    private static int priorCount(Response r) {
        int n = 0;
        while ((r = r.priorResponse()) != null) n++;
        return n;
    }

    public static synchronized SupabaseApi api(Context context) {
        if (api == null) {
            final Context app = context.getApplicationContext();
            Interceptor auth = new Interceptor() {
                @Override public Response intercept(Chain chain) throws IOException {
                    String token = SessionManager.getToken(app);
                    Request.Builder rb = chain.request().newBuilder()
                            .header("apikey", SupabaseConfig.ANON_KEY);
                    // le jeton de l'utilisateur n'est envoye que s'il est connecte
                    if (token != null) rb.header("Authorization", "Bearer " + token);
                    Request r = rb.build();
                    return chain.proceed(r);
                }
            };
            HttpLoggingInterceptor log = new HttpLoggingInterceptor();
            log.setLevel(HttpLoggingInterceptor.Level.BASIC);
            OkHttpClient client = new OkHttpClient.Builder()
                    .addInterceptor(auth)
                    .addInterceptor(log)
                    // 401 = jeton expire : on le renouvelle une fois puis on rejoue la requete
                    .authenticator((route, response) -> {
                        if (response.request().url().encodedPath().contains("/auth/v1/")) return null;
                        if (priorCount(response) >= 1) return null;
                        String fresh = SessionRefresher.renew(app, response.request().header("Authorization"));
                        if (fresh == null) return null;
                        return response.request().newBuilder().header("Authorization", "Bearer " + fresh).build();
                    })
                    .build();
            String baseUrl = SupabaseConfig.URL.endsWith("/") ? SupabaseConfig.URL : SupabaseConfig.URL + "/";
            api = new Retrofit.Builder()
                    .baseUrl(baseUrl)
                    .client(client)
                    .addConverterFactory(GsonConverterFactory.create())
                    .build().create(SupabaseApi.class);
        }
        return api;
    }
}
