package com.example.apimgmt.mapper;

import com.example.apimgmt.dto.SubsystemCreateReq;
import com.example.apimgmt.dto.SubsystemResp;
import com.example.apimgmt.dto.SubsystemUpdateReq;
import com.example.apimgmt.entity.SubsystemEntity;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingTarget;

@Mapper(componentModel = "spring")
public interface SubsystemMapper {
    @Mapping(target = "id", ignore = true)
    @Mapping(target = "system", ignore = true)
    SubsystemEntity toEntity(SubsystemCreateReq req);

    void updateEntity(SubsystemUpdateReq req, @MappingTarget SubsystemEntity entity);

    @Mapping(target = "systemId", source = "system.id")
    SubsystemResp toResp(SubsystemEntity entity);
}

