package com.transitflow.util;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

@DisplayName("RFC 4180 CsvWriter Unit Tests")
class CsvWriterTest {

    @Test
    @DisplayName("Should write simple tabular data with CRLF lines")
    void shouldWriteSimpleCsv() {
        List<String> headers = List.of("ID", "Name", "City");
        List<List<String>> rows = List.of(
                List.of("1", "Alice", "Bengaluru"),
                List.of("2", "Bob", "Mysuru")
        );

        String csv = CsvWriter.writeCsv(headers, rows);

        assertEquals("ID,Name,City\r\n1,Alice,Bengaluru\r\n2,Bob,Mysuru\r\n", csv);
    }

    @Test
    @DisplayName("Should quote fields containing commas")
    void shouldQuoteFieldsWithCommas() {
        List<String> headers = List.of("Route", "Via");
        List<List<String>> rows = List.of(
                List.of("Express", "Mandya, Ramanagara")
        );

        String csv = CsvWriter.writeCsv(headers, rows);

        assertTrue(csv.contains("\"Mandya, Ramanagara\""));
    }

    @Test
    @DisplayName("Should escape internal double quotes by doubling them")
    void shouldEscapeQuotes() {
        List<String> headers = List.of("Title", "Description");
        List<List<String>> rows = List.of(
                List.of("Discount", "Flat 10% \"Super\" Saver")
        );

        String csv = CsvWriter.writeCsv(headers, rows);

        assertTrue(csv.contains("\"Flat 10% \"\"Super\"\" Saver\""));
    }

    @Test
    @DisplayName("Should quote fields with newlines")
    void shouldQuoteFieldsWithNewlines() {
        List<String> headers = List.of("Notes");
        List<List<String>> rows = List.of(
                List.of("Line 1\nLine 2")
        );

        String csv = CsvWriter.writeCsv(headers, rows);

        assertTrue(csv.contains("\"Line 1\nLine 2\""));
    }

    @Test
    @DisplayName("Should handle null and empty values gracefully")
    void shouldHandleNullAndEmpty() {
        List<String> headers = List.of("Col1", "Col2");
        List<List<String>> rows = List.of(
                java.util.Arrays.asList(null, "")
        );

        String csv = CsvWriter.writeCsv(headers, rows);

        assertEquals("Col1,Col2\r\n,\r\n", csv);
    }
}
