package com.example.apimgmt.dto;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class Neo4jConfigReq {
    private String uri;
    private String username;
    private String password;
    private String filter;
}
