package com.example.apimgmt.repository;

import com.example.apimgmt.entity.SubsystemEntity;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

 public interface SubsystemRepository extends JpaRepository<SubsystemEntity, Long> {
     List<SubsystemEntity> findBySystem_Id(Long systemId);
    void deleteBySystem_Id(Long systemId);

     @Query("""
         select s from SubsystemEntity s
         where s.system.id = :systemId
           and (
              lower(s.name) like lower(concat('%', :keyword, '%'))
              or lower(coalesce(s.version, '')) like lower(concat('%', :keyword, '%'))
              or lower(coalesce(s.description, '')) like lower(concat('%', :keyword, '%'))
          )
        """)
    Page<SubsystemEntity> searchBySystem(@Param("systemId") Long systemId,
                                         @Param("keyword") String keyword,
                                         Pageable pageable);

    Page<SubsystemEntity> findBySystem_Id(Long systemId, Pageable pageable);
}
