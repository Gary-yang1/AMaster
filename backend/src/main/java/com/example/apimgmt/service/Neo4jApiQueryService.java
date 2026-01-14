package com.example.apimgmt.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import org.neo4j.driver.Driver;
import org.neo4j.driver.Record;
import org.neo4j.driver.Session;
import org.neo4j.driver.Value;
import org.neo4j.driver.Values;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class Neo4jApiQueryService {
    private final Driver driver;
    private final ObjectMapper objectMapper;

    public List<Neo4jApiRow> queryEndpoints() {
        String cypher = "MATCH (SOURCE:Method {IS_ENDPOINT:TRUE}) RETURN SOURCE.ANNOTATIONS AS annotations, SOURCE.CLASSNAME AS classname, SOURCE.URL_PATH AS urlPath";
        try (Session session = driver.session()) {
            return session.executeRead(tx -> {
                List<Record> records = tx.run(cypher, Values.EmptyMap).list();
                List<Neo4jApiRow> rows = new ArrayList<>(records.size());
                for (Record record : records) {
                    String classname = record.get("classname").isNull() ? null : record.get("classname").asString();
                    String urlPath = record.get("urlPath").isNull() ? null : record.get("urlPath").asString();
                    String annotationsJson = toJson(record.get("annotations"));
                    rows.add(new Neo4jApiRow(annotationsJson, classname, urlPath));
                }
                return rows;
            });
        }
    }

    private String toJson(Value value) {
        if (value == null || value.isNull()) {
            return null;
        }
        try {
            Object obj = value.asObject();
            if (obj instanceof Map<?, ?> map) {
                return objectMapper.writeValueAsString(map);
            }
            return objectMapper.writeValueAsString(obj);
        } catch (Exception e) {
            return value.toString();
        }
    }

    public record Neo4jApiRow(String annotationsJson, String classname, String urlPath) {
    }
}

