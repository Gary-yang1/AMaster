package com.example.apimgmt.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class SubsystemCreateReq {
    @NotNull
    private Long systemId;

    @NotBlank
    @Size(max = 128)
    private String name;

    @Size(max = 64)
    private String version;

    @Size(max = 2000)
    private String description;

    @Size(max = 256)
    private String classPrefix;
}

