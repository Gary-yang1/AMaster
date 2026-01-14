package com.example.apimgmt.neo4j;

import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import org.neo4j.driver.Driver;
import org.neo4j.driver.AuthTokens;
import org.neo4j.driver.GraphDatabase;
import org.neo4j.driver.Record;
import org.neo4j.driver.Session;
import org.neo4j.driver.Value;
import org.neo4j.driver.Values;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;

@Component
@RequiredArgsConstructor
public class Neo4jClient {
    private final Driver driver;
    private final ObjectMapper objectMapper;

    public List<Row> queryEndpoints() {
        String cypher = "MATCH (SOURCE:Method {IS_ENDPOINT:TRUE}) " +
                "RETURN SOURCE.ANNOTATIONS as annotations, SOURCE.CLASSNAME as className, SOURCE.URL_PATH as urlPath, SOURCE.NAME0 as name0";
        try (Session session = driver.session()) {
            return session.executeRead(tx -> {
                List<Record> records = tx.run(cypher, Values.EmptyMap).list();
                List<Row> rows = new ArrayList<>(records.size());
                for (Record record : records) {
                    Value ann = record.get("annotations");
                    Object annotationsObj = ann.isNull() ? null : ann.asObject();
                    String className = record.get("className").isNull() ? null : record.get("className").asString();
                    String urlPath = record.get("urlPath").isNull() ? null : record.get("urlPath").asString();
                    String name0 = record.get("name0").isNull() ? null : record.get("name0").asString();
                    rows.add(new Row(annotationsObj, className, urlPath, name0));
                }
                return rows;
            });
        }
    }

    public List<Row> queryEndpointsWithConfig(String uri, String username, String password) {
        Driver tempDriver = GraphDatabase.driver(uri, AuthTokens.basic(username, password));
        try (Session session = tempDriver.session()) {
            String cypher = "MATCH (SOURCE:Method {IS_ENDPOINT:TRUE}) " +
                    "RETURN SOURCE.ANNOTATIONS as annotations, SOURCE.CLASSNAME as className, SOURCE.URL_PATH as urlPath, SOURCE.NAME0 as name0";
            List<Record> records = session.executeRead(tx -> tx.run(cypher, Values.EmptyMap).list());
            List<Row> rows = new ArrayList<>(records.size());
            for (Record record : records) {
                Value ann = record.get("annotations");
                Object annotationsObj = ann.isNull() ? null : ann.asObject();
                String className = record.get("className").isNull() ? null : record.get("className").asString();
                String urlPath = record.get("urlPath").isNull() ? null : record.get("urlPath").asString();
                String name0 = record.get("name0").isNull() ? null : record.get("name0").asString();
                rows.add(new Row(annotationsObj, className, urlPath, name0));
            }
            return rows;
        } finally {
            tempDriver.close();
        }
    }

    public String toJson(Object obj) {
        if (obj == null) return null;
        try {
            if (obj instanceof String s) return s;
            return objectMapper.writeValueAsString(obj);
        } catch (Exception e) {
            return String.valueOf(obj);
        }
    }

    public record Row(Object annotations, String className, String urlPath, String name0) {}
}
