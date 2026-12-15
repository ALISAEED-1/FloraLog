package com.example.network;

import java.util.concurrent.TimeUnit;

import okhttp3.OkHttpClient;
import okhttp3.logging.HttpLoggingInterceptor;
import retrofit2.Retrofit;

/**
 * Singleton Retrofit + OkHttp client for FloraLog's REST Web Services module.
 */
public final class BotanicalApiClient {

    private static volatile BotanicalApiService instance;

    private BotanicalApiClient() {}

    public static BotanicalApiService getService() {
        if (instance == null) {
            synchronized (BotanicalApiClient.class) {
                if (instance == null) {
                    HttpLoggingInterceptor logger = new HttpLoggingInterceptor();
                    logger.setLevel(HttpLoggingInterceptor.Level.BASIC);

                    OkHttpClient client = new OkHttpClient.Builder()
                            .addInterceptor(logger)
                            .connectTimeout(15, TimeUnit.SECONDS)
                            .readTimeout(15, TimeUnit.SECONDS)
                            .build();

                    Retrofit retrofit = new Retrofit.Builder()
                            .baseUrl(BotanicalApiService.BASE_URL)
                            .client(client)
                            .build();

                    instance = retrofit.create(BotanicalApiService.class);
                }
            }
        }
        return instance;
    }
}
