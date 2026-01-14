package com.example.apimgmt.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class SystemUpdateReq {
    @NotBlank
    @Size(max = 128)
    private String name;

    @NotBlank
    @Size(max = 512)
    private String baseUrl;

    @Size(max = 64)
    private String version;

    @Size(max = 2000)
    private String description;
}

