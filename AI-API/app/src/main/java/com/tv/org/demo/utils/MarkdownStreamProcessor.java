package com.tv.org.demo.utils;

import android.os.Handler;
import android.os.Looper;
import android.util.Log;

import org.json.JSONException;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * 处理流式Markdown输出的工具类。
 * 重点解决中文编码和字符截断问题，以及 SSE 格式解析。
 */
public class MarkdownStreamProcessor {

    private static final String TAG = "MarkdownStreamProcessor";
    private final ExecutorService executorService = Executors.newSingleThreadExecutor();
    private final Handler mainHandler = new Handler(Looper.getMainLooper());

    public interface StreamCallback {
        void onChunkReceived(String fullText);
        void onThoughtReceived(String thought); // 新增：回调思考过程
        void onError(Throwable t);
        void onComplete();
    }

    /**
     * 读取输入流并逐步回调内容。
     * 适用于纯文本流 (Raw Stream)。
     */
    public void processStream(InputStream inputStream, StreamCallback callback) {
        executorService.submit(() -> {
            StringBuilder fullContent = new StringBuilder();
            try (BufferedReader reader = new BufferedReader(new InputStreamReader(inputStream, StandardCharsets.UTF_8))) {
                char[] buffer = new char[1024];
                int charsRead;
                while ((charsRead = reader.read(buffer)) != -1) {
                    String chunk = new String(buffer, 0, charsRead);
                    fullContent.append(chunk);
                    String currentText = fullContent.toString();
                    mainHandler.post(() -> callback.onChunkReceived(currentText));
                }
                mainHandler.post(callback::onComplete);
            } catch (IOException e) {
                Log.e(TAG, "Error reading stream", e);
                mainHandler.post(() -> callback.onError(e));
            }
        });
    }

    /**
     * 解析 Server-Sent Events (SSE) 格式的流。
     * 只处理 event: message 的数据，并提取 data 中的 answer 字段。
     * 当遇到 event: message_end 时结束。
     */
    public void processSseStream(InputStream inputStream, StreamCallback callback) {
        executorService.submit(() -> {
            StringBuilder fullContent = new StringBuilder();
            StringBuilder fullThought = new StringBuilder(); // 用于累积思考内容

            try (BufferedReader reader = new BufferedReader(new InputStreamReader(inputStream, StandardCharsets.UTF_8))) {
                
                String line;
                String currentEvent = null;
                StringBuilder currentData = new StringBuilder();

                while ((line = reader.readLine()) != null) {
                    // Log.d(TAG, "Read line: " + line); // Debug logging

                    // 空行表示一个 Event Block 结束，开始处理
                    if (line.isEmpty()) {
                        // 如果收到数据但没有 currentEvent，根据 SSE 规范默认为 "message"
                        String effectiveEvent = (currentEvent == null) ? "message" : currentEvent;
                        
                        Log.d(TAG, "Processing block - Event: " + effectiveEvent + ", Data length: " + currentData.length());
                        
                        if ("message".equals(effectiveEvent)) {
                            String jsonData = currentData.toString();
                            if (!jsonData.isEmpty()) {
                                try {
                                    // 解析 JSON 并提取 answer 字段
                                    JSONObject jsonObject = new JSONObject(jsonData);
                                    
                                    // 1. 处理思考内容 (thought)
                                    // 常见的字段名有: thought, reasoning, thinking_content 等，这里优先尝试 thought
                                    if (jsonObject.has("thought")) {
                                        String thoughtChunk = jsonObject.getString("thought");
                                        if (thoughtChunk != null && !thoughtChunk.isEmpty()) {
                                            fullThought.append(thoughtChunk);
                                            String currentThought = fullThought.toString();
                                            mainHandler.post(() -> callback.onThoughtReceived(currentThought));
                                        }
                                    }
                                    
                                    // 2. 处理正文内容 (answer)
                                    if (jsonObject.has("answer")) {
                                        String answer = jsonObject.getString("answer");
                                        Log.d(TAG, "Extracted answer chunk: " + answer);
                                        fullContent.append(answer);
                                        
                                        String currentText = fullContent.toString();
                                        mainHandler.post(() -> callback.onChunkReceived(currentText));
                                    } else {
                                        Log.w(TAG, "No 'answer' field in JSON: " + jsonData);
                                    }
                                } catch (JSONException e) {
                                    Log.e(TAG, "Error parsing JSON data: " + jsonData, e);
                                }
                            }
                        } else if ("message_end".equals(effectiveEvent)) {
                            Log.i(TAG, "Received message_end event");
                            // 结束信号
                            mainHandler.post(callback::onComplete);
                            return; // 退出循环，结束任务
                        } else {
                            Log.d(TAG, "Ignoring event: " + effectiveEvent);
                        }
                        
                        // 重置状态
                        currentEvent = null;
                        currentData.setLength(0);
                        continue;
                    }

                    // 解析字段
                    if (line.startsWith("event:")) {
                        currentEvent = line.substring(6).trim();
                    } else if (line.startsWith("data:")) {
                        // data 可能有多行，需要拼接
                        currentData.append(line.substring(5).trim());
                    }
                }
                
                // 流结束了但没有收到 message_end 的情况（或者 message_end 是最后一个块但后面没有空行？）
                // 通常 SSE 规范要求块以空行结束，但为了健壮性，这里可以检查一下最后的状态
                // 不过既然已经在 message_end 处理了 return，这里通常是异常断开或普通结束
                // 如果没有明确收到 message_end，也可以视为结束
                mainHandler.post(callback::onComplete);

            } catch (IOException e) {
                Log.e(TAG, "Error reading SSE stream", e);
                mainHandler.post(() -> callback.onError(e));
            }
        });
    }
}
