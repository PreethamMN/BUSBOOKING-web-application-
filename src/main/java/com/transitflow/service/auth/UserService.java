package com.transitflow.service.auth;

import com.transitflow.domain.enums.DriverAvailability;
import com.transitflow.domain.enums.Role;
import com.transitflow.domain.model.Admin;
import com.transitflow.domain.model.Driver;
import com.transitflow.domain.model.Passenger;
import com.transitflow.domain.model.User;
import com.transitflow.dto.AdminCreationForm;
import com.transitflow.dto.ChangePasswordForm;
import com.transitflow.dto.DriverCreationForm;
import com.transitflow.dto.PassengerRegistrationForm;
import com.transitflow.dto.ProfileUpdateForm;
import com.transitflow.exception.ConflictException;
import com.transitflow.exception.ResourceNotFoundException;
import com.transitflow.exception.ValidationException;
import com.transitflow.repository.AdminRepository;
import com.transitflow.repository.DriverRepository;
import com.transitflow.repository.PassengerRepository;
import com.transitflow.repository.UserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.List;

/**
 * Service managing user registration, profiles, password lifecycle, and account state.
 * OOP Concept: Encapsulation (state mutators protected within entity methods) and Polymorphism (subtypes of User).
 */
@Service
@Transactional
public class UserService {

    private static final Logger log = LoggerFactory.getLogger(UserService.class);
    private static final int MAX_FAILED_ATTEMPTS = 5;
    private static final int LOCKOUT_MINUTES = 15;

    private final UserRepository userRepository;
    private final PassengerRepository passengerRepository;
    private final DriverRepository driverRepository;
    private final AdminRepository adminRepository;
    private final PasswordEncoder passwordEncoder;
    private final Clock clock;

    public UserService(UserRepository userRepository,
                       PassengerRepository passengerRepository,
                       DriverRepository driverRepository,
                       AdminRepository adminRepository,
                       PasswordEncoder passwordEncoder,
                       Clock clock) {
        this.userRepository = userRepository;
        this.passengerRepository = passengerRepository;
        this.driverRepository = driverRepository;
        this.adminRepository = adminRepository;
        this.passwordEncoder = passwordEncoder;
        this.clock = clock;
    }

    /**
     * Registers a new passenger account.
     * OOP Concept: Inheritance - instantiating concrete Passenger subclass of User.
     */
    public Passenger registerPassenger(PassengerRegistrationForm form) {
        if (userRepository.existsByEmail(form.email())) {
            throw new ConflictException("Email is already registered: " + form.email());
        }

        long passengerCount = passengerRepository.count();
        String passengerCode = String.format("PSG-%06d", passengerCount + 1);

        String encodedPassword = passwordEncoder.encode(form.password());
        Passenger passenger = new Passenger(form.fullName(), form.email(), encodedPassword, passengerCode, form.phone());

        Passenger saved = passengerRepository.save(passenger);
        log.info("Registered new passenger with code: {}", passengerCode);
        return saved;
    }

    /**
     * Admin creates a new driver account.
     * OOP Concept: Data Integrity and Domain Validation.
     */
    public Driver createDriver(DriverCreationForm form) {
        if (userRepository.existsByEmail(form.email())) {
            throw new ConflictException("Email is already registered: " + form.email());
        }
        if (driverRepository.findByLicenceNumber(form.licenceNumber()).isPresent()) {
            throw new ConflictException("Licence number is already registered: " + form.licenceNumber());
        }

        String encodedPassword = passwordEncoder.encode(form.password());
        Driver driver = new Driver(form.fullName(), form.email(), encodedPassword, form.phone(), form.licenceNumber(), form.licenceExpiry());

        Driver saved = driverRepository.save(driver);
        log.info("Created driver with licence number: {}", form.licenceNumber());
        return saved;
    }

    /**
     * Super Admin creates a new administrator account.
     */
    public Admin createAdmin(AdminCreationForm form) {
        if (userRepository.existsByEmail(form.email())) {
            throw new ConflictException("Email is already registered: " + form.email());
        }

        String encodedPassword = passwordEncoder.encode(form.password());
        Admin admin = new Admin(form.fullName(), form.email(), encodedPassword, form.role());

        Admin saved = adminRepository.save(admin);
        log.info("Created admin with role: {}", form.role());
        return saved;
    }

    /**
     * Updates profile details for an authenticated user.
     */
    public User updateProfile(Long userId, ProfileUpdateForm form) {
        User user = getUserById(userId);
        user.updateFullName(form.fullName());

        if (user instanceof Passenger passenger && form.phone() != null) {
            passenger.updatePhone(form.phone());
        } else if (user instanceof Driver driver && form.phone() != null) {
            driver.updatePhone(form.phone());
        }

        log.info("Updated profile for user ID: {}", userId);
        return userRepository.save(user);
    }

    /**
     * Changes user password after verifying current password.
     */
    public void changePassword(Long userId, ChangePasswordForm form) {
        User user = getUserById(userId);

        if (!passwordEncoder.matches(form.currentPassword(), user.getPasswordHash())) {
            throw new ValidationException("Current password does not match");
        }
        if (!form.newPassword().equals(form.confirmPassword())) {
            throw new ValidationException("New passwords do not match");
        }

        user.changePasswordHash(passwordEncoder.encode(form.newPassword()));
        userRepository.save(user);
        log.info("Password changed successfully for user ID: {}", userId);
    }

    /**
     * Activates a user account.
     */
    public void activateUser(Long userId) {
        User user = getUserById(userId);
        user.activate();
        userRepository.save(user);
        log.info("Activated user ID: {}", userId);
    }

    /**
     * Deactivates a user account, disabling login access.
     */
    public void deactivateUser(Long userId) {
        User user = getUserById(userId);
        user.deactivate();
        userRepository.save(user);
        log.info("Deactivated user ID: {}", userId);
    }

    /**
     * Records a failed login attempt and locks account if threshold exceeded.
     */
    public void recordFailedLogin(String email) {
        userRepository.findByEmail(email).ifPresent(user -> {
            LocalDateTime now = LocalDateTime.now(clock);
            int nextAttempts = user.getFailedLoginAttempts() + 1;
            boolean shouldLock = nextAttempts >= MAX_FAILED_ATTEMPTS;
            LocalDateTime lockUntil = shouldLock ? now.plusMinutes(LOCKOUT_MINUTES) : null;

            user.recordFailedLogin(lockUntil, shouldLock);
            userRepository.save(user);

            if (shouldLock) {
                log.warn("User account locked due to excessive failed attempts: {}", email);
            }
        });
    }

    /**
     * Resets failed login count upon successful authentication.
     */
    public void recordSuccessfulLogin(String email) {
        userRepository.findByEmail(email).ifPresent(user -> {
            if (user.getFailedLoginAttempts() > 0 || user.getLockedUntil() != null) {
                user.resetFailedLogins();
                userRepository.save(user);
            }
        });
    }

    @Transactional(readOnly = true)
    public User getUserById(Long userId) {
        return userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found with ID: " + userId));
    }

    @Transactional(readOnly = true)
    public User getUserByEmail(String email) {
        return userRepository.findByEmail(email)
                .orElseThrow(() -> new ResourceNotFoundException("User not found with email: " + email));
    }

    @Transactional(readOnly = true)
    public List<User> listAllUsers() {
        return userRepository.findAll();
    }
}
