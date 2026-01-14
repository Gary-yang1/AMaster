package com.example.apimgmt.service;

import com.example.apimgmt.dto.SubsystemCreateReq;
import com.example.apimgmt.dto.SubsystemResp;
import com.example.apimgmt.dto.SubsystemUpdateReq;
import com.example.apimgmt.entity.ApiEndpointEntity;
import com.example.apimgmt.entity.SubsystemEntity;
import com.example.apimgmt.entity.SystemEntity;
import com.example.apimgmt.exception.NotFoundException;
import com.example.apimgmt.mapper.SubsystemMapper;
import com.example.apimgmt.repository.ApiEndpointRepository;
import com.example.apimgmt.repository.SubsystemRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import com.example.apimgmt.dto.PageResult;

import com.example.apimgmt.analyzer.HandlerParamTypeResolverAsm;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.web.multipart.MultipartFile;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;

@Service
@RequiredArgsConstructor
@Slf4j
public class SubsystemService {
    private final SubsystemRepository subsystemRepository;
    private final SubsystemMapper subsystemMapper;
    private final SystemService systemService;
    private final ApiEndpointRepository apiEndpointRepository;
    private final ObjectMapper objectMapper;

    @Transactional
    public void uploadJar(Long id, MultipartFile file) {
        SubsystemEntity entity = findEntity(id);
        Path uploadDir = Paths.get("uploads", "subsystems", String.valueOf(id));
        try {
            Files.createDirectories(uploadDir);
            String filename = file.getOriginalFilename();
            if (filename == null || filename.isBlank()) filename = "app.jar";
            Path target = uploadDir.resolve(filename);
            Files.copy(file.getInputStream(), target, StandardCopyOption.REPLACE_EXISTING);
            entity.setJarPath(target.toAbsolutePath().toString());
            subsystemRepository.save(entity);
        } catch (IOException e) {
            log.error("Failed to upload jar: id={}, filename={}, size={}",
                    id, file != null ? file.getOriginalFilename() : null,
                    file != null ? file.getSize() : null, e);
            throw new RuntimeException("Failed to upload jar", e);
        }
    }

    @Transactional
    public void analyzeJar(Long id) {
        SubsystemEntity subsystem = findEntity(id);
        String jarPathStr = subsystem.getJarPath();
        if (jarPathStr == null) {
            throw new RuntimeException("No jar uploaded for this subsystem");
        }
        Path jarPath = Paths.get(jarPathStr);
        if (!Files.exists(jarPath)) {
            throw new RuntimeException("Jar file not found: " + jarPathStr);
        }

        // HandlerParamTypeResolverAsm expects a directory
        String jarsDir = jarPath.getParent().toString();

        List<ApiEndpointEntity> endpoints = apiEndpointRepository.findBySubsystem_Id(id);
        for (ApiEndpointEntity endpoint : endpoints) {
            if (endpoint.getControllerClass() == null || endpoint.getName0() == null) continue;

            String handler = endpoint.getControllerClass() + "#" + endpoint.getName0();
            try {
                // Scanning specifically in the directory where the jar was uploaded
                // Note: The resolver scans ALL jars in that directory. Since we isolate by subsystem ID, it should be fine.
                List<HandlerParamTypeResolverAsm.MethodSig> sigs = HandlerParamTypeResolverAsm.resolve(jarsDir, handler);
                if (!sigs.isEmpty()) {
                    HandlerParamTypeResolverAsm.MethodSig sig = sigs.get(0);
                    endpoint.setParamTypes(objectMapper.writeValueAsString(sig));

                    // Auto Tagging
                    Set<String> tags = new HashSet<>();
                    if (endpoint.getTags() != null && !endpoint.getTags().isBlank()) {
                        Arrays.stream(endpoint.getTags().split(","))
                                .map(String::trim)
                                .filter(s -> !s.isEmpty())
                                .forEach(tags::add);
                    }

                    List<String> typesToCheck = new ArrayList<>(sig.paramTypes);
                    if (sig.genericParamTypes != null) typesToCheck.addAll(sig.genericParamTypes);
                    // Also check return type? Maybe not for "File Operation" usually implies input/output.
                    // But let's check return type too if needed. For now just params.

                    for (String t : typesToCheck) {
                        String lower = t.toLowerCase();
                        if (lower.contains("multipartfile") || lower.contains("inputstream") || t.contains("java.io.File")) {
                            tags.add("File Operation");
                        }
                        if (lower.contains("url") || lower.contains("uri")) {
                            tags.add("URL");
                        }
                    }
                    
                    if (!tags.isEmpty()) {
                        endpoint.setTags(String.join(",", tags));
                    }
                }
            } catch (Exception e) {
                // Ignore resolution errors for individual endpoints
                // e.printStackTrace();
            }
        }
        apiEndpointRepository.saveAll(endpoints);
    }
    public SubsystemResp create(SubsystemCreateReq req) {
        SystemEntity system = systemService.findEntity(req.getSystemId());
        SubsystemEntity entity = subsystemMapper.toEntity(req);
        entity.setSystem(system);
        SubsystemEntity saved = subsystemRepository.save(entity);
        return subsystemMapper.toResp(saved);
    }

    @Transactional(readOnly = true)
    public List<SubsystemResp> listBySystem(Long systemId) {
        return subsystemRepository.findBySystem_Id(systemId).stream().map(subsystemMapper::toResp).toList();
    }

    @Transactional(readOnly = true)
    public PageResult<SubsystemResp> pageBySystem(Long systemId, String keyword, Pageable pageable) {
        Page<SubsystemEntity> page;
        if (keyword == null || keyword.isBlank()) {
            page = subsystemRepository.findBySystem_Id(systemId, pageable);
        } else {
            page = subsystemRepository.searchBySystem(systemId, keyword, pageable);
        }
        List<SubsystemResp> records = page.getContent().stream().map(subsystemMapper::toResp).toList();
        return new PageResult<>(records, page.getTotalElements(), page.getNumber(), page.getSize());
    }

    @Transactional(readOnly = true)
    public SubsystemResp get(Long id) {
        return subsystemMapper.toResp(findEntity(id));
    }

    @Transactional
    public SubsystemResp update(Long id, SubsystemUpdateReq req) {
        SubsystemEntity entity = findEntity(id);
        subsystemMapper.updateEntity(req, entity);
        return subsystemMapper.toResp(subsystemRepository.save(entity));
    }

    @Transactional
    public void delete(Long id) {
        SubsystemEntity entity = subsystemRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Subsystem not found: " + id));

        String jarPathStr = entity.getJarPath();
        if (jarPathStr != null && !jarPathStr.isBlank()) {
            try {
                Path jarPath = Paths.get(jarPathStr);
                // Delete the jar file itself
                try {
                    Files.deleteIfExists(jarPath);
                } catch (Exception e) {
                    log.warn("Failed to delete jar file: {}", jarPath, e);
                }
                // Delete the upload directory if it matches our expected uploads/subsystems/{id}
                Path expectedDir = Paths.get("uploads", "subsystems", String.valueOf(id)).toAbsolutePath().normalize();
                Path parent = jarPath.getParent();
                if (parent != null) {
                    parent = parent.toAbsolutePath().normalize();
                    if (parent.equals(expectedDir)) {
                        try (java.util.stream.Stream<Path> s = Files.walk(parent)) {
                            s.sorted(java.util.Comparator.reverseOrder()).forEach(p -> {
                                try {
                                    Files.deleteIfExists(p);
                                } catch (Exception ex) {
                                    log.warn("Failed to delete path under uploads: {}", p, ex);
                                }
                            });
                        } catch (Exception e) {
                            log.warn("Failed to delete upload dir: {}", parent, e);
                        }
                    }
                }
            } catch (Exception e) {
                log.warn("Unexpected error while cleaning jar for subsystem {}", id, e);
            }
        }

        apiEndpointRepository.deleteBySubsystem_Id(id);
        subsystemRepository.deleteById(id);
    }

    @Transactional(readOnly = true)
    public SubsystemEntity findEntity(Long id) {
        return subsystemRepository.findById(id).orElseThrow(() -> new NotFoundException("Subsystem not found: " + id));
    }
}
