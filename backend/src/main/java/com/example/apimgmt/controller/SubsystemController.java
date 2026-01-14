package com.example.apimgmt.controller;

import com.example.apimgmt.dto.SubsystemCreateReq;
import com.example.apimgmt.dto.SubsystemResp;
import com.example.apimgmt.dto.SubsystemUpdateReq;
import com.example.apimgmt.dto.ApiResponse;
import com.example.apimgmt.dto.PageResult;
import com.example.apimgmt.service.SubsystemService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
public class SubsystemController {
    private final SubsystemService subsystemService;

    @PostMapping("/api/subsystems/{id}/jar")
    public ApiResponse<Void> uploadJar(@PathVariable Long id, @RequestParam("file") MultipartFile file) {
        subsystemService.uploadJar(id, file);
        return ApiResponse.success(null);
    }

    @PostMapping("/api/systems/{systemId}/subsystems")
    public ApiResponse<SubsystemResp> createBySystem(@PathVariable Long systemId,
                                                     @Valid @RequestBody SubsystemCreateReq req) {
        req.setSystemId(systemId);
        return ApiResponse.success(subsystemService.create(req));
    }

    @GetMapping("/api/systems/{systemId}/subsystems")
    public ApiResponse<PageResult<SubsystemResp>> pageBySystem(@PathVariable Long systemId,
                                                               @RequestParam(value = "page", defaultValue = "0") int page,
                                                               @RequestParam(value = "size", defaultValue = "20") int size,
                                                               @RequestParam(value = "keyword", required = false) String keyword) {
        if (page < 0) page = 0;
        if (size <= 0) size = 20;
        Pageable pageable = PageRequest.of(page, size);
        return ApiResponse.success(subsystemService.pageBySystem(systemId, keyword, pageable));
    }

    @GetMapping("/api/subsystems/{id}")
    public ApiResponse<SubsystemResp> get(@PathVariable Long id) {
        return ApiResponse.success(subsystemService.get(id));
    }

    @PutMapping("/api/subsystems/{id}")
    public ApiResponse<SubsystemResp> update(@PathVariable Long id, @Valid @RequestBody SubsystemUpdateReq req) {
        return ApiResponse.success(subsystemService.update(id, req));
    }

    @DeleteMapping("/api/subsystems/{id}")
    public ApiResponse<Void> delete(@PathVariable Long id) {
        subsystemService.delete(id);
        return ApiResponse.success(null);
    }
}
