package com.motopulse.app.data;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.google.gson.JsonParser;
import com.motopulse.app.BuildConfig;
import com.motopulse.app.domain.HealthInput;
import com.motopulse.app.domain.HealthJson;
import com.motopulse.app.util.Constants;

import java.io.IOException;
import java.util.concurrent.TimeUnit;

import okhttp3.MediaType;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.RequestBody;
import okhttp3.Response;

final class GeminiHealthClient {
    private final OkHttpClient client = new OkHttpClient.Builder()
            .callTimeout(Constants.GEMINI_TIMEOUT_MILLIS, TimeUnit.MILLISECONDS)
            .followRedirects(false)
            .retryOnConnectionFailure(false)
            .build();

    HealthJson.Result estimate(HealthInput input) throws IOException {
        if (BuildConfig.GEMINI_API_KEY.trim().isEmpty()) {
            throw new IOException("Gemini key unavailable");
        }
        Request request = new Request.Builder()
                .url(Constants.GEMINI_MODELS_URL + Constants.GEMINI_MODEL + ":generateContent")
                .header("x-goog-api-key", BuildConfig.GEMINI_API_KEY)
                .post(RequestBody.create(body(input), MediaType.get(Constants.GEMINI_RESPONSE_MIME_TYPE)))
                .build();
        for (int attempt = 0; ; attempt++) {
            String responseText;
            try (Response response = client.newCall(request).execute()) {
                if (!response.isSuccessful() || response.body() == null) {
                    throw new IOException("Gemini request unsuccessful");
                }
                responseText = response.body().string();
            }
            try {
                return HealthJson.parse(answer(responseText), input);
            } catch (IOException exception) {
                if (attempt >= Constants.GEMINI_MAX_JSON_RETRIES) {
                    throw exception;
                }
            }
        }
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
        JsonObject config = new JsonObject();
        config.addProperty("temperature", Constants.GEMINI_TEMPERATURE);
        config.addProperty("responseMimeType", Constants.GEMINI_RESPONSE_MIME_TYPE);
        JsonObject thinking = new JsonObject();
        thinking.addProperty("thinkingLevel", Constants.GEMINI_THINKING_LEVEL);
        config.add("thinkingConfig", thinking);
        root.add("generationConfig", config);
        return root.toString();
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
