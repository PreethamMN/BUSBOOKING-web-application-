package com.transitflow.service.transport;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class SeatLayoutGeneratorTest {

    private final SeatLayoutGenerator generator = new SeatLayoutGenerator();

    @Test
    @DisplayName("Generate 40 seats with 4 seats per row produces correct labels from 1A to 10D")
    void generateSeats_40Seats4PerRow() {
        List<String> seats = generator.generateSeatNumbers(40, 4);

        assertThat(seats).hasSize(40);
        assertThat(seats.getFirst()).isEqualTo("1A");
        assertThat(seats.get(1)).isEqualTo("1B");
        assertThat(seats.get(2)).isEqualTo("1C");
        assertThat(seats.get(3)).isEqualTo("1D");
        assertThat(seats.get(4)).isEqualTo("2A");
        assertThat(seats.getLast()).isEqualTo("10D");
    }

    @Test
    @DisplayName("Generate non-multiple capacity cuts off at exact capacity")
    void generateSeats_nonMultipleCapacity() {
        List<String> seats = generator.generateSeatNumbers(10, 3);

        assertThat(seats).hasSize(10);
        assertThat(seats).containsExactly("1A", "1B", "1C", "2A", "2B", "2C", "3A", "3B", "3C", "4A");
    }

    @Test
    @DisplayName("Zero capacity returns empty list")
    void generateSeats_zeroCapacity() {
        List<String> seats = generator.generateSeatNumbers(0, 4);
        assertThat(seats).isEmpty();
    }
}
