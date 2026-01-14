package com.example.apimgmt.controller;

import com.example.apimgmt.dto.ApiResponse;
import com.example.apimgmt.dto.TagRuleReq;
import com.example.apimgmt.dto.TagRuleResp;
import com.example.apimgmt.service.TagRuleService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequiredArgsConstructor
public class TagRuleController {
    private final TagRuleService tagRuleService;

    @GetMapping("/api/tag-rules")
    public ApiResponse<List<TagRuleResp>> list() {
        return ApiResponse.success(tagRuleService.listAll());
    }

    @PostMapping("/api/tag-rules")
    public ApiResponse<TagRuleResp> create(@Valid @RequestBody TagRuleReq req) {
        return ApiResponse.success(tagRuleService.create(req));
    }

    @PutMapping("/api/tag-rules/{id}")
    public ApiResponse<TagRuleResp> update(@PathVariable Long id, @Valid @RequestBody TagRuleReq req) {
        return ApiResponse.success(tagRuleService.update(id, req));
    }

    @DeleteMapping("/api/tag-rules/{id}")
    public ApiResponse<Void> delete(@PathVariable Long id) {
        tagRuleService.delete(id);
        return ApiResponse.success(null);
    }
}
