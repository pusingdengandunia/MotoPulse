package com.motopulse.app.data;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.motopulse.app.domain.ChatMessage;
import com.motopulse.app.domain.ChatReply;
import com.motopulse.app.util.Constants;

import org.junit.Test;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertThrows;

public final class MechanicRequestTest {
    @Test public void sendsOnlyRecentMessagesAndKeepsContextInSystemInstruction() {
        List<ChatMessage> history = new ArrayList<>();
        for (int index = 0; index < Constants.GEMINI_CHAT_MESSAGE_LIMIT + 3; index++) {
            history.add(new ChatMessage(index % 2 == 0, "pesan-" + index));
        }
        String context = "Motor: Honda Vario 125 (matic)\nOdometer: 12480 km";
        JsonObject request = JsonParser.parseString(GeminiHealthClient.chatBody(context, history))
                .getAsJsonObject();
        assertEquals(context, text(request.getAsJsonObject("systemInstruction"), 0));
        var messages = request.getAsJsonArray("contents");
        assertEquals(9, messages.size());
        assertEquals("user", messages.get(0).getAsJsonObject().get("role").getAsString());
        assertEquals("pesan-4", text(messages.get(0).getAsJsonObject(), 0));
        assertEquals("pesan-12", text(messages.get(8).getAsJsonObject(), 0));
        assertFalse(messages.toString().contains("Odometer"));
    }

    @Test public void retainsConsecutiveUserMessagesAsSeparatePartsWithinLimit() {
        var request = JsonParser.parseString(GeminiHealthClient.chatBody("konteks", List.of(
                new ChatMessage(true, "pertama"), new ChatMessage(true, "kedua")))).getAsJsonObject();
        var messages = request.getAsJsonArray("contents");
        assertEquals(1, messages.size());
        assertEquals("kedua", text(messages.get(0).getAsJsonObject(), 1));
    }

    @Test public void omitsBlankTurnsAndUsesPlainTextForGeneration() {
        var request = JsonParser.parseString(GeminiHealthClient.chatBody("konteks", List.of(
                new ChatMessage(false, "jawaban lama"), new ChatMessage(true, "  "),
                new ChatMessage(true, " Halo "), new ChatMessage(false, ""),
                new ChatMessage(false, "Jawaban"), new ChatMessage(true, "Pertanyaan")))).getAsJsonObject();
        var contents = request.getAsJsonArray("contents");
        assertEquals(3, contents.size());
        assertEquals("user", contents.get(0).getAsJsonObject().get("role").getAsString());
        assertEquals("model", contents.get(1).getAsJsonObject().get("role").getAsString());
        assertEquals("user", contents.get(2).getAsJsonObject().get("role").getAsString());
        assertEquals("Halo", text(contents.get(0).getAsJsonObject(), 0));
        assertEquals("Jawaban", text(contents.get(1).getAsJsonObject(), 0));
        assertEquals("text/plain", request.getAsJsonObject("generationConfig").get("responseMimeType").getAsString());
    }

    @Test public void rejectsEmptyHistoryAndHistoryThatEndsWithModel() {
        assertThrows(IllegalArgumentException.class, () -> GeminiHealthClient.chatBody("konteks", List.of()));
        assertThrows(IllegalArgumentException.class, () -> GeminiHealthClient.chatBody("konteks",
                List.of(new ChatMessage(true, "Pertanyaan"), new ChatMessage(false, "Jawaban"))));
    }

    @Test public void acceptsPlainTextAndRejectsBlankReplies() throws IOException {
        assertEquals("Cek busi di bengkel.", ChatReply.parse(" Cek busi di bengkel. ").text());
        assertThrows(IOException.class, () -> ChatReply.parse("  "));
    }

    @Test public void mapsHttpFailuresWithoutIncludingServerPayload() {
        assertEquals(GeminiRequestException.Kind.INVALID_REQUEST, GeminiRequestException.fromHttp(400).kind());
        assertEquals(GeminiRequestException.Kind.ACCESS, GeminiRequestException.fromHttp(403).kind());
        assertEquals(GeminiRequestException.Kind.MODEL, GeminiRequestException.fromHttp(404).kind());
        GeminiRequestException quota = GeminiRequestException.fromHttp(429);
        assertEquals(429, quota.httpCode());
        assertEquals(GeminiRequestException.Kind.QUOTA, quota.kind());
        assertEquals("rate limit or quota exceeded", quota.getMessage());
        assertEquals(GeminiRequestException.Kind.SERVER, GeminiRequestException.fromHttp(503).kind());
        assertEquals(GeminiRequestException.Kind.TIMEOUT, GeminiRequestException.fromHttp(504).kind());
    }

    private static String text(JsonObject content, int index) {
        return content.getAsJsonArray("parts").get(index).getAsJsonObject().get("text").getAsString();
    }
}
