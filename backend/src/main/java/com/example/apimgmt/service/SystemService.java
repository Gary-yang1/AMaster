package com.example.apimgmt.service;

import com.example.apimgmt.dto.SystemCreateReq;
import com.example.apimgmt.dto.SystemResp;
import com.example.apimgmt.dto.SystemUpdateReq;
import com.example.apimgmt.entity.SystemEntity;
import com.example.apimgmt.exception.NotFoundException;
import com.example.apimgmt.mapper.SystemMapper;
import com.example.apimgmt.entity.SubsystemEntity;
import com.example.apimgmt.repository.SubsystemRepository;
import com.example.apimgmt.repository.ApiEndpointRepository;
import com.example.apimgmt.repository.SystemRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import com.example.apimgmt.dto.PageResult;

@Service
@RequiredArgsConstructor
public class SystemService {
    private final SystemRepository systemRepository;
    private final SystemMapper systemMapper;
    private final SubsystemRepository subsystemRepository;
    private final ApiEndpointRepository apiEndpointRepository;

    @Transactional
    public SystemResp create(SystemCreateReq req) {
        SystemEntity entity = systemMapper.toEntity(req);
        SystemEntity saved = systemRepository.save(entity);
        return systemMapper.toResp(saved);
    }

    @Transactional(readOnly = true)
    public List<SystemResp> list() {
        return systemRepository.findAll().stream().map(systemMapper::toResp).toList();
    }

    @Transactional(readOnly = true)
    public PageResult<SystemResp> page(String keyword, Pageable pageable) {
        Page<SystemEntity> page;
        if (keyword == null || keyword.isBlank()) {
            page = systemRepository.findAll(pageable);
        } else {
            page = systemRepository.findByNameContainingIgnoreCaseOrBaseUrlContainingIgnoreCase(keyword, keyword, pageable);
        }
        List<SystemResp> records = page.getContent().stream().map(systemMapper::toResp).toList();
        return new PageResult<>(records, page.getTotalElements(), page.getNumber(), page.getSize());
    }

    @Transactional(readOnly = true)
    public SystemResp get(Long id) {
        return systemMapper.toResp(findEntity(id));
    }

    @Transactional
    public SystemResp update(Long id, SystemUpdateReq req) {
        SystemEntity entity = findEntity(id);
        systemMapper.updateEntity(req, entity);
        return systemMapper.toResp(systemRepository.save(entity));
    }

    @Transactional
    public void delete(Long id) {
        if (!systemRepository.existsById(id)) {
            throw new NotFoundException("System not found: " + id);
        }
        List<SubsystemEntity> subs = subsystemRepository.findBySystem_Id(id);
        for (SubsystemEntity s : subs) {
            apiEndpointRepository.deleteBySubsystem_Id(s.getId());
        }
        subsystemRepository.deleteBySystem_Id(id);
        systemRepository.deleteById(id);
    }

    @Transactional(readOnly = true)
    public SystemEntity findEntity(Long id) {
        return systemRepository.findById(id).orElseThrow(() -> new NotFoundException("System not found: " + id));
    }
}
