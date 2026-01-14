package com.example.apimgmt.service;

import com.example.apimgmt.dto.ApiEndpointResp;
import com.example.apimgmt.entity.ApiEndpointEntity;
import com.example.apimgmt.entity.TagRuleEntity;
import com.example.apimgmt.entity.SubsystemEntity;
import com.example.apimgmt.exception.NotFoundException;
import com.example.apimgmt.repository.ApiEndpointRepository;
import com.example.apimgmt.analyzer.HandlerParamTypeResolverAsm;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.List;
import java.util.Map;
import java.util.HashMap;
import java.util.Locale;
import java.util.Optional;
import com.example.apimgmt.neo4j.Neo4jClient;
import com.example.apimgmt.service.TagRuleService;
import com.example.apimgmt.util.AnnotationParser;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import com.example.apimgmt.dto.PageResult;

@Service
@RequiredArgsConstructor
@Slf4j
public class ApiSyncService {
    private final SubsystemService subsystemService;
    private final ApiEndpointRepository apiEndpointRepository;
    private final Neo4jClient neo4jClient;
    private final AnnotationParser annotationParser;
    private final TagRuleService tagRuleService;
    @Value("${app.analyzer.jars-dir:data/jars}")
    private String jarsRootDir;

    @Transactional
    public int syncSubsystemApis(Long subsystemId) {
        SubsystemEntity subsystem = subsystemService.findEntity(subsystemId);
        List<Neo4jClient.Row> rows = neo4jClient.queryEndpoints();
        return syncApis(subsystem, rows);
    }

    @Transactional
    public int syncSubsystemApis(Long subsystemId, String filter) {
        SubsystemEntity subsystem = subsystemService.findEntity(subsystemId);
        List<Neo4jClient.Row> rows = neo4jClient.queryEndpoints();
        if (filter != null && !filter.isBlank()) {
            String f = filter.toLowerCase(Locale.ROOT);
            rows = rows.stream().filter(r -> {
                String cls = r.className() == null ? "" : r.className().toLowerCase(Locale.ROOT);
                String url = r.urlPath() == null ? "" : r.urlPath().toLowerCase(Locale.ROOT);
                String n0 = r.name0() == null ? "" : r.name0().toLowerCase(Locale.ROOT);
                return cls.contains(f) || url.contains(f) || n0.contains(f);
            }).toList();
        }
        return syncApis(subsystem, rows);
    }

    @Transactional
    public int syncSubsystemApis(Long subsystemId, String uri, String username, String password) {
        SubsystemEntity subsystem = subsystemService.findEntity(subsystemId);
        List<Neo4jClient.Row> rows = neo4jClient.queryEndpointsWithConfig(uri, username, password);
        return syncApis(subsystem, rows);
    }

    @Transactional
    public int syncSubsystemApis(Long subsystemId, String uri, String username, String password, String filter) {
        SubsystemEntity subsystem = subsystemService.findEntity(subsystemId);
        List<Neo4jClient.Row> rows = neo4jClient.queryEndpointsWithConfig(uri, username, password);
        if (filter != null && !filter.isBlank()) {
            String f = filter.toLowerCase(Locale.ROOT);
            rows = rows.stream().filter(r -> {
                String cls = r.className() == null ? "" : r.className().toLowerCase(Locale.ROOT);
                String url = r.urlPath() == null ? "" : r.urlPath().toLowerCase(Locale.ROOT);
                String n0 = r.name0() == null ? "" : r.name0().toLowerCase(Locale.ROOT);
                return cls.contains(f) || url.contains(f) || n0.contains(f);
            }).toList();
        }
        return syncApis(subsystem, rows);
    }
    private int syncApis(SubsystemEntity subsystem, List<Neo4jClient.Row> rows) {
        List<ApiEndpointEntity> existingList = apiEndpointRepository.findBySubsystem_Id(subsystem.getId());
        Map<String, ApiEndpointEntity> existingMap = new HashMap<>();
        for (ApiEndpointEntity e : existingList) {
            existingMap.put(e.getHttpMethod() + "::" + e.getFullPath(), e);
        }

        int upserted = 0;
        for (Neo4jClient.Row row : rows) {
            String annotationJson = neo4jClient.toJson(row.annotations());
            String httpMethod = annotationParser.parseHttpMethod(row.annotations());
            String path = annotationParser.extractPath(row.annotations(), row.urlPath());
            String fullPath = buildFullPath(subsystem, path);
            String signature = httpMethod + "::" + fullPath;

            ApiEndpointEntity e;
            if (existingMap.containsKey(signature)) {
                e = existingMap.get(signature);
                existingMap.remove(signature);
            } else {
                e = new ApiEndpointEntity();
                e.setSubsystem(subsystem);
                e.setHttpMethod(httpMethod);
                e.setFullPath(fullPath);
            }

            e.setPath(path);
            e.setControllerClass(row.className());
            e.setAnnotationJson(annotationJson);
            e.setSourceUrlPath(row.urlPath());
            
            // Fix name0 if it is just a method name
            String n0 = row.name0();
            if (n0 != null && !n0.contains("#") && !n0.contains(".") && row.className() != null) {
                n0 = row.className() + "#" + n0;
            }
            e.setName0(n0);
            
            apiEndpointRepository.save(e);
            upserted++;
        }

        // Delete stale entries
        if (!existingMap.isEmpty()) {
            apiEndpointRepository.deleteAll(existingMap.values());
        }

        return upserted;
    }

    @Transactional
    public int scanParamsForSubsystem(Long subsystemId) {
        SubsystemEntity subsystem = subsystemService.findEntity(subsystemId);
        List<ApiEndpointEntity> endpoints = apiEndpointRepository.findBySubsystem_Id(subsystemId);
        if (endpoints.isEmpty()) {
            return 0;
        }
        
        Path jarsDir;
        if (subsystem.getJarPath() != null && !subsystem.getJarPath().isBlank()) {
            jarsDir = Paths.get(subsystem.getJarPath()).getParent();
        } else {
            jarsDir = Paths.get(jarsRootDir, String.valueOf(subsystemId));
        }
        
        // Ensure directory exists
        if (!java.nio.file.Files.exists(jarsDir)) {
             log.warn("Jars directory does not exist: {}", jarsDir);
             return 0;
        }

        log.info("Scanning params for subsystem {} in dir {}", subsystemId, jarsDir);

        List<TagRuleEntity> rules = tagRuleService.listEnabledEntities();
        int updated = 0;
        for (ApiEndpointEntity e : endpoints) {
            String name0 = e.getName0();
            if (name0 == null || name0.isBlank()) {
                continue;
            }
            String handler = toHandler(name0);
            try {
                // If controllerClass is present, use it to construct handler more reliably if name0 is just methodName
                if (e.getControllerClass() != null && !e.getControllerClass().isBlank()) {
                     // Check if name0 already contains class
                     // Logic fix: The previous logic might double-append class name if name0 contains part of it but not fully, 
                     // or if name0 is something like "com.pkg.Class#method" and controllerClass is "com.pkg.Class".
                     // Let's be smarter.
                     
                     String cls = e.getControllerClass();
                     if (!name0.startsWith(cls)) {
                         // If name0 doesn't start with class name, assume it's just method name or partial
                         // But we must handle if name0 is "SimpleClass#method" while cls is "com.pkg.SimpleClass"
                         
                         if (!name0.contains(cls)) {
                              // If name0 has NO overlap with full class name, force prepend
                              // But wait, user said "com.ruoyi...#SysUserOnlineController#list"
                              // This implies name0 WAS "SysUserOnlineController#list" and cls was "com.ruoyi..."
                              // And we did cls + "#" + name0.
                              
                              // If name0 already looks like a class#method (has #), maybe we should just use it if it looks qualified?
                              // Or if name0 is "ShortClass#method", we want "com.pkg.ShortClass#method".
                              
                              if (name0.contains("#")) {
                                  // name0 has #. e.g. "SysUserOnlineController#list"
                                  // cls is "com.ruoyi.web.controller.monitor.SysUserOnlineController"
                                  
                                  String[] parts = name0.split("#");
                                  if (parts.length == 2) {
                                      String n0Cls = parts[0];
                                      String n0Method = parts[1];
                                      if (cls.endsWith(n0Cls)) {
                                          // Perfect match suffix. Use cls + method
                                          handler = cls + "#" + n0Method;
                                      } else {
                                          // No obvious match. 
                                          // Maybe name0 is fully qualified already? "com.other.Class#method"
                                          // Trust name0 if it looks long? No, cls is usually more reliable from neo4j.
                                          // Let's trust cls + method name from name0.
                                          handler = cls + "#" + n0Method;
                                      }
                                  }
                              } else {
                                  // name0 has no #. Assume it is method name.
                                  handler = cls + "#" + name0;
                              }
                         }
                     } else {
                         // name0 starts with cls. e.g. "com.pkg.Class#method". Perfect.
                         handler = name0;
                     }
                } else {
                    // No controller class. Fallback to name0 parsing
                    // handler is already set by toHandler(name0)
                }

                // If handler format is Class#Method, try to find the Class
                // Some frameworks (e.g. Neo4j scanner) might produce Class.Method instead of #
                if (!handler.contains("#") && handler.contains(".")) {
                     int lastDot = handler.lastIndexOf('.');
                     handler = handler.substring(0, lastDot) + "#" + handler.substring(lastDot + 1);
                }

                // Remove parameters if present (e.g. method(String) -> method)
                int paramStart = handler.indexOf('(');
                if (paramStart > 0) {
                    handler = handler.substring(0, paramStart);
                }
                
                log.debug("Resolving handler: {}", handler);
                List<HandlerParamTypeResolverAsm.MethodSig> sigs =
                        HandlerParamTypeResolverAsm.resolve(jarsDir.toString(), handler);
                if (sigs.isEmpty()) {
                    log.debug("No signatures found for handler: {}", handler);
                    // Fallback: try searching without package prefix if resolution failed
                    if (handler.contains(".")) {
                        String simpleName = handler.substring(handler.lastIndexOf('.') + 1);
                        if (simpleName.contains("#")) { // Ensure it still has method part
                             // This is risky as it might match wrong class, but worth a try for debugging/best-effort
                             // log.debug("Trying fallback resolution with simple name: {}", simpleName);
                             // sigs = HandlerParamTypeResolverAsm.resolve(jarsDir.toString(), simpleName);
                        }
                    }
                    if (sigs.isEmpty()) continue;
                }
                HandlerParamTypeResolverAsm.MethodSig sig = sigs.get(0);
                List<String> types = !sig.genericParamTypes.isEmpty() ? sig.genericParamTypes : sig.paramTypes;
                List<String> paramNames = sig.paramNames != null ? sig.paramNames : null;
                List<String> combined = new java.util.ArrayList<>();
                if (paramNames != null && paramNames.size() == types.size()) {
                    for (int i = 0; i < types.size(); i++) {
                        String t = types.get(i);
                        String n = paramNames.get(i);
                        if (n == null || n.isBlank()) {
                            combined.add(t);
                        } else {
                            combined.add(t + " " + n);
                        }
                    }
                } else {
                    combined.addAll(types);
                }
                String joined = String.join(", ", combined);
                log.debug("Found types for {}: {}", handler, joined);
                e.setParamTypes(joined);
                
                // Merge existing tags
                String newTags = generateTags(types, rules);
                if (newTags != null) {
                    if (e.getTags() == null || e.getTags().isBlank()) {
                         e.setTags(newTags);
                    } else {
                         // Simple merge avoiding duplicates
                         String[] existing = e.getTags().split(",");
                         java.util.Set<String> set = new java.util.HashSet<>();
                         for (String s : existing) set.add(s.trim());
                         for (String s : newTags.split(",")) set.add(s.trim());
                         e.setTags(String.join(",", set));
                    }
                }
                
                apiEndpointRepository.save(e);
                updated++;
            } catch (Exception ex) {
                log.error("Error resolving handler: {}", handler, ex);
            }
        }
        log.info("Scanned {} endpoints, updated {}", endpoints.size(), updated);
        return updated;
    }

    @Transactional
    public ApiEndpointResp updateTags(Long id, String tags) {
        ApiEndpointEntity entity = apiEndpointRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("API endpoint not found: " + id));
        entity.setTags(tags);
        ApiEndpointEntity saved = apiEndpointRepository.save(entity);
        ApiEndpointResp resp = new ApiEndpointResp();
        resp.setId(saved.getId());
        resp.setSubsystemId(saved.getSubsystem().getId());
        resp.setClassname(saved.getControllerClass());
        resp.setUrlPath(saved.getSourceUrlPath());
        resp.setAnnotationsJson(saved.getAnnotationJson());
        resp.setHttpMethod(saved.getHttpMethod());
        resp.setFullPath(saved.getFullPath());
        resp.setName0(saved.getName0());
        resp.setParamTypes(saved.getParamTypes());
        resp.setTags(saved.getTags());
        return resp;
    }

    private String toHandler(String name0) {
        int idx = name0.lastIndexOf('.');
        if (idx <= 0 || idx == name0.length() - 1) {
            return name0;
        }
        String cls = name0.substring(0, idx);
        String method = name0.substring(idx + 1);
        return cls + "#" + method;
    }

    private String generateTags(List<String> paramTypes, List<TagRuleEntity> rules) {
        if (paramTypes == null || paramTypes.isEmpty() || rules == null || rules.isEmpty()) {
            return null;
        }
        java.util.Set<String> result = new java.util.LinkedHashSet<>();
        for (String t : paramTypes) {
            String lowerType = t == null ? "" : t.toLowerCase(Locale.ROOT);
            for (TagRuleEntity rule : rules) {
                if (!rule.isEnabled()) {
                    continue;
                }
                String patterns = rule.getPatterns();
                if (patterns == null || patterns.isBlank()) {
                    continue;
                }
                String[] parts = patterns.split(",");
                for (String p : parts) {
                    String pattern = p.trim().toLowerCase(Locale.ROOT);
                    if (pattern.isEmpty()) {
                        continue;
                    }
                    if (lowerType.contains(pattern)) {
                        result.add(rule.getLabel());
                        break;
                    }
                }
            }
        }
        if (result.isEmpty()) {
            return null;
        }
        return String.join(",", result);
    }

    @Transactional(readOnly = true)
    public List<ApiEndpointResp> listBySubsystem(Long subsystemId) {
        return apiEndpointRepository.findBySubsystem_Id(subsystemId).stream().map(e -> {
            ApiEndpointResp resp = new ApiEndpointResp();
            resp.setId(e.getId());
            resp.setSubsystemId(e.getSubsystem().getId());
            resp.setClassname(e.getControllerClass());
            resp.setUrlPath(e.getSourceUrlPath());
            resp.setAnnotationsJson(e.getAnnotationJson());
            resp.setHttpMethod(e.getHttpMethod());
            resp.setFullPath(e.getFullPath());
            resp.setName0(e.getName0());
            resp.setParamTypes(e.getParamTypes());
            resp.setTags(e.getTags());
            return resp;
        }).toList();
    }

    @Transactional(readOnly = true)
    public PageResult<ApiEndpointResp> pageBySubsystem(Long subsystemId, String method, String keyword, String tag, String paramName, Pageable pageable) {
        Page<ApiEndpointEntity> page;
        if (keyword == null) keyword = "";
        page = apiEndpointRepository.searchBySubsystem(subsystemId, method, keyword, tag, paramName, pageable);
        List<ApiEndpointResp> records = page.getContent().stream().map(e -> {
            ApiEndpointResp resp = new ApiEndpointResp();
            resp.setId(e.getId());
            resp.setSubsystemId(e.getSubsystem().getId());
            resp.setClassname(e.getControllerClass());
            resp.setUrlPath(e.getSourceUrlPath());
            resp.setAnnotationsJson(e.getAnnotationJson());
            resp.setHttpMethod(e.getHttpMethod());
            resp.setFullPath(e.getFullPath());
            resp.setName0(e.getName0());
            resp.setParamTypes(e.getParamTypes());
            resp.setTags(e.getTags());
            return resp;
        }).toList();
        return new PageResult<>(records, page.getTotalElements(), page.getNumber(), page.getSize());
    }

    @Transactional(readOnly = true)
    public String exportCsv(Long subsystemId, String method, String keyword, String tag, String paramName) {
        Pageable pageable = PageRequest.of(0, Integer.MAX_VALUE);
        Page<ApiEndpointEntity> page = apiEndpointRepository.searchBySubsystem(subsystemId, method, keyword == null ? "" : keyword, tag, paramName, pageable);
        StringBuilder sb = new StringBuilder();
        sb.append("id,subsystem_id,http_method,full_path,path,controller_class,source_url_path\n");
        for (ApiEndpointEntity e : page.getContent()) {
            sb.append(safe(e.getId())).append(',')
              .append(safe(e.getSubsystem().getId())).append(',')
              .append(escapeCsv(e.getHttpMethod())).append(',')
              .append(escapeCsv(e.getFullPath())).append(',')
              .append(escapeCsv(e.getPath())).append(',')
              .append(escapeCsv(e.getControllerClass())).append(',')
              .append(escapeCsv(e.getSourceUrlPath()))
              .append('\n');
        }
        return sb.toString();
    }

    private String safe(Object o) {
        return o == null ? "" : String.valueOf(o);
    }
    private String escapeCsv(String s) {
        if (s == null) return "";
        boolean needsQuote = s.contains(",") || s.contains("\"") || s.contains("\n");
        String v = s.replace("\"", "\"\"");
        return needsQuote ? ("\"" + v + "\"") : v;
    }

    private String parseHttpMethod(String annotationsJson) {
        if (annotationsJson == null) return "GET";
        String s = annotationsJson.toLowerCase(Locale.ROOT);
        if (s.contains("getmapping")) return "GET";
        if (s.contains("postmapping")) return "POST";
        if (s.contains("putmapping")) return "PUT";
        if (s.contains("patchmapping")) return "PATCH";
        if (s.contains("deletemapping")) return "DELETE";
        if (s.contains("requestmapping")) {
            if (s.contains("method") && s.contains("get")) return "GET";
            if (s.contains("method") && s.contains("post")) return "POST";
            if (s.contains("method") && s.contains("put")) return "PUT";
            if (s.contains("method") && s.contains("patch")) return "PATCH";
            if (s.contains("method") && s.contains("delete")) return "DELETE";
        }
        return "GET";
    }

    private String normalizePath(String urlPath) {
        if (urlPath == null || urlPath.isBlank()) return "/";
        String p = urlPath.trim();
        if (!p.startsWith("/")) p = "/" + p;
        return p.replaceAll("//+", "/");
    }

    private String buildFullPath(SubsystemEntity subsystem, String path) {
        String base = subsystem.getSystem().getBaseUrl();
        if (base == null || base.isBlank()) return path;
        String b = base.trim();
        if (b.endsWith("/")) b = b.substring(0, b.length() - 1);
        return b + path;
    }
}
