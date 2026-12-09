package com.motopulse.app.data;

import android.util.Log;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.google.gson.JsonParser;
import com.motopulse.app.BuildConfig;
import com.motopulse.app.domain.ChatMessage;
import com.motopulse.app.domain.ChatReply;
import com.motopulse.app.domain.HealthInput;
import com.motopulse.app.domain.HealthJson;
import com.motopulse.app.util.Constants;

import java.io.IOException;
import java.io.InterruptedIOException;
import java.net.Inet4Address;
import java.net.InetAddress;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.TimeUnit;

import okhttp3.Dns;
import okhttp3.MediaType;
import okhttp3.OkHttpClient;
import okhttp3.Protocol;
import okhttp3.Request;
import okhttp3.RequestBody;
import okhttp3.Response;

final class GeminiHealthClient {
    static final GeminiHealthClient INSTANCE = new GeminiHealthClient();

    private GeminiHealthClient() {}

    private final OkHttpClient client = new OkHttpClient.Builder()
            .protocols(Collections.singletonList(Protocol.HTTP_1_1))
            .dns(hostname -> {
                List<InetAddress> addresses = new ArrayList<>(Dns.SYSTEM.lookup(hostname));
                addresses.sort((a, b) -> Boolean.compare(b instanceof Inet4Address, a instanceof Inet4Address));
                return addresses;
            })
            .connectTimeout(15, TimeUnit.SECONDS)
            .writeTimeout(15, TimeUnit.SECONDS)
            .readTimeout(60, TimeUnit.SECONDS)
            .followRedirects(false)
            .retryOnConnectionFailure(false)
            .build();

    HealthJson.Result estimate(HealthInput input) throws IOException {
        Request request = request(body(input));
        for (int attempt = 0; ; attempt++) {
            String response = execute(request).body();
            try {
                return HealthJson.parse(answer(response), input);
            } catch (IOException exception) {
                if (attempt >= Constants.GEMINI_MAX_JSON_RETRIES) {
                    throw exception;
                }
            }
        }
    }

    ChatReply chat(String instruction, List<ChatMessage> history) throws IOException {
        String payload;
        try {
            payload = chatBody(instruction, history);
        } catch (IllegalArgumentException exception) {
            throw new GeminiRequestException(0, GeminiRequestException.Kind.INVALID_REQUEST);
        }
        Log.d("MotoPulse", "Sending Gemini chat model=" + Constants.GEMINI_MODEL + " payloadChars=" + payload.length());
        GeminiResponse response = execute(request(payload));
        try {
            return ChatReply.parse(answer(response.body()));
        } catch (IOException exception) {
            throw new GeminiRequestException(response.code(), GeminiRequestException.Kind.INVALID_RESPONSE);
        }
    }

    private static Request request(String body) throws IOException {
        if (BuildConfig.GEMINI_API_KEY.trim().isEmpty()) {
            throw new GeminiRequestException(0, GeminiRequestException.Kind.ACCESS);
        }
        return new Request.Builder()
                .url(Constants.GEMINI_MODELS_URL + Constants.GEMINI_MODEL + ":generateContent")
                .header("x-goog-api-key", BuildConfig.GEMINI_API_KEY)
                .post(RequestBody.create(body, MediaType.get(Constants.GEMINI_RESPONSE_MIME_TYPE)))
                .build();
    }

    private GeminiResponse execute(Request request) throws IOException {
        int maxRetries = 2;
        for (int attempt = 0; attempt <= maxRetries; attempt++) {
            int code = 0;
            try (Response response = client.newCall(request).execute()) {
                code = response.code();
                if ((code == 503 || code == 429) && attempt < maxRetries) {
                    Thread.sleep(1500L * (attempt + 1));
                    continue;
                }
                if (!response.isSuccessful()) {
                    throw GeminiRequestException.fromHttp(code);
                }
                if (response.body() == null) {
                    throw new GeminiRequestException(code, GeminiRequestException.Kind.INVALID_RESPONSE);
                }
                return new GeminiResponse(code, response.body().string());
            } catch (InterruptedException exception) {
                Thread.currentThread().interrupt();
                throw new GeminiRequestException(code, GeminiRequestException.Kind.CONNECTION);
            } catch (InterruptedIOException exception) {
                Log.e("MotoPulse", "Detail timeout: " + exception.getMessage(), exception);
                throw new GeminiRequestException(code, GeminiRequestException.Kind.TIMEOUT);
            } catch (GeminiRequestException exception) {
                throw exception;
            } catch (IOException exception) {
                Log.e("MotoPulse", "Detail IO error: " + exception.getMessage(), exception);
                throw new GeminiRequestException(code, GeminiRequestException.Kind.CONNECTION);
            }
        }
        throw GeminiRequestException.fromHttp(503);
    }

    private record GeminiResponse(int code, String body) {}

    static String chatBody(String instruction, List<ChatMessage> history) {
        if (instruction == null || instruction.trim().isEmpty()) {
            throw new IllegalArgumentException("Missing system instruction");
        }
        JsonObject root = new JsonObject();
        root.add("systemInstruction", content(instruction));
        JsonArray contents = new JsonArray();
        String previousRole = "";
        int start = Math.max(0, history.size() - Constants.GEMINI_CHAT_MESSAGE_LIMIT);
        for (int index = start; index < history.size(); index++) {
            ChatMessage message = history.get(index);
            if (message == null || message.text() == null || message.text().trim().isEmpty()) {
                continue;
            }
            String role = message.fromUser() ? "user" : "model";
            if (contents.isEmpty() && !message.fromUser()) {
                continue;
            }
            JsonObject entry = content(message.text().trim());
            if (role.equals(previousRole)) {
                contents.get(contents.size() - 1).getAsJsonObject()
                        .getAsJsonArray("parts").addAll(entry.getAsJsonArray("parts"));
            } else {
                entry.addProperty("role", role);
                contents.add(entry);
                previousRole = role;
            }
        }
        if (!"user".equals(previousRole)) {
            throw new IllegalArgumentException("Expected a final user message");
        }
        root.add("contents", contents);
        root.add("generationConfig", generationConfig(Constants.GEMINI_CHAT_RESPONSE_MIME_TYPE, false));
        return root.toString();
    }

    private static String body(HealthInput input) {
        JsonObject root = new JsonObject();
        root.add("systemInstruction", content(Constants.GEMINI_HEALTH_INSTRUCTION + "\n"
                + Constants.GEMINI_HEALTH_SCHEMA_INSTRUCTION.replace("{drive}",
                input.name(com.motopulse.app.domain.Component.DRIVE))));
        JsonArray contents = new JsonArray();
        JsonObject user = content(input.prompt());
        user.addProperty("role", "user");
        contents.add(user);
        root.add("contents", contents);
        root.add("generationConfig", generationConfig(Constants.GEMINI_RESPONSE_MIME_TYPE, false));
        return root.toString();
    }

    private static JsonObject generationConfig(String responseMimeType, boolean enableThinking) {
        JsonObject config = new JsonObject();
        config.addProperty("temperature", Constants.GEMINI_TEMPERATURE);
        config.addProperty("responseMimeType", responseMimeType);
        if (enableThinking) {
            JsonObject thinking = new JsonObject();
            thinking.addProperty("thinkingLevel", Constants.GEMINI_THINKING_LEVEL);
            config.add("thinkingConfig", thinking);
        }
        return config;
    }

    private static JsonObject content(String text) {
        JsonObject part = new JsonObject();
        part.addProperty("text", text);
        JsonArray parts = new JsonArray();
        parts.add(part);
        JsonObject content = new JsonObject();
        content.add("parts", parts);
        return content;
    }

    private static String answer(String body) throws IOException {
        try {
            JsonObject candidate = JsonParser.parseString(body).getAsJsonObject()
                    .getAsJsonArray("candidates").get(0).getAsJsonObject();
            if (!"STOP".equals(candidate.get("finishReason").getAsString())) {
                throw new IOException("Incomplete Gemini answer");
            }
            StringBuilder text = new StringBuilder();
            for (var part : candidate.getAsJsonObject("content").getAsJsonArray("parts")) {
                JsonObject object = part.getAsJsonObject();
                if (object.has("text") && (!object.has("thought") || !object.get("thought").getAsBoolean())) {
                    text.append(object.get("text").getAsString());
                }
            }
            return text.toString();
        } catch (JsonParseException | IllegalStateException | NullPointerException
                 | UnsupportedOperationException | IndexOutOfBoundsException exception) {
            throw new IOException("Invalid Gemini envelope", exception);
        }
    }
}