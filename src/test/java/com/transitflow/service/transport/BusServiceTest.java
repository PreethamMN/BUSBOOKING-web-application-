package com.transitflow.service.transport;

import com.transitflow.domain.enums.BusCategory;
import com.transitflow.domain.enums.BusStatus;
import com.transitflow.domain.model.Bus;
import com.transitflow.dto.BusForm;
import com.transitflow.dto.BusMaintenanceForm;
import com.transitflow.exception.ConflictException;
import com.transitflow.repository.BusMaintenanceRepository;
import com.transitflow.repository.BusRepository;
import com.transitflow.service.report.AuditService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class BusServiceTest {

    @Mock
    private BusRepository busRepository;

    @Mock
    private BusMaintenanceRepository maintenanceRepository;

    @Mock
    private AuditService auditService;

    private BusService busService;

    @BeforeEach
    void setUp() {
        busService = new BusService(busRepository, maintenanceRepository, auditService);
    }

    @Test
    @DisplayName("Duplicate registration number throws ConflictException")
    void createBus_duplicateRegistration_throwsConflictException() {
        BusForm form = new BusForm("KA-01-F-1234", BusCategory.AC, 40, 4, "WiFi");
        when(busRepository.existsByRegistrationNumber("KA-01-F-1234")).thenReturn(true);

        assertThatThrownBy(() -> busService.createBus(form, 1L))
                .isInstanceOf(ConflictException.class)
                .hasMessageContaining("registration number already exists");
    }

    @Test
    @DisplayName("Adding maintenance transitions bus to UNDER_MAINTENANCE status")
    void addMaintenance_marksBusUnderMaintenance() {
        Bus bus = new Bus("KA-01-F-5555", BusCategory.EXPRESS, 45, 4, "Standard");
        when(busRepository.findById(1L)).thenReturn(Optional.of(bus));
        when(busRepository.save(any(Bus.class))).thenAnswer(invocation -> invocation.getArgument(0));
        when(maintenanceRepository.save(any())).thenAnswer(invocation -> invocation.getArgument(0));

        BusMaintenanceForm form = new BusMaintenanceForm(LocalDate.now(), null, "Tire replacement", new BigDecimal("1500.00"));
        busService.addMaintenance(1L, form, 1L);

        assertThat(bus.getStatus()).isEqualTo(BusStatus.UNDER_MAINTENANCE);
        assertThat(bus.isOperational()).isFalse();
    }
}
