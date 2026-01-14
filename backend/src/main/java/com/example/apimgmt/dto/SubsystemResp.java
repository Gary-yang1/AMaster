package com.example.apimgmt.dto;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class SubsystemResp {
    private Long id;
    private Long systemId;
    private String name;
    private String version;
    private String description;
    private String classPrefix;
    private String jarPath;
}

