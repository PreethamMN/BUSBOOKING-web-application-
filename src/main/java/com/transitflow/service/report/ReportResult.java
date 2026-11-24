package com.transitflow.service.report;

import java.time.LocalDateTime;
import java.util.List;

/**
 * Report generation outcome bundling metadata, typed record rows, and formatted string cells.
 */
public record ReportResult<R extends Record>(
        String title,
        String description,
        List<String> headers,
        List<R> rows,
        List<List<String>> stringRows,
        LocalDateTime generatedAt
) {
}
