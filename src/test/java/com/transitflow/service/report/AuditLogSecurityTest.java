package com.transitflow.service.report;

import com.transitflow.domain.model.AuditLog;
import com.transitflow.repository.AuditLogRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@DisplayName("Audit Log Filtering and Service Tests")
class AuditLogSecurityTest {

    @Mock
    private AuditLogRepository auditLogRepository;

    @InjectMocks
    private DefaultAuditService auditService;

    @Test
    @DisplayName("Should record audit log correctly with actor, action and entity details")
    void shouldRecordAuditLog() {
        AuditLog savedMock = new AuditLog(10L, "CREATE_BUS", "Bus", 1L, "Added Volvo B11R");
        when(auditLogRepository.save(any(AuditLog.class))).thenReturn(savedMock);

        AuditLog result = auditService.record(10L, "CREATE_BUS", "Bus", 1L, "Added Volvo B11R");

        assertNotNull(result);
        assertEquals(10L, result.getActorUserId());
        assertEquals("CREATE_BUS", result.getAction());
        assertEquals("Bus", result.getEntityType());
        assertEquals(1L, result.getEntityId());
        assertEquals("Added Volvo B11R", result.getDetails());
        verify(auditLogRepository).save(any(AuditLog.class));
    }

    @Test
    @DisplayName("Should query audit repository with normalized filters")
    void shouldFilterAuditLogs() {
        LocalDate start = LocalDate.of(2026, 1, 1);
        LocalDate end = LocalDate.of(2026, 1, 31);
        when(auditLogRepository.findWithFilters(eq(5L), eq("FareRule"), any(), any()))
                .thenReturn(List.of(new AuditLog(5L, "UPDATE_MULTIPLIER", "FareRule", 2L, "Multiplier changed to 1.25")));

        List<AuditLog> results = auditService.listFiltered(5L, "  FareRule  ", start, end);

        assertNotNull(results);
        assertEquals(1, results.size());
        assertEquals("FareRule", results.get(0).getEntityType());
        verify(auditLogRepository).findWithFilters(eq(5L), eq("FareRule"), any(), any());
    }
}
