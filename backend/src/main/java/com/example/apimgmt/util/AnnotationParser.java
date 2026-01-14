package com.example.apimgmt.util;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.Iterator;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;

@Component
@RequiredArgsConstructor
public class AnnotationParser {
    private final ObjectMapper objectMapper;

    public String parseHttpMethod(Object annotations) {
        Map<String, Object> map = normalize(annotations);
        if (map != null) {
            for (String key : map.keySet()) {
                String k = key.toLowerCase(Locale.ROOT);
                if (k.endsWith("getmapping")) return "GET";
                if (k.endsWith("postmapping")) return "POST";
                if (k.endsWith("putmapping")) return "PUT";
                if (k.endsWith("deletemapping")) return "DELETE";
                if (k.endsWith("requestmapping")) {
                    Object node = map.get(key);
                    String method = parseRequestMappingMethod(node);
                    if (method != null) return method;
                }
            }
            return "ANY";
        }
        String s = asString(annotations);
        if (s != null) {
            String l = s.toLowerCase(Locale.ROOT);
            if (l.contains("getmapping")) return "GET";
            if (l.contains("postmapping")) return "POST";
            if (l.contains("putmapping")) return "PUT";
            if (l.contains("deletemapping")) return "DELETE";
            if (l.contains("requestmapping")) {
                if (l.contains("get")) return "GET";
                if (l.contains("post")) return "POST";
                if (l.contains("put")) return "PUT";
                if (l.contains("delete")) return "DELETE";
            }
            return "ANY";
        }
        return "ANY";
    }

    public String extractPath(Object annotations, String urlPath) {
        Map<String, Object> map = normalize(annotations);
        if (map != null) {
            for (Map.Entry<String, Object> entry : map.entrySet()) {
                Object node = entry.getValue();
                String value0 = findValueFirst(node);
                if (value0 != null) {
                    return normalizePath(value0);
                }
            }
        }
        if (urlPath != null && !urlPath.isBlank()) {
            return normalizePath(urlPath);
        }
        return "/";
    }

    private String parseRequestMappingMethod(Object node) {
        try {
            JsonNode jsonNode = objectMapper.valueToTree(node);
            JsonNode methodNode = jsonNode.get("method");
            if (methodNode != null && methodNode.isArray() && methodNode.size() > 0) {
                for (Iterator<JsonNode> it = methodNode.elements(); it.hasNext(); ) {
                    String m = it.next().asText();
                    String val = m.toUpperCase(Locale.ROOT);
                    if (val.contains("GET")) return "GET";
                    if (val.contains("POST")) return "POST";
                    if (val.contains("PUT")) return "PUT";
                    if (val.contains("DELETE")) return "DELETE";
                }
            }
        } catch (Exception ignored) {}
        return null;
    }

    private String findValueFirst(Object node) {
        try {
            JsonNode jsonNode = objectMapper.valueToTree(node);
            JsonNode valueNode = jsonNode.get("value");
            if (valueNode != null && valueNode.isArray() && valueNode.size() > 0) {
                return valueNode.get(0).asText();
            }
        } catch (Exception ignored) {}
        return null;
    }

    private Map<String, Object> normalize(Object annotations) {
        if (annotations == null) return null;
        if (annotations instanceof Map<?, ?> m) {
            return (Map<String, Object>) m;
        }
        String s = asString(annotations);
        if (s != null) {
            try {
                return objectMapper.readValue(s, new TypeReference<Map<String, Object>>() {});
            } catch (Exception ignored) {
                return null;
            }
        }
        return null;
    }

    private String asString(Object annotations) {
        if (annotations == null) return null;
        if (annotations instanceof String) return (String) annotations;
        return Optional.ofNullable(annotations).map(Object::toString).orElse(null);
    }

    private String normalizePath(String p) {
        if (p == null || p.isBlank()) return "/";
        String s = p.trim();
        if (!s.startsWith("/")) s = "/" + s;
        return s.replaceAll("//+", "/");
    }
}
