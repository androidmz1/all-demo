package com.tv.org.demo;

import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;

import com.tv.org.demo.utils.MarkdownStreamProcessor;
import com.tv.org.demo.utils.NetworkClient;
import com.tv.org.demo.utils.SimulationGenerator;

import java.io.IOException;
import java.io.InputStream;

import io.noties.markwon.Markwon;
import okhttp3.Call;
import okhttp3.Callback;
import okhttp3.Response;
import okhttp3.ResponseBody;

public class MainActivity extends AppCompatActivity {

    private TextView tvMarkdown;
    private TextView tvThinking;
    private Button btnStart;
    private Button btnNetwork;
    private Markwon markwon;
    private final MarkdownStreamProcessor streamProcessor = new MarkdownStreamProcessor();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);
        
        initViews();
        initUtils();
        setupListeners();
    }

    private void initViews() {
        tvMarkdown = findViewById(R.id.tv_markdown_content);
        tvThinking = findViewById(R.id.tv_thinking_process);
        btnStart = findViewById(R.id.btn_start_stream);
        btnNetwork = findViewById(R.id.btn_network_stream);
    }

    private void initUtils() {
        markwon = Markwon.create(this);
    }

    private void setupListeners() {
        btnStart.setOnClickListener(v -> startSimulation());
        btnNetwork.setOnClickListener(v -> startNetworkStream());
    }

    private void startSimulation() {
        prepareUIForStream();
        processStream(SimulationGenerator.createSseStream());
    }

    private void startNetworkStream() {
        prepareUIForStream();
//        String query = "帮我介绍一下人参,多输入一点言语字";
        String query = "头痛，能吃人参吗";
        String user = "zj--TV_SMARTBOX_PRO";

        NetworkClient.getInstance().startChatStream(query, user, new Callback() {
            @Override
            public void onFailure(@NonNull Call call, @NonNull IOException e) {
                runOnUiThread(() -> {
                    Toast.makeText(MainActivity.this, "网络请求失败: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                    resetButtons();
                });
            }

            @Override
            public void onResponse(@NonNull Call call, @NonNull Response response) throws IOException {
                if (!response.isSuccessful()) {
                    runOnUiThread(() -> {
                        Toast.makeText(MainActivity.this, "服务器错误: " + response.code(), Toast.LENGTH_SHORT).show();
                        resetButtons();
                    });
                    return;
                }
                ResponseBody body = response.body();
                if (body == null) {
                    runOnUiThread(() -> {
                        Toast.makeText(MainActivity.this, "响应体为空", Toast.LENGTH_SHORT).show();
                        resetButtons();
                    });
                    return;
                }
                processStream(body.byteStream());
            }
        });
    }

    private void prepareUIForStream() {
        tvMarkdown.setText("");
        tvThinking.setText("");
        tvThinking.setVisibility(View.GONE);
        btnStart.setEnabled(false);
        btnNetwork.setEnabled(false);
    }

    private void processStream(InputStream inputStream) {
        streamProcessor.processSseStream(inputStream, new MarkdownStreamProcessor.StreamCallback() {
            @Override
            public void onChunkReceived(String fullText) {
                runOnUiThread(() -> markwon.setMarkdown(tvMarkdown, fullText));
            }

            @Override
            public void onThoughtReceived(String thought) {
                runOnUiThread(() -> {
                    if (tvThinking.getVisibility() != View.VISIBLE) {
                        tvThinking.setVisibility(View.VISIBLE);
                    }
                    tvThinking.setText(thought);
                });
            }

            @Override
            public void onError(Throwable t) {
                runOnUiThread(() -> {
                    Toast.makeText(MainActivity.this, "Error: " + t.getMessage(), Toast.LENGTH_SHORT).show();
                    resetButtons();
                });
            }

            @Override
            public void onComplete() {
                runOnUiThread(() -> {
                    Toast.makeText(MainActivity.this, "流式输出完成", Toast.LENGTH_SHORT).show();
                    resetButtons();
                });
            }
        });
    }

    private void resetButtons() {
        btnStart.setEnabled(true);
        btnNetwork.setEnabled(true);
    }
}
