package com.example.apimgmt.repository;

import com.example.apimgmt.entity.TagRuleEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface TagRuleRepository extends JpaRepository<TagRuleEntity, Long> {
    List<TagRuleEntity> findByEnabledTrue();
}
