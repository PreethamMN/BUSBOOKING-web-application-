package com.transitflow.service.auth;

import com.transitflow.domain.enums.Role;
import com.transitflow.domain.model.Admin;
import com.transitflow.domain.model.Passenger;
import com.transitflow.domain.model.User;
import com.transitflow.dto.ChangePasswordForm;
import com.transitflow.dto.PassengerRegistrationForm;
import com.transitflow.exception.ConflictException;
import com.transitflow.exception.ValidationException;
import com.transitflow.repository.AdminRepository;
import com.transitflow.repository.DriverRepository;
import com.transitflow.repository.PassengerRepository;
import com.transitflow.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class UserServiceTest {

    @Mock
    private UserRepository userRepository;

    @Mock
    private PassengerRepository passengerRepository;

    @Mock
    private DriverRepository driverRepository;

    @Mock
    private AdminRepository adminRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    private Clock fixedClock;
    private UserService userService;

    private final Instant fixedInstant = Instant.parse("2026-11-24T10:00:00Z");
    private final ZoneId zoneId = ZoneId.of("Asia/Kolkata");

    @BeforeEach
    void setUp() {
        fixedClock = Clock.fixed(fixedInstant, zoneId);
        userService = new UserService(
                userRepository,
                passengerRepository,
                driverRepository,
                adminRepository,
                passwordEncoder,
                fixedClock
        );
    }

    @Test
    @DisplayName("Duplicate email during passenger registration throws ConflictException")
    void registerPassenger_duplicateEmail_throwsConflictException() {
        PassengerRegistrationForm form = new PassengerRegistrationForm("John", "john@example.com", "Password@123", "9876543210");
        when(userRepository.existsByEmail("john@example.com")).thenReturn(true);

        assertThatThrownBy(() -> userService.registerPassenger(form))
                .isInstanceOf(ConflictException.class)
                .hasMessageContaining("Email is already registered");
    }

    @Test
    @DisplayName("Password change with incorrect current password throws ValidationException")
    void changePassword_wrongOldPassword_throwsValidationException() {
        User user = new Admin("Admin User", "admin@test.com", "hashedOldPass", Role.TRANSPORT_ADMIN);
        when(userRepository.findById(1L)).thenReturn(Optional.of(user));
        when(passwordEncoder.matches("wrongCurrent", "hashedOldPass")).thenReturn(false);

        ChangePasswordForm form = new ChangePasswordForm("wrongCurrent", "NewPassword@123", "NewPassword@123");

        assertThatThrownBy(() -> userService.changePassword(1L, form))
                .isInstanceOf(ValidationException.class)
                .hasMessageContaining("Current password does not match");
    }

    @Test
    @DisplayName("Password change with mismatched confirmation throws ValidationException")
    void changePassword_mismatchedConfirmation_throwsValidationException() {
        User user = new Admin("Admin User", "admin@test.com", "hashedOldPass", Role.TRANSPORT_ADMIN);
        when(userRepository.findById(1L)).thenReturn(Optional.of(user));
        when(passwordEncoder.matches("correctCurrent", "hashedOldPass")).thenReturn(true);

        ChangePasswordForm form = new ChangePasswordForm("correctCurrent", "NewPassword@123", "DifferentPassword@123");

        assertThatThrownBy(() -> userService.changePassword(1L, form))
                .isInstanceOf(ValidationException.class)
                .hasMessageContaining("New passwords do not match");
    }

    @Test
    @DisplayName("Account lockout after 5 consecutive failed login attempts using fixed Clock")
    void recordFailedLogin_fiveFailures_locksAccountFor15Minutes() {
        Passenger passenger = new Passenger("Test User", "test@example.com", "hash", "PSG-000001", "9876543210");
        when(userRepository.findByEmail("test@example.com")).thenReturn(Optional.of(passenger));
        when(userRepository.save(any(User.class))).thenAnswer(invocation -> invocation.getArgument(0));

        LocalDateTime now = LocalDateTime.now(fixedClock);

        // 4 failed attempts: not locked
        for (int i = 0; i < 4; i++) {
            userService.recordFailedLogin("test@example.com");
            assertThat(passenger.isLocked(now)).isFalse();
        }
        assertThat(passenger.getFailedLoginAttempts()).isEqualTo(4);

        // 5th failed attempt: locked until now + 15 min
        userService.recordFailedLogin("test@example.com");
        assertThat(passenger.getFailedLoginAttempts()).isEqualTo(5);
        assertThat(passenger.isLocked(now)).isTrue();
        assertThat(passenger.getLockedUntil()).isEqualTo(now.plusMinutes(15));
    }

    @Test
    @DisplayName("Successful login resets failed attempts and clears lockout")
    void recordSuccessfulLogin_resetsFailuresAndLock() {
        Passenger passenger = new Passenger("Test User", "test@example.com", "hash", "PSG-000001", "9876543210");
        passenger.recordFailedLogin(LocalDateTime.now(fixedClock).plusMinutes(15), true);
        when(userRepository.findByEmail("test@example.com")).thenReturn(Optional.of(passenger));

        userService.recordSuccessfulLogin("test@example.com");

        assertThat(passenger.getFailedLoginAttempts()).isEqualTo(0);
        assertThat(passenger.getLockedUntil()).isNull();
    }
}
