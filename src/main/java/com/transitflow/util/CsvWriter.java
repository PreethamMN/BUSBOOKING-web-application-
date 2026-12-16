package com.transitflow.util;

import java.util.List;

/**
 * Lightweight RFC 4180 compliant CSV serializer with proper quoting, escaping, and line wrapping.
 * Implemented in pure Java without third-party dependencies per PRD §6.13 and §8.
 */
public final class CsvWriter {

    private CsvWriter() {}

    /**
     * Serializes header columns and string rows into a CSV formatted string.
     */
    public static String writeCsv(List<String> headers, List<List<String>> rows) {
        StringBuilder sb = new StringBuilder();

        // Header line
        if (headers != null && !headers.isEmpty()) {
            appendRow(sb, headers);
        }

        // Data rows
        if (rows != null) {
            for (List<String> row : rows) {
                appendRow(sb, row);
            }
        }

        return sb.toString();
    }

    private static void appendRow(StringBuilder sb, List<String> cells) {
        for (int i = 0; i < cells.size(); i++) {
            if (i > 0) {
                sb.append(',');
            }
            sb.append(escapeValue(cells.get(i)));
        }
        sb.append("\r\n");
    }

    /**
     * Escapes a single cell value according to RFC 4180:
     * - If the value contains commas, quotes, or newlines, enclose in double quotes.
     * - Double quotes within the value are escaped as double-double quotes ("").
     */
    public static String escapeValue(String value) {
        if (value == null) {
            return "";
        }

        // CSV Formula injection protection: neutralize formula triggers (=, +, -, @) while preserving pure numbers
        if (!value.isEmpty()) {
            char first = value.charAt(0);
            boolean isFormulaTrigger = first == '=' || first == '@' || first == '+'
                    || (first == '-' && !value.matches("^-\\d+(\\.\\d+)?$"));
            if (isFormulaTrigger) {
                value = "\t" + value;
            }
        }

        boolean containsSpecialChar = value.contains(",") || value.contains("\"")
                || value.contains("\n") || value.contains("\r");

        if (!containsSpecialChar) {
            return value;
        }

        String escaped = value.replace("\"", "\"\"");
        return "\"" + escaped + "\"";
    }
}
