package com.transitflow.util;

import com.transitflow.domain.model.BusStop;
import com.transitflow.domain.model.Route;

import java.util.*;

/**
 * Utility for normalizing city/stop names, resolving regional city aliases
 * (e.g., Bangalore <-> Bengaluru, Mysore <-> Mysuru), and matching both
 * route endpoints and ordered intermediate stops.
 */
public final class CitySearchMatcher {

    private static final List<Set<String>> ALIAS_GROUPS = List.of(
            Set.of("bengaluru", "bangalore", "blr"),
            Set.of("mysuru", "mysore", "mys"),
            Set.of("mangaluru", "mangalore", "mng"),
            Set.of("hubballi", "hubli", "ubl"),
            Set.of("tumakuru", "tumkur"),
            Set.of("belagavi", "belgaum"),
            Set.of("shivamogga", "shimoga"),
            Set.of("kalaburagi", "gulbarga"),
            Set.of("ballari", "bellary"),
            Set.of("vijayapura", "bijapur"),
            Set.of("hosapete", "hospet"),
            Set.of("chikkamagaluru", "chikmagalur"),
            Set.of("ooty", "udhagamandalam", "ootacamund"),
            Set.of("chennai", "madras", "maa"),
            Set.of("mumbai", "bombay", "bom"),
            Set.of("pune", "poona"),
            Set.of("kolkata", "calcutta"),
            Set.of("kochi", "cochin"),
            Set.of("thiruvananthapuram", "trivandrum"),
            Set.of("kozhikode", "calicut"),
            Set.of("visakhapatnam", "vizag"),
            Set.of("vijayawada", "bezawada"),
            Set.of("puducherry", "pondicherry"),
            Set.of("varanasi", "banaras", "benares"),
            Set.of("prayagraj", "allahabad"),
            Set.of("vadodara", "baroda"),
            Set.of("gurugram", "gurgaon")
    );

    private static final Map<String, Set<String>> ALIAS_LOOKUP = buildLookup();

    private CitySearchMatcher() {
    }

    private static Map<String, Set<String>> buildLookup() {
        Map<String, Set<String>> map = new HashMap<>();
        for (Set<String> group : ALIAS_GROUPS) {
            Set<String> unmodifiable = Collections.unmodifiableSet(group);
            for (String alias : group) {
                map.put(alias, unmodifiable);
            }
        }
        return Collections.unmodifiableMap(map);
    }

    /**
     * Normalizes a location string by trimming, collapsing internal whitespace, and lowercasing.
     */
    public static String normalize(String value) {
        if (value == null) {
            return "";
        }
        return value.trim().replaceAll("\\s+", " ").toLowerCase(Locale.ROOT);
    }

    /**
     * Expands a location string into its normalized form plus any known regional aliases.
     */
    public static Set<String> expandTerms(String value) {
        String norm = normalize(value);
        if (norm.isEmpty()) {
            return Collections.emptySet();
        }
        Set<String> group = ALIAS_LOOKUP.get(norm);
        if (group != null) {
            return group;
        }
        // Check if a multi-word stop name contains a known city alias (e.g. "Bengaluru Majestic")
        Set<String> expanded = new LinkedHashSet<>();
        expanded.add(norm);
        for (Set<String> aliasGroup : ALIAS_GROUPS) {
            for (String alias : aliasGroup) {
                if (alias.length() >= 3 && containsWord(norm, alias)) {
                    expanded.addAll(aliasGroup);
                    break;
                }
            }
        }
        return Collections.unmodifiableSet(expanded);
    }

    /**
     * Returns true if two queries refer to the exact same normalized city or alias group.
     */
    public static boolean isSameCity(String first, String second) {
        String normA = normalize(first);
        String normB = normalize(second);
        if (normA.isEmpty() || normB.isEmpty()) {
            return false;
        }
        if (normA.equals(normB)) {
            return true;
        }
        Set<String> groupA = ALIAS_LOOKUP.get(normA);
        return groupA != null && groupA.contains(normB);
    }

    /**
     * Returns true if a stored city/stop name matches the user's search query,
     * supporting case-insensitive matching, regional city aliases, and partial
     * substring matches for queries of at least 3 characters.
     */
    public static boolean matchesLocation(String candidateName, String query) {
        String normCandidate = normalize(candidateName);
        String normQuery = normalize(query);
        if (normCandidate.isEmpty() || normQuery.isEmpty()) {
            return false;
        }
        if (normCandidate.equals(normQuery)) {
            return true;
        }

        Set<String> queryTerms = expandTerms(normQuery);
        Set<String> candidateTerms = expandTerms(normCandidate);

        for (String qt : queryTerms) {
            if (candidateTerms.contains(qt)) {
                return true;
            }
        }

        if (normQuery.length() >= 3) {
            for (String qt : queryTerms) {
                if (qt.length() >= 3 && normCandidate.contains(qt)) {
                    return true;
                }
            }
            for (String ct : candidateTerms) {
                if (ct.length() >= 3 && normQuery.contains(ct)) {
                    return true;
                }
            }
        }
        return false;
    }

    /**
     * Checks whether an active route serves a passenger travelling from {@code sourceQuery}
     * to {@code destinationQuery}, either via direct route endpoints or via ordered intermediate stops.
     */
    public static boolean matchesRouteOrStops(Route route, String sourceQuery, String destinationQuery) {
        if (route == null || !route.isActive()) {
            return false;
        }
        String normSource = normalize(sourceQuery);
        String normDest = normalize(destinationQuery);
        if (normSource.isEmpty() || normDest.isEmpty() || isSameCity(normSource, normDest)) {
            return false;
        }

        List<BusStop> rawStops = route.getStops();
        if (rawStops != null && !rawStops.isEmpty()) {
            List<BusStop> stops = rawStops.stream()
                    .sorted(Comparator.comparingInt(BusStop::getStopOrder))
                    .toList();

            int originIndex = -1;
            for (int i = 0; i < stops.size(); i++) {
                String stopName = stops.get(i).getStopName();
                boolean matchesOrigin = matchesLocation(stopName, normSource)
                        || (i == 0 && matchesLocation(route.getSource(), normSource));
                if (matchesOrigin) {
                    originIndex = i;
                    break;
                }
            }

            if (originIndex >= 0) {
                BusStop originStop = stops.get(originIndex);
                String originStopName = originStop.getStopName();
                for (int j = originIndex + 1; j < stops.size(); j++) {
                    BusStop destStop = stops.get(j);
                    if (destStop.getStopOrder() <= originStop.getStopOrder()) {
                        continue;
                    }
                    String destStopName = destStop.getStopName();
                    boolean matchesDest = matchesLocation(destStopName, normDest)
                            || (j == stops.size() - 1 && matchesLocation(route.getDestination(), normDest));
                    if (matchesDest && !isSameCity(originStopName, destStopName)
                            && !matchesLocation(destStopName, normSource)) {
                        return true;
                    }
                }
            }
            return false;
        }

        return matchesLocation(route.getSource(), normSource)
                && matchesLocation(route.getDestination(), normDest);
    }

    private static boolean containsWord(String text, String word) {
        int idx = text.indexOf(word);
        while (idx >= 0) {
            boolean startOk = idx == 0 || !Character.isLetterOrDigit(text.charAt(idx - 1));
            int endIdx = idx + word.length();
            boolean endOk = endIdx == text.length() || !Character.isLetterOrDigit(text.charAt(endIdx));
            if (startOk && endOk) {
                return true;
            }
            idx = text.indexOf(word, idx + 1);
        }
        return false;
    }
}
