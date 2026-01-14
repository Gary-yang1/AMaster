package com.example.apimgmt.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Entity
@Table(
        name = "api_endpoint",
        uniqueConstraints = {
                @UniqueConstraint(columnNames = {"subsystem_id", "http_method", "full_path"})
        }
)
public class ApiEndpointEntity extends BaseTimeEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "subsystem_id", nullable = false)
    private SubsystemEntity subsystem;

    @Column(name = "http_method", length = 16)
    private String httpMethod;

    @Column(name = "full_path", length = 1024)
    private String fullPath;

    @Column(length = 1024)
    private String path;

    @Column(name = "controller_class", length = 1024)
    private String controllerClass;

    @Column(name = "name0", length = 1024)
    private String name0;

    @Column(name = "annotation_json", columnDefinition = "TEXT")
    private String annotationJson;

    @Column(name = "source_url_path", length = 1024)
    private String sourceUrlPath;

    @Column(name = "param_types", columnDefinition = "TEXT")
    private String paramTypes;

    @Column(name = "tags", length = 512)
    private String tags;
}
