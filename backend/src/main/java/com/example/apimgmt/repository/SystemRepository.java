package com.example.apimgmt.repository;

import com.example.apimgmt.entity.SystemEntity;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface SystemRepository extends JpaRepository<SystemEntity, Long> {
    Page<SystemEntity> findByNameContainingIgnoreCaseOrBaseUrlContainingIgnoreCase(String name, String baseUrl, Pageable pageable);
}
