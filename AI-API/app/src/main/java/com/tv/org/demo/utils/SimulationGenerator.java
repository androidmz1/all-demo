package com.tv.org.demo.utils;

import java.io.InputStream;
import java.nio.charset.StandardCharsets;

/**
 * Generates simulated streaming data for testing.
 */
public class SimulationGenerator {

    /**
     * Creates an InputStream that simulates an SSE stream with fragmented delivery.
     */
    public static InputStream createSseStream() {
        // Construct SSE format data
        StringBuilder sseBuilder = new StringBuilder();
        
        String[] chunks = {
            "Markdown流式测试：\n",
            "1. 中文测试：你好世界\n",
            "2. Emoji测试：😊🚀\n",
            "3. 混合测试：English & 中文"
        };
        
        // Add a thinking process example
        String thoughtJson = "{\"thought\": \"正在思考如何回答这个问题...\\n分析中...\"}";
        sseBuilder.append("event: message\n");
        sseBuilder.append("data: ").append(thoughtJson).append("\n\n");
        
        for (String chunk : chunks) {
            String json = "{\"answer\": \"" + chunk.replace("\n", "\\n").replace("\"", "\\\"") + "\"}";
            sseBuilder.append("event: message\n");
            sseBuilder.append("data: ").append(json).append("\n\n");
        }
        
        // End signal
        sseBuilder.append("event: message_end\n");
        sseBuilder.append("data: {}\n\n");

        return createFragmentedStream(sseBuilder.toString());
    }

    /**
     * Creates a fragmented InputStream to simulate network packet fragmentation.
     */
    private static InputStream createFragmentedStream(String text) {
        final byte[] fullBytes = text.getBytes(StandardCharsets.UTF_8);

        return new InputStream() {
            private int pos = 0;

            @Override
            public int read() {
                if (pos >= fullBytes.length) return -1;
                return fullBytes[pos++] & 0xFF;
            }

            @Override
            public int read(byte[] b, int off, int len) {
                if (pos >= fullBytes.length) return -1;

                // Randomly read 1-5 bytes to simulate fragmentation
                int bytesToRead = Math.min(len, (int) (Math.random() * 5) + 1);
                bytesToRead = Math.min(bytesToRead, fullBytes.length - pos);

                if (bytesToRead <= 0) return -1;

                System.arraycopy(fullBytes, pos, b, off, bytesToRead);
                pos += bytesToRead;

                // Simulate network latency
                try {
                    Thread.sleep(20);
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                }

                return bytesToRead;
            }
        };
    }
}
