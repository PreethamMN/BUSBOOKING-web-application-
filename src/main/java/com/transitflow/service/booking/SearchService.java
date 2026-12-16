package com.transitflow.service.booking;

import com.transitflow.domain.model.Trip;
import com.transitflow.domain.model.TripSeat;
import com.transitflow.dto.BusSearchRequest;
import com.transitflow.dto.SeatView;
import com.transitflow.dto.TripSearchResult;
import com.transitflow.exception.PastJourneyDateException;
import com.transitflow.repository.TripRepository;
import com.transitflow.repository.TripSeatRepository;
import com.transitflow.service.fare.FareBreakdown;
import com.transitflow.service.fare.FareService;
import com.transitflow.util.CitySearchMatcher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;

/**
 * Service providing journey search, filter/sort aggregation, and seat grid views per PRD §6.7 and §6.8.
 */
@Service
@Transactional(readOnly = true)
public class SearchService {

    private final TripRepository tripRepository;
    private final TripSeatRepository tripSeatRepository;
    private final FareService fareService;
    private final Clock clock;

    public SearchService(TripRepository tripRepository,
                         TripSeatRepository tripSeatRepository,
                         FareService fareService,
                         Clock clock) {
        this.tripRepository = tripRepository;
        this.tripSeatRepository = tripSeatRepository;
        this.fareService = fareService;
        this.clock = clock;
    }

    public List<TripSearchResult> search(BusSearchRequest request) {
        LocalDate today = LocalDate.now(clock);
        if (request.date().isBefore(today)) {
            throw new PastJourneyDateException("Journey date cannot be in the past: " + request.date());
        }

        String trimmedSource = request.source().trim();
        String trimmedDestination = request.destination().trim();
        LocalDateTime now = LocalDateTime.now(clock);

        Set<Trip> candidateSet = new LinkedHashSet<>(tripRepository.findSearchCandidateTrips(
                trimmedSource,
                trimmedDestination,
                request.date(),
                now
        ));

        // Expand search to city aliases, partial names, and intermediate route stops
        List<Trip> bookableOnDate = tripRepository.findBookableTripsOnDateWithStops(request.date(), now);
        if (bookableOnDate != null) {
            for (Trip trip : bookableOnDate) {
                if (CitySearchMatcher.matchesRouteOrStops(trip.getRoute(), trimmedSource, trimmedDestination)) {
                    candidateSet.add(trip);
                }
            }
        }

        List<Trip> candidates = new ArrayList<>(candidateSet);
        if (candidates.isEmpty()) {
            return Collections.emptyList();
        }

        List<Long> tripIds = candidates.stream().map(Trip::getId).toList();
        Map<Long, Long> seatCountMap = new HashMap<>();
        List<Object[]> counts = tripSeatRepository.countAvailableSeatsForTrips(tripIds, now);
        for (Object[] row : counts) {
            Long tid = (Long) row[0];
            Long cnt = (Long) row[1];
            seatCountMap.put(tid, cnt);
        }

        List<TripSearchResult> results = new ArrayList<>();
        for (Trip trip : candidates) {
            // Category filter
            if (request.category() != null && trip.getBus().getCategory() != request.category()) {
                continue;
            }

            // Time window filter
            if (request.window() != null && !request.window().matches(trip.getDepartureAt().toLocalTime())) {
                continue;
            }

            long availableSeats = seatCountMap.getOrDefault(trip.getId(), 0L);
            FareBreakdown quote = fareService.quote(trip, 1);
            BigDecimal farePerSeat = quote.perSeat();

            results.add(new TripSearchResult(
                    trip.getId(),
                    trip.getRoute().getCode(),
                    trip.getRoute().getSource(),
                    trip.getRoute().getDestination(),
                    trip.getBus().getCategory(),
                    trip.getBus().getRegistrationNumber(),
                    trip.getBus().getCapacity(),
                    availableSeats,
                    trip.getDepartureAt(),
                    trip.getArrivalAt(),
                    trip.getRoute().getEstDurationMinutes(),
                    farePerSeat
            ));
        }

        // Apply sorting
        if (request.sort() != null) {
            switch (request.sort()) {
                case FARE -> results.sort(Comparator.comparing(TripSearchResult::farePerSeat));
                case DURATION -> results.sort(Comparator.comparingInt(TripSearchResult::durationMinutes));
                case DEPARTURE -> results.sort(Comparator.comparing(TripSearchResult::departureAt));
            }
        } else {
            results.sort(Comparator.comparing(TripSearchResult::departureAt));
        }

        return Collections.unmodifiableList(results);
    }

    /**
     * Finds the earliest upcoming bookable date (within 14 days after {@code fromDate})
     * that serves the requested origin and destination, helpful when today's buses have already departed.
     */
    public Optional<LocalDate> findNextAvailableDate(String source, String destination, LocalDate fromDate) {
        if (source == null || source.isBlank() || destination == null || destination.isBlank() || fromDate == null) {
            return Optional.empty();
        }
        LocalDate today = LocalDate.now(clock);
        LocalDate searchStart = fromDate.isBefore(today) ? today : fromDate.plusDays(1);
        LocalDate searchEnd = searchStart.plusDays(14);
        LocalDateTime now = LocalDateTime.now(clock);

        List<Trip> upcoming = tripRepository.findBookableTripsBetweenDatesWithStops(searchStart, searchEnd, now);
        if (upcoming == null || upcoming.isEmpty()) {
            return Optional.empty();
        }
        return upcoming.stream()
                .filter(trip -> CitySearchMatcher.matchesRouteOrStops(trip.getRoute(), source, destination))
                .map(Trip::getTripDate)
                .findFirst();
    }

    public List<SeatView> getTripSeatViews(Long tripId, int seatsPerRow) {
        LocalDateTime now = LocalDateTime.now(clock);
        List<TripSeat> seats = tripSeatRepository.findByTripIdOrderBySeatNumberAsc(tripId);

        int perRow = seatsPerRow > 0 ? seatsPerRow : 4;
        int aisleSplit = perRow / 2; // e.g. for 4, split is after 2 (col index 1)

        return seats.stream().map(seat -> {
            boolean isAvail = seat.isAvailableAt(now);
            String num = seat.getSeatNumber();
            char colChar = num.charAt(num.length() - 1);
            int colIndex = colChar - 'A';
            boolean aisleGapAfter = (colIndex + 1 == aisleSplit) && (colIndex + 1 < perRow);

            return new SeatView(seat.getSeatNumber(), seat.getStatus(), isAvail, aisleGapAfter);
        }).toList();
    }
}
