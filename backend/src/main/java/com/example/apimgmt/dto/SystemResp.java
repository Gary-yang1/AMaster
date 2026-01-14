package com.example.apimgmt.dto;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class SystemResp {
    private Long id;
    private String name;
    private String baseUrl;
    private String version;
    private String description;
}

