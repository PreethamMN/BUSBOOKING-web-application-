CREATE TABLE passengers (
    user_id BIGINT PRIMARY KEY,
    passenger_code VARCHAR(30) NOT NULL,
    phone VARCHAR(20),
    CONSTRAINT fk_passengers_user FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE,
    CONSTRAINT uk_passengers_code UNIQUE (passenger_code)
);

CREATE TABLE drivers (
    user_id BIGINT PRIMARY KEY,
    phone VARCHAR(20),
    licence_number VARCHAR(50) NOT NULL,
    licence_expiry DATE NOT NULL,
    availability VARCHAR(30) NOT NULL,
    CONSTRAINT fk_drivers_user FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE,
    CONSTRAINT uk_drivers_licence UNIQUE (licence_number)
);

CREATE TABLE admins (
    user_id BIGINT PRIMARY KEY,
    CONSTRAINT fk_admins_user FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE
);

CREATE TABLE password_reset_tokens (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id BIGINT NOT NULL,
    token_hash VARCHAR(64) NOT NULL,
    expires_at TIMESTAMP NOT NULL,
    used_at TIMESTAMP NULL,
    CONSTRAINT fk_prt_user FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE,
    CONSTRAINT uk_prt_token_hash UNIQUE (token_hash)
);
