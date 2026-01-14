package com.example.apimgmt.service;

import com.example.apimgmt.entity.ApiEndpointEntity;
import com.example.apimgmt.entity.SubsystemEntity;
import com.example.apimgmt.entity.SystemEntity;
import com.example.apimgmt.neo4j.Neo4jClient;
import com.example.apimgmt.repository.ApiEndpointRepository;
import com.example.apimgmt.util.AnnotationParser;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
public class ApiSyncServiceTest {

    @Mock
    private SubsystemService subsystemService;
    @Mock
    private ApiEndpointRepository apiEndpointRepository;
    @Mock
    private Neo4jClient neo4jClient;
    @Mock
    private AnnotationParser annotationParser;

    @InjectMocks
    private ApiSyncService apiSyncService;

    @Test
    public void testInsertNewWhenNotExists() {
        SystemEntity system = new SystemEntity();
        system.setId(1L);
        system.setBaseUrl("http://localhost:8081");

        SubsystemEntity subsystem = new SubsystemEntity();
        subsystem.setId(10L);
        subsystem.setSystem(system);

        when(subsystemService.findEntity(10L)).thenReturn(subsystem);
        when(neo4jClient.queryEndpoints()).thenReturn(List.of(new Neo4jClient.Row(
                "{\"org.springframework.web.bind.annotation.GetMapping\":{\"value\":[\"/time-template\"]}}",
                "com.xxx.Controller", "/event-time-template/time-template", "com.xxx.Controller.timeTemplate"
        )));
        when(neo4jClient.toJson(any())).thenCallRealMethod();
        when(annotationParser.parseHttpMethod(any())).thenReturn("GET");
        when(annotationParser.extractPath(any(), any())).thenReturn("/time-template");
        when(apiEndpointRepository.findBySubsystem_Id(eq(10L))).thenReturn(List.of());

        ArgumentCaptor<ApiEndpointEntity> captor = ArgumentCaptor.forClass(ApiEndpointEntity.class);
        when(apiEndpointRepository.save(captor.capture())).thenAnswer(inv -> inv.getArgument(0));

        int count = apiSyncService.syncSubsystemApis(10L);
        assertEquals(1, count);

        ApiEndpointEntity saved = captor.getValue();
        assertEquals("GET", saved.getHttpMethod());
        assertEquals("/time-template", saved.getPath());
        assertEquals("http://localhost:8081/time-template", saved.getFullPath());
        assertEquals("com.xxx.Controller", saved.getControllerClass());
    }

    @Test
    public void testUpdateExistingWhenFound() {
        SystemEntity system = new SystemEntity();
        system.setId(1L);
        system.setBaseUrl("http://localhost:8081");

        SubsystemEntity subsystem = new SubsystemEntity();
        subsystem.setId(10L);
        subsystem.setSystem(system);

        ApiEndpointEntity existing = new ApiEndpointEntity();
        existing.setId(100L);
        existing.setSubsystem(subsystem);
        existing.setHttpMethod("GET");
        existing.setFullPath("http://localhost:8081/time-template");

        when(subsystemService.findEntity(10L)).thenReturn(subsystem);
        when(neo4jClient.queryEndpoints()).thenReturn(List.of(new Neo4jClient.Row(
                "{\"org.springframework.web.bind.annotation.GetMapping\":{\"value\":[\"/time-template\"]}}",
                "com.xxx.Controller", "/event-time-template/time-template", "com.xxx.Controller.timeTemplate"
        )));
        when(neo4jClient.toJson(any())).thenCallRealMethod();
        when(annotationParser.parseHttpMethod(any())).thenReturn("GET");
        when(annotationParser.extractPath(any(), any())).thenReturn("/time-template");
        when(apiEndpointRepository.findBySubsystem_Id(eq(10L))).thenReturn(List.of(existing));

        when(apiEndpointRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        int count = apiSyncService.syncSubsystemApis(10L);
        assertEquals(1, count);

        verify(apiEndpointRepository, times(1)).save(existing);
        assertEquals("com.xxx.Controller", existing.getControllerClass());
        assertEquals("/event-time-template/time-template", existing.getSourceUrlPath());
    }
}
