package com.example.apimgmt.util;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import java.util.Map;
import java.util.HashMap;

public class AnnotationParserTest {
    private final AnnotationParser parser = new AnnotationParser(new ObjectMapper());

    @Test
    public void testGetMappingPathAndMethod() {
        String annotations = "{\"org.springframework.web.bind.annotation.GetMapping\":{\"value\":[\"/time-template\"]}}";
        String method = parser.parseHttpMethod(annotations);
        String path = parser.extractPath(annotations, "/event-time-template/time-template");
        Assertions.assertEquals("GET", method);
        Assertions.assertEquals("/time-template", path);
    }

    @Test
    public void testRequestMappingMethodArray() {
        String annotations = "{\"org.springframework.web.bind.annotation.RequestMapping\":{\"method\":[\"POST\"],\"value\":[\"/submit\"]}}";
        String method = parser.parseHttpMethod(annotations);
        String path = parser.extractPath(annotations, "/fallback");
        Assertions.assertEquals("POST", method);
        Assertions.assertEquals("/submit", path);
    }

    @Test
    public void testUnknownMappingFallback() {
        String annotations = "{\"com.example.Custom\":{\"value\":[\"/custom\"]}}";
        String method = parser.parseHttpMethod(annotations);
        String path = parser.extractPath(annotations, "/from-url");
        Assertions.assertEquals("ANY", method);
        Assertions.assertEquals("/custom", path);
    }

    @Test
    public void testMapInputGetMapping() {
        Map<String, Object> map = new HashMap<>();
        map.put("org.springframework.web.bind.annotation.GetMapping", Map.of("value", new String[]{"/m-map"}));
        String method = parser.parseHttpMethod(map);
        String path = parser.extractPath(map, "/u-map");
        Assertions.assertEquals("GET", method);
        Assertions.assertEquals("/m-map", path);
    }

    @Test
    public void testRequestMappingWithoutMethodIsAny() {
        String annotations = "{\"org.springframework.web.bind.annotation.RequestMapping\":{\"value\":[\"/no-method\"]}}";
        String method = parser.parseHttpMethod(annotations);
        String path = parser.extractPath(annotations, "/fallback");
        Assertions.assertEquals("ANY", method);
        Assertions.assertEquals("/no-method", path);
    }

    @Test
    public void testNoValueUsesUrlPath() {
        String annotations = "{\"org.springframework.web.bind.annotation.GetMapping\":{}}";
        String method = parser.parseHttpMethod(annotations);
        String path = parser.extractPath(annotations, "/from-url");
        Assertions.assertEquals("GET", method);
        Assertions.assertEquals("/from-url", path);
    }
}
