package com.example.bloodlink.auth;

import com.example.bloodlink.core.SupabaseConfig;

import okhttp3.OkHttpClient;
import retrofit2.Retrofit;
import retrofit2.converter.gson.GsonConverterFactory;

/** Client Retrofit pour AuthApi. Utilise la meme URL / cle anon que le reste de l'app (core/SupabaseConfig). */
public final class AuthClient {
    private static AuthApi api;
    private AuthClient() {}

    public static synchronized AuthApi api() {
        if (api == null) {
            OkHttpClient client = new OkHttpClient.Builder()
                    .addInterceptor(chain -> chain.proceed(chain.request().newBuilder()
                            .header("apikey", SupabaseConfig.ANON_KEY)
                            .build()))
                    .build();
            String base = SupabaseConfig.URL.endsWith("/") ? SupabaseConfig.URL : SupabaseConfig.URL + "/";
            api = new Retrofit.Builder()
                    .baseUrl(base)
                    .client(client)
                    .addConverterFactory(GsonConverterFactory.create())
                    .build()
                    .create(AuthApi.class);
        }
        return api;
    }
}
