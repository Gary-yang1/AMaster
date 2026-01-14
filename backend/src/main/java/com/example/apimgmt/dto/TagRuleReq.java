package com.example.apimgmt.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class TagRuleReq {
    @NotBlank
    @Size(max = 128)
    private String label;

    @NotBlank
    @Size(max = 1024)
    private String patterns;

    private Boolean enabled;
}
