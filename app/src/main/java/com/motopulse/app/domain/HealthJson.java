package com.motopulse.app.domain;

import com.google.gson.Strictness;
import com.google.gson.stream.JsonReader;
import com.google.gson.stream.JsonToken;

import java.io.IOException;
import java.io.StringReader;
import java.text.BreakIterator;
import java.util.Collections;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

public final class HealthJson {
    private HealthJson() {}

    public record Result(Map<Component, HealthEstimate> components, String summary) {}

    public static Result parse(String json, HealthInput input) throws IOException {
        try (JsonReader reader = new JsonReader(new StringReader(json))) {
            reader.setStrictness(Strictness.STRICT);
            Map<Component, HealthEstimate> components = new EnumMap<>(Component.class);
            String summary = null;
            boolean sawComponents = false;
            reader.beginObject();
            while (reader.hasNext()) {
                switch (reader.nextName()) {
                    case "components" -> {
                        require(!sawComponents);
                        sawComponents = true;
                        reader.beginArray();
                        while (reader.hasNext()) {
                            readComponent(reader, input, components);
                        }
                        reader.endArray();
                    }
                    case "summary" -> {
                        require(summary == null);
                        summary = readText(reader);
                    }
                    default -> throw new IOException("Unknown response field");
                }
            }
            reader.endObject();
            require(reader.peek() == JsonToken.END_DOCUMENT && summary != null
                    && components.size() == Component.values().length);
            BreakIterator sentences = BreakIterator.getSentenceInstance(Locale.forLanguageTag("id"));
            sentences.setText(summary);
            int count = 0;
            while (sentences.next() != BreakIterator.DONE) {
                require(++count <= 3);
            }
            return new Result(Collections.unmodifiableMap(components), summary);
        } catch (IllegalStateException | NumberFormatException exception) {
            throw new IOException("Invalid analysis response", exception);
        }
    }

    private static void readComponent(JsonReader reader, HealthInput input,
            Map<Component, HealthEstimate> components) throws IOException {
        Map<String, String> fields = new HashMap<>();
        reader.beginObject();
        while (reader.hasNext()) {
            String field = reader.nextName();
            require(!fields.containsKey(field));
            switch (field) {
                case "name", "status", "advice" -> fields.put(field, readText(reader));
                case "health_percent", "remaining_km" -> {
                    require(reader.peek() == JsonToken.NUMBER);
                    fields.put(field, reader.nextString());
                }
                default -> throw new IOException("Unknown component field");
            }
        }
        reader.endObject();
        require(fields.size() == 5 && fields.get("health_percent").matches("0|[1-9][0-9]*"));
        int percent = Integer.parseInt(fields.get("health_percent"));
        double remaining = Double.parseDouble(fields.get("remaining_km"));
        require(percent <= 100 && Double.isFinite(remaining) && remaining >= 0);
        HealthEstimate estimate = new HealthEstimate(percent, remaining, fields.get("advice"));
        require(estimate.status().name().toLowerCase(Locale.ROOT).equals(fields.get("status")));
        for (Component component : Component.values()) {
            if (input.name(component).equals(fields.get("name"))) {
                require(components.putIfAbsent(component, estimate) == null);
                return;
            }
        }
        throw new IOException("Unknown component");
    }

    private static String readText(JsonReader reader) throws IOException {
        require(reader.peek() == JsonToken.STRING);
        String value = reader.nextString().trim();
        require(!value.isEmpty());
        return value;
    }

    private static void require(boolean condition) throws IOException {
        if (!condition) {
            throw new IOException("Invalid analysis schema");
        }
    }
}
