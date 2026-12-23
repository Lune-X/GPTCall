package org.example;

import io.javalin.Javalin;
import okhttp3.*;
import org.json.JSONArray;
import org.json.JSONObject;

import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;

import java.io.IOException;

public class OpenAIServer {

    // Read the AI/ML API credential from the environment, never from source.
    private static final String API_KEY = System.getenv("AIML_API_KEY");
    private static final String GPT_API_URL = "https://api.aimlapi.com/chat/completions";

    public static void main(String[] args) {
        if (API_KEY == null || API_KEY.isBlank()) {
            throw new IllegalStateException("Set AIML_API_KEY before starting OpenAIServer.");
        }

        // 创建Javalin服务器
        Javalin app = Javalin.create().start(7000);

        // 设置一个GET请求，处理GPT API的调用
        app.get("/gpt", ctx -> {
            String prompt = ctx.queryParam("prompt");
            if (prompt == null || prompt.isEmpty()) {
                ctx.status(400).result("Missing 'prompt' parameter");
                return;
            }

            // 对 prompt 进行 URL 解码
            String decodedPrompt = URLDecoder.decode(prompt, StandardCharsets.UTF_8.toString());
            System.out.println("收到的 prompt: " + decodedPrompt);

            try {
                String gptResponse = callGPTAPI(decodedPrompt);
                ctx.result(gptResponse);
            } catch (IOException e) {
                ctx.status(500).result("Error calling GPT API: " + e.getMessage());
                System.err.println("API 调用失败: " + e.getMessage());  // 打印错误信息
            }
        });
    }

    // 调用GPT API的封装方法
    private static String callGPTAPI(String prompt) throws IOException {
        OkHttpClient client = new OkHttpClient();

        // 构造GPT请求体
        JSONObject jsonBody = new JSONObject();
        jsonBody.put("model", "gpt-4");
        jsonBody.put("messages", new JSONArray().put(new JSONObject().put("role", "user").put("content", prompt)));
        jsonBody.put("temperature", 0.7);

        // 创建HTTP请求
        RequestBody body = RequestBody.create(jsonBody.toString(), MediaType.get("application/json; charset=utf-8"));
        Request request = new Request.Builder()
                .url(GPT_API_URL)
                .post(body)
                .addHeader("Authorization", "Bearer " + API_KEY)
                .build();

        // 发送请求并获取响应
        Response response = client.newCall(request).execute();
        if (!response.isSuccessful()) {
            throw new IOException("Unexpected code " + response);
        }

        // 解析响应并提取GPT的回答
        String responseBody = response.body().string();
        JSONObject responseJson = new JSONObject(responseBody);
        JSONArray choices = responseJson.getJSONArray("choices");
        return choices.getJSONObject(0).getJSONObject("message").getString("content").trim();
    }
}

