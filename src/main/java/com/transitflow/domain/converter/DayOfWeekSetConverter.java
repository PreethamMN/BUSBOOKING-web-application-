package com.transitflow.domain.converter;

import jakarta.persistence.AttributeConverter;
import jakarta.persistence.Converter;

import java.time.DayOfWeek;
import java.util.Arrays;
import java.util.EnumSet;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * JPA AttributeConverter mapping Set&lt;DayOfWeek&gt; to/from a comma-separated string (e.g. "MON,WED,FRI" or "MONDAY,WEDNESDAY").
 */
@Converter
public class DayOfWeekSetConverter implements AttributeConverter<Set<DayOfWeek>, String> {

    @Override
    public String convertToDatabaseColumn(Set<DayOfWeek> attribute) {
        if (attribute == null || attribute.isEmpty()) {
            return "";
        }
        return attribute.stream()
                .sorted()
                .map(DayOfWeek::name)
                .collect(Collectors.joining(","));
    }

    @Override
    public Set<DayOfWeek> convertToEntityAttribute(String dbData) {
        if (dbData == null || dbData.trim().isEmpty()) {
            return EnumSet.noneOf(DayOfWeek.class);
        }
        return Arrays.stream(dbData.split(","))
                .map(String::trim)
                .filter(s -> !s.isEmpty())
                .map(s -> {
                    for (DayOfWeek dow : DayOfWeek.values()) {
                        if (dow.name().equalsIgnoreCase(s) || dow.name().substring(0, 3).equalsIgnoreCase(s)) {
                            return dow;
                        }
                    }
                    return DayOfWeek.valueOf(s.toUpperCase());
                })
                .collect(Collectors.toCollection(() -> EnumSet.noneOf(DayOfWeek.class)));
    }
}
