package com.transitflow.service.report;

import com.transitflow.domain.enums.ReportType;
import org.springframework.stereotype.Service;

import java.util.Collections;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/**
 * Default implementation of ReportService routing requests to matching AbstractReportGenerator strategy beans.
 */
@Service
public class DefaultReportService implements ReportService {

    private final Map<ReportType, AbstractReportGenerator<?>> generatorMap;

    public DefaultReportService(List<AbstractReportGenerator<?>> generators) {
        Map<ReportType, AbstractReportGenerator<?>> map = new EnumMap<>(ReportType.class);
        for (AbstractReportGenerator<?> gen : generators) {
            map.put(gen.reportType(), gen);
        }
        this.generatorMap = Collections.unmodifiableMap(map);
    }

    @Override
    public ReportResult<?> generateReport(ReportType type, ReportFilter filter) {
        AbstractReportGenerator<?> generator = getGenerator(type);
        return generator.generate(filter);
    }

    @Override
    public String exportCsv(ReportType type, ReportFilter filter) {
        AbstractReportGenerator<?> generator = getGenerator(type);
        return generateAndRenderCsv(generator, filter);
    }

    @SuppressWarnings("unchecked")
    private <R extends Record> String generateAndRenderCsv(AbstractReportGenerator<R> generator, ReportFilter filter) {
        ReportResult<R> result = generator.generate(filter);
        return generator.renderCsv(result);
    }

    @Override
    public AbstractReportGenerator<?> getGenerator(ReportType type) {
        AbstractReportGenerator<?> generator = generatorMap.get(type);
        if (generator == null) {
            throw new IllegalArgumentException("No report generator registered for type: " + type);
        }
        return generator;
    }
}
