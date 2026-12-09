package com.motopulse.app.domain;

import java.io.IOException;

public record ChatReply(String text) {
    public static ChatReply parse(String response) throws IOException {
        if (response == null || response.trim().isEmpty()) {
            throw new IOException("Empty chat reply");
        }
        return new ChatReply(response.trim());
    }
}
