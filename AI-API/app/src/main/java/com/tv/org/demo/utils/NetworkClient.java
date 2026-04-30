package com.tv.org.demo.utils;

import okhttp3.Callback;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.RequestBody;
import java.util.concurrent.TimeUnit;

import java.util.HashMap;

/**
 * Handles network requests for the AI API.
 */
public class NetworkClient {

    private static NetworkClient instance;
    private final OkHttpClient okHttpClient;

    private NetworkClient() {
        // Configure OkHttp with extended timeouts for streaming
        this.okHttpClient = new OkHttpClient.Builder()
                .connectTimeout(30, TimeUnit.SECONDS)
                .readTimeout(180, TimeUnit.SECONDS) // 3 minutes for long-running streams
                .writeTimeout(30, TimeUnit.SECONDS)
                .build();
    }

    public static synchronized NetworkClient getInstance() {
        if (instance == null) {
            instance = new NetworkClient();
        }
        return instance;
    }

    public void startChatStream(String query, String user, Callback callback) {
        Msg mess = new Msg();
        HashMap<String, Object> hashMap = new HashMap<>();
        hashMap.put("inputs", mess);
        hashMap.put("query", query);
        hashMap.put("response_mode", "streaming");
        hashMap.put("user", user);

        RequestBody body = MRequestBody.getRequestBodyObj(hashMap);
        String url = "https://stalk.smartcolink.com:16002/v1/chat-messages";

        Request request = new Request.Builder()
                .addHeader("Authorization", "Bearer app-aszrXirjX5qHlp1NS0iU7qAW")
                .addHeader("Content-Type", "application/json")
                .addHeader("Accept", "text/event-stream")
                .url(url)
                .post(body)
                .build();
        okHttpClient.newCall(request).enqueue(callback);
    }
}
