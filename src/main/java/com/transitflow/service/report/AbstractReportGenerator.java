package com.transitflow.service.report;

import com.transitflow.domain.enums.ReportType;
import com.transitflow.util.CsvWriter;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Objects;

/**
 * Abstract report generator establishing the Template Method pattern per PRD §6.13 and §9.2.
 * The core execution algorithm is defined in the final generate() method.
 */
public abstract class AbstractReportGenerator<R extends Record> {

    /**
     * Template Method defining the skeleton of report execution.
     */
    public final ReportResult<R> generate(ReportFilter filter) {
        Objects.requireNonNull(filter, "ReportFilter cannot be null");

        // 1. Fetch raw query data
        List<R> rawRows = fetch(filter);

        // 2. Optional transform hook
        List<R> transformed = transform(rawRows);

        // 3. Metadata columns
        List<String> headers = columns();

        // 4. Extract string matrix for table view and CSV rendering
        List<List<String>> stringRows = transformed.stream()
                .map(this::extractRowValues)
                .toList();

        return new ReportResult<>(
                reportTitle(),
                reportDescription(),
                headers,
                transformed,
                stringRows,
                LocalDateTime.now()
        );
    }

    /**
     * Serializes this report's tabular result into RFC 4180 CSV text.
     */
    public String renderCsv(ReportResult<R> result) {
        return CsvWriter.writeCsv(result.headers(), result.stringRows());
    }

    public abstract ReportType reportType();

    public abstract String reportTitle();

    public abstract String reportDescription();

    public abstract List<String> columns();

    public abstract List<String> extractRowValues(R row);

    protected abstract List<R> fetch(ReportFilter filter);

    /**
     * Hook method allowing subclasses to post-process rows (e.g. custom sorting, aggregations).
     */
    protected List<R> transform(List<R> rows) {
        return rows;
    }
}
