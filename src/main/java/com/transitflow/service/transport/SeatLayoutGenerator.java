package com.transitflow.service.transport;

import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Generates human-readable seat designators (1A, 1B, 1C, 1D, 2A...) based on bus capacity and layout geometry.
 */
@Component
public class SeatLayoutGenerator {

    /**
     * Generates an ordered list of seat labels.
     *
     * @param capacity total seat count (e.g. 40)
     * @param seatsPerRow seats per row (e.g. 4 for 2x2 layout, 3 for 2x1 layout)
     * @return ordered list of seat identifiers
     */
    public List<String> generateSeatNumbers(int capacity, int seatsPerRow) {
        if (capacity <= 0) {
            return Collections.emptyList();
        }
        int perRow = seatsPerRow > 0 ? seatsPerRow : 4;
        List<String> seats = new ArrayList<>(capacity);

        int seatCount = 0;
        int rowNumber = 1;

        while (seatCount < capacity) {
            for (int col = 0; col < perRow && seatCount < capacity; col++) {
                char colLetter = (char) ('A' + col);
                seats.add(rowNumber + String.valueOf(colLetter));
                seatCount++;
            }
            rowNumber++;
        }

        return Collections.unmodifiableList(seats);
    }
}
