package com.hr.performance.service;

import com.hr.performance.dto.AuditLogQuery;
import com.hr.performance.entity.AuditLog;
import com.hr.performance.repository.AuditLogRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.jpa.domain.Specification;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AuditLogServiceTest {

    @Mock
    private AuditLogRepository auditLogRepository;

    @Mock
    private com.hr.performance.repository.UserRepository userRepository;

    @InjectMocks
    private AuditLogService auditLogService;

    @Test
    void log_savesAuditLog() {
        auditLogService.log(1, null, "CREATE_CYCLE", "PERFORMANCE_CYCLE", 10, "创建周期", "127.0.0.1");
        ArgumentCaptor<AuditLog> captor = ArgumentCaptor.forClass(AuditLog.class);
        verify(auditLogRepository).save(captor.capture());
        AuditLog saved = captor.getValue();
        assertEquals("CREATE_CYCLE", saved.getAction());
        assertEquals("PERFORMANCE_CYCLE", saved.getEntityType());
        assertEquals(10, saved.getEntityId());
    }

    @SuppressWarnings("unchecked")
    @Test
    void query_withAction_returnsPage() {
        AuditLogQuery query = new AuditLogQuery();
        query.setAction("CREATE_CYCLE");
        PageRequest pageable = PageRequest.of(0, 20);
        when(auditLogRepository.findAll(any(Specification.class), eq(pageable))).thenReturn(Page.empty());
        Page<AuditLog> result = auditLogService.query(query, pageable);
        assertNotNull(result);
        verify(auditLogRepository).findAll(any(Specification.class), eq(pageable));
    }
}
