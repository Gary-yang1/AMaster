package com.example.apimgmt.service;

import com.example.apimgmt.dto.TagRuleReq;
import com.example.apimgmt.dto.TagRuleResp;
import com.example.apimgmt.entity.TagRuleEntity;
import com.example.apimgmt.exception.NotFoundException;
import com.example.apimgmt.repository.TagRuleRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class TagRuleService {
    private final TagRuleRepository tagRuleRepository;

    @Transactional
    public TagRuleResp create(TagRuleReq req) {
        TagRuleEntity entity = new TagRuleEntity();
        entity.setLabel(req.getLabel() == null ? null : req.getLabel().trim());
        entity.setPatterns(req.getPatterns() == null ? null : req.getPatterns().trim());
        entity.setEnabled(req.getEnabled() == null ? true : req.getEnabled());
        TagRuleEntity saved = tagRuleRepository.save(entity);
        return toResp(saved);
    }

    @Transactional
    public TagRuleResp update(Long id, TagRuleReq req) {
        TagRuleEntity entity = tagRuleRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("TagRule not found: " + id));
        if (req.getLabel() != null) {
            entity.setLabel(req.getLabel().trim());
        }
        if (req.getPatterns() != null) {
            entity.setPatterns(req.getPatterns().trim());
        }
        if (req.getEnabled() != null) {
            entity.setEnabled(req.getEnabled());
        }
        TagRuleEntity saved = tagRuleRepository.save(entity);
        return toResp(saved);
    }

    @Transactional
    public void delete(Long id) {
        if (!tagRuleRepository.existsById(id)) {
            throw new NotFoundException("TagRule not found: " + id);
        }
        tagRuleRepository.deleteById(id);
    }

    @Transactional(readOnly = true)
    public List<TagRuleResp> listAll() {
        return tagRuleRepository.findAll().stream().map(this::toResp).toList();
    }

    @Transactional(readOnly = true)
    public List<TagRuleEntity> listEnabledEntities() {
        return tagRuleRepository.findByEnabledTrue();
    }

    private TagRuleResp toResp(TagRuleEntity entity) {
        TagRuleResp resp = new TagRuleResp();
        resp.setId(entity.getId());
        resp.setLabel(entity.getLabel());
        resp.setPatterns(entity.getPatterns());
        resp.setEnabled(entity.isEnabled());
        return resp;
    }
}
