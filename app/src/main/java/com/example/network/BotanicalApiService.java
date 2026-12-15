package com.example.network;

import okhttp3.ResponseBody;
import retrofit2.Call;
import retrofit2.http.GET;
import retrofit2.http.Headers;
import retrofit2.http.Path;

/**
 * Assignment 4 - REST Web Service Interface (Retrofit):
 * Queries Wikimedia Botanical REST API for real-time plant species profiles.
 * Fully testable via Postman (see FloraLog_Postman_Collection.json).
 */
public interface BotanicalApiService {

    String BASE_URL = "https://en.wikipedia.org/api/rest_v1/";

    @Headers({
            "Accept: application/json",
            "User-Agent: FloraLogAndroidApp/1.0 (Academic Botanical Project)"
    })
    @GET("page/summary/{title}")
    Call<ResponseBody> getPlantSummary(@Path("title") String title);
}
