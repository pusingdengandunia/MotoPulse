package com.motopulse.app.data;

import java.io.IOException;

public final class GeminiRequestException extends IOException {
    public enum Kind {
        INVALID_REQUEST("invalid request"),
        ACCESS("API access unavailable"),
        MODEL("model unavailable"),
        QUOTA("rate limit or quota exceeded"),
        SERVER("upstream service unavailable"),
        TIMEOUT("request timed out"),
        CONNECTION("network or TLS connection failed"),
        INVALID_RESPONSE("empty, blocked, or malformed response");

        private final String description;

        Kind(String description) {
            this.description = description;
        }
    }

    private final int httpCode;
    private final Kind kind;

    GeminiRequestException(int httpCode, Kind kind) {
        super(kind.description);
        this.httpCode = httpCode;
        this.kind = kind;
    }

    static GeminiRequestException fromHttp(int code) {
        Kind kind = switch (code) {
            case 401, 403 -> Kind.ACCESS;
            case 404 -> Kind.MODEL;
            case 408, 504 -> Kind.TIMEOUT;
            case 429 -> Kind.QUOTA;
            default -> code >= 500 ? Kind.SERVER : Kind.INVALID_REQUEST;
        };
        return new GeminiRequestException(code, kind);
    }

    public int httpCode() { return httpCode; }
    public Kind kind() { return kind; }
}
