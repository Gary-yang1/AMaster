package com.example.apimgmt.dto;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class TagRuleResp {
    private Long id;
    private String label;
    private String patterns;
    private boolean enabled;
}
