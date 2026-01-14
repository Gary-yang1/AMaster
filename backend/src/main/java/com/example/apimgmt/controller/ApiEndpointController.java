package com.example.apimgmt.controller;

import com.example.apimgmt.dto.ApiEndpointResp;
import com.example.apimgmt.dto.ApiResponse;
import com.example.apimgmt.dto.Neo4jConfigReq;
import com.example.apimgmt.service.ApiSyncService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequiredArgsConstructor
public class ApiEndpointController {
    private final ApiSyncService apiSyncService;

    @PostMapping("/api/subsystems/{subsystemId}/apis/sync")
    public Map<String, Object> syncOld(@PathVariable Long subsystemId) {
        int count = apiSyncService.syncSubsystemApis(subsystemId);
        Map<String, Object> resp = new HashMap<>();
        resp.put("count", count);
        return resp;
    }

    @PostMapping("/api/subsystems/{subsystemId}/sync-apis")
    public ApiResponse<Map<String, Object>> syncNew(@PathVariable Long subsystemId,
                                                    @org.springframework.web.bind.annotation.RequestBody(required = false) Neo4jConfigReq cfg) {
        int count;
        if (cfg != null && cfg.getUri() != null && cfg.getUsername() != null && cfg.getPassword() != null) {
            if (cfg.getFilter() != null && !cfg.getFilter().isBlank()) {
                count = apiSyncService.syncSubsystemApis(subsystemId, cfg.getUri(), cfg.getUsername(), cfg.getPassword(), cfg.getFilter());
            } else {
                count = apiSyncService.syncSubsystemApis(subsystemId, cfg.getUri(), cfg.getUsername(), cfg.getPassword());
            }
        } else {
            if (cfg != null && cfg.getFilter() != null && !cfg.getFilter().isBlank()) {
                count = apiSyncService.syncSubsystemApis(subsystemId, cfg.getFilter());
            } else {
                count = apiSyncService.syncSubsystemApis(subsystemId);
            }
        }
        Map<String, Object> resp = new HashMap<>();
        resp.put("count", count);
        return ApiResponse.success(resp);
    }

    @PostMapping("/api/subsystems/{subsystemId}/scan-params")
    public ApiResponse<Map<String, Object>> scanParams(@PathVariable Long subsystemId) {
        int count = apiSyncService.scanParamsForSubsystem(subsystemId);
        Map<String, Object> resp = new HashMap<>();
        resp.put("count", count);
        return ApiResponse.success(resp);
    }

    @GetMapping("/api/subsystems/{subsystemId}/apis")
    public ApiResponse<List<ApiEndpointResp>> list(@PathVariable Long subsystemId) {
        return ApiResponse.success(apiSyncService.listBySubsystem(subsystemId));
    }

    @GetMapping("/api/subsystems/{subsystemId}/apis/page")
    public ApiResponse<com.example.apimgmt.dto.PageResult<ApiEndpointResp>> page(
            @PathVariable Long subsystemId,
            @RequestParam(value = "page", defaultValue = "0") int page,
            @RequestParam(value = "size", defaultValue = "20") int size,
            @RequestParam(value = "method", required = false) String method,
            @RequestParam(value = "keyword", required = false) String keyword,
            @RequestParam(value = "tag", required = false) String tag,
            @RequestParam(value = "paramName", required = false) String paramName
    ) {
        if (page < 0) page = 0;
        if (size <= 0) size = 20;
        org.springframework.data.domain.Pageable pageable = org.springframework.data.domain.PageRequest.of(page, size);
        return ApiResponse.success(apiSyncService.pageBySubsystem(subsystemId, method, keyword, tag, paramName, pageable));
    }

    @GetMapping("/api/subsystems/{subsystemId}/apis/export")
    public ResponseEntity<String> export(
            @PathVariable Long subsystemId,
            @RequestParam(value = "method", required = false) String method,
            @RequestParam(value = "keyword", required = false) String keyword,
            @RequestParam(value = "tag", required = false) String tag,
            @RequestParam(value = "paramName", required = false) String paramName
    ) {
        String csv = apiSyncService.exportCsv(subsystemId, method, keyword, tag, paramName);
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"apis.csv\"")
                .contentType(MediaType.TEXT_PLAIN)
                .body(csv);
    }

    @PutMapping("/api/apis/{id}/tags")
    public ApiResponse<ApiEndpointResp> updateTags(@PathVariable Long id,
                                                   @RequestBody Map<String, String> body) {
        String tags = body.getOrDefault("tags", null);
        return ApiResponse.success(apiSyncService.updateTags(id, tags));
    }
}
