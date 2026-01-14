package com.example.apimgmt.repository;

import com.example.apimgmt.entity.ApiEndpointEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface ApiEndpointRepository extends JpaRepository<ApiEndpointEntity, Long> {
    List<ApiEndpointEntity> findBySubsystem_Id(Long subsystemId);
    Page<ApiEndpointEntity> findBySubsystem_Id(Long subsystemId, Pageable pageable);
    void deleteBySubsystem_Id(Long subsystemId);
    Optional<ApiEndpointEntity> findBySubsystem_IdAndHttpMethodAndFullPath(Long subsystemId, String httpMethod, String fullPath);

    @Query("""
        select a from ApiEndpointEntity a
        where a.subsystem.id = :subsystemId
          and (:method is null or :method = '' or upper(a.httpMethod) = upper(:method))
          and (:tag is null or :tag = '' or lower(coalesce(a.tags, '')) like lower(concat('%', :tag, '%')))
          and (:paramName is null or :paramName = '' or lower(coalesce(a.paramTypes, '')) like lower(concat('%', :paramName, '%')))
          and (
            lower(coalesce(a.path, '')) like lower(concat('%', :keyword, '%'))
            or lower(coalesce(a.fullPath, '')) like lower(concat('%', :keyword, '%'))
            or lower(coalesce(a.controllerClass, '')) like lower(concat('%', :keyword, '%'))
            or lower(coalesce(a.sourceUrlPath, '')) like lower(concat('%', :keyword, '%'))
            or lower(coalesce(a.annotationJson, '')) like lower(concat('%', :keyword, '%'))
          )
        """)
    Page<ApiEndpointEntity> searchBySubsystem(@Param("subsystemId") Long subsystemId,
                                              @Param("method") String method,
                                              @Param("keyword") String keyword,
                                              @Param("tag") String tag,
                                              @Param("paramName") String paramName,
                                              Pageable pageable);
}
