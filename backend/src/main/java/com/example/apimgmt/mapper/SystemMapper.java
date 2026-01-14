package com.example.apimgmt.mapper;

import com.example.apimgmt.dto.SystemCreateReq;
import com.example.apimgmt.dto.SystemResp;
import com.example.apimgmt.dto.SystemUpdateReq;
import com.example.apimgmt.entity.SystemEntity;
import org.mapstruct.Mapper;
import org.mapstruct.MappingTarget;

@Mapper(componentModel = "spring")
public interface SystemMapper {
    SystemEntity toEntity(SystemCreateReq req);
    void updateEntity(SystemUpdateReq req, @MappingTarget SystemEntity entity);
    SystemResp toResp(SystemEntity entity);
}

