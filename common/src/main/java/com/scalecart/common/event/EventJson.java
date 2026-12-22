package com.scalecart.common.event;

import com.fasterxml.jackson.databind.ObjectMapper;

public final class EventJson {
    private static final ObjectMapper OM = new ObjectMapper();
    private EventJson() {}
    public static String write(Object e) {
        try {
            return OM.writeValueAsString(e);
        } catch (Exception ex) {
            throw new IllegalStateException("Cannot serialize event", ex);
        }
    }
    public static<T> T read(String json, Class<T> type) {
        try {
            return OM.readValue(json, type);
        } catch (Exception ex) {
            throw new IllegalArgumentException("Cannot parse event: " + json, ex);
        }
    }
}
