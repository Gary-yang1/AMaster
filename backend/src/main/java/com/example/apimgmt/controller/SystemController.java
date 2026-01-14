package com.example.apimgmt.controller;

import com.example.apimgmt.dto.SystemCreateReq;
import com.example.apimgmt.dto.SystemResp;
import com.example.apimgmt.dto.SystemUpdateReq;
import com.example.apimgmt.dto.ApiResponse;
import com.example.apimgmt.dto.PageResult;
import com.example.apimgmt.service.SystemService;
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
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/systems")
@RequiredArgsConstructor
public class SystemController {
    private final SystemService systemService;

    @PostMapping
    public ApiResponse<SystemResp> create(@Valid @RequestBody SystemCreateReq req) {
        return ApiResponse.success(systemService.create(req));
    }

    @GetMapping
    public ApiResponse<PageResult<SystemResp>> page(
            @RequestParam(value = "page", defaultValue = "0") int page,
            @RequestParam(value = "size", defaultValue = "20") int size,
            @RequestParam(value = "keyword", required = false) String keyword
    ) {
        if (page < 0) {
            page = 0;
        }
        if (size <= 0) {
            size = 20;
        }
        Pageable pageable = PageRequest.of(page, size);
        return ApiResponse.success(systemService.page(keyword, pageable));
    }

    @GetMapping("/{id}")
    public ApiResponse<SystemResp> get(@PathVariable Long id) {
        return ApiResponse.success(systemService.get(id));
    }

    @PutMapping("/{id}")
    public ApiResponse<SystemResp> update(@PathVariable Long id, @Valid @RequestBody SystemUpdateReq req) {
        return ApiResponse.success(systemService.update(id, req));
    }

    @DeleteMapping("/{id}")
    public ApiResponse<Void> delete(@PathVariable Long id) {
        systemService.delete(id);
        return ApiResponse.success(null);
    }
}
