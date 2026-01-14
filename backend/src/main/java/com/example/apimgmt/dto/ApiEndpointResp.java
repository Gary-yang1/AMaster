package com.example.apimgmt.dto;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class ApiEndpointResp {
    private Long id;
    private Long subsystemId;
    private String classname;
    private String name0;
    private String urlPath;
    private String annotationsJson;
    private String httpMethod;
    private String fullPath;
    private String paramTypes;
    private String tags;
}
