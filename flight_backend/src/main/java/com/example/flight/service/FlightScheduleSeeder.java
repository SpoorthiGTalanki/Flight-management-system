package com.example.flight.service;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import com.example.flight.entity.Aircraft;
import com.example.flight.entity.Airline;
import com.example.flight.entity.Airport;
import com.example.flight.entity.CabinClass;
import com.example.flight.entity.Coupon;
import com.example.flight.entity.DiscountType;
import com.example.flight.entity.Flight;
import com.example.flight.entity.FlightPricing;
import com.example.flight.entity.FlightStatus;
import com.example.flight.repository.AircraftRepository;
import com.example.flight.repository.AirlineRepository;
import com.example.flight.repository.AirportRepository;
import com.example.flight.repository.CouponRepository;
import com.example.flight.repository.FlightPricingRepository;
import com.example.flight.repository.FlightRepository;

/**
 * Ensures realistic, live flight schedule data is always available in Meridian.
 * Whenever a user opens or evaluates the demo, flights for today and the next 14 days
 * are automatically populated, and refreshed daily at midnight.
 */
@Component
@Profile("!test")
public class FlightScheduleSeeder implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(FlightScheduleSeeder.class);

    private final AirportRepository airportRepository;
    private final AirlineRepository airlineRepository;
    private final AircraftRepository aircraftRepository;
    private final FlightRepository flightRepository;
    private final FlightPricingRepository flightPricingRepository;
    private final CouponRepository couponRepository;

    public FlightScheduleSeeder(
            AirportRepository airportRepository,
            AirlineRepository airlineRepository,
            AircraftRepository aircraftRepository,
            FlightRepository flightRepository,
            FlightPricingRepository flightPricingRepository,
            CouponRepository couponRepository) {
        this.airportRepository = airportRepository;
        this.airlineRepository = airlineRepository;
        this.aircraftRepository = aircraftRepository;
        this.flightRepository = flightRepository;
        this.flightPricingRepository = flightPricingRepository;
        this.couponRepository = couponRepository;
    }

    @Override
    @Transactional
    public void run(String... args) {
        log.info("🛫 Checking flight schedule inventory...");
        initMasterData();
        ensureDailyFlights(14);
        initSampleCoupons();
        log.info("✅ Flight schedule inventory ready.");
    }

    /**
     * Nightly scheduled maintenance job: runs at midnight to ensure the 14-day rolling window
     * always has live scheduled flights for users browsing the site.
     */
    @Scheduled(cron = "0 0 0 * * *")
    @Transactional
    public void refreshDailySchedule() {
        log.info("🔄 Running scheduled flight inventory roll-forward...");
        ensureDailyFlights(14);
    }

    private void initMasterData() {
        // Core Hub Airports
        saveAirportIfMissing("BLR", "Kempegowda International Airport", "Bengaluru", "India");
        saveAirportIfMissing("DEL", "Indira Gandhi International Airport", "Delhi", "India");
        saveAirportIfMissing("BOM", "Chhatrapati Shivaji Maharaj International Airport", "Mumbai", "India");
        saveAirportIfMissing("HYD", "Rajiv Gandhi International Airport", "Hyderabad", "India");
        saveAirportIfMissing("MAA", "Chennai International Airport", "Chennai", "India");
        saveAirportIfMissing("CCU", "Netaji Subhash Chandra Bose International Airport", "Kolkata", "India");
        saveAirportIfMissing("DXB", "Dubai International Airport", "Dubai", "United Arab Emirates");
        saveAirportIfMissing("LHR", "Heathrow Airport", "London", "United Kingdom");

        // Major Airlines
        saveAirlineIfMissing("AI", "Air India");
        saveAirlineIfMissing("6E", "IndiGo");
        saveAirlineIfMissing("UK", "Vistara");
        saveAirlineIfMissing("EK", "Emirates");

        // Modern Aircraft Fleet
        saveAircraftIfMissing("A320-AI", "Airbus A320neo", "Airbus", 180);
        saveAircraftIfMissing("A321-6E", "Airbus A321neo", "Airbus", 220);
        saveAircraftIfMissing("B787-UK", "Boeing 787-9 Dreamliner", "Boeing", 290);
        saveAircraftIfMissing("B777-EK", "Boeing 777-300ER", "Boeing", 360);
    }

    private void saveAirportIfMissing(String code, String name, String city, String country) {
        if (!airportRepository.existsById(code)) {
            airportRepository.save(new Airport(code, name, city, country));
        }
    }

    private void saveAirlineIfMissing(String code, String name) {
        if (!airlineRepository.existsById(code)) {
            airlineRepository.save(new Airline(code, name));
        }
    }

    private void saveAircraftIfMissing(String code, String model, String mfr, int capacity) {
        if (aircraftRepository.findByAircraftCode(code).isEmpty()) {
            aircraftRepository.save(Aircraft.builder()
                    .aircraftCode(code)
                    .model(model)
                    .manufacturer(mfr)
                    .totalSeatCapacity(capacity)
                    .active(true)
                    .build());
        }
    }

    private static class RouteTemplate {
        final String flightPrefix;
        final String airlineCode;
        final String from;
        final String to;
        final String aircraftCode;
        final LocalTime depTime;
        final int durationMins;
        final BigDecimal basePrice;

        RouteTemplate(String flightPrefix, String airlineCode, String from, String to,
                      String aircraftCode, LocalTime depTime, int durationMins, BigDecimal basePrice) {
            this.flightPrefix = flightPrefix;
            this.airlineCode = airlineCode;
            this.from = from;
            this.to = to;
            this.aircraftCode = aircraftCode;
            this.depTime = depTime;
            this.durationMins = durationMins;
            this.basePrice = basePrice;
        }
    }

    private void ensureDailyFlights(int daysAhead) {
        List<RouteTemplate> routes = List.of(
                new RouteTemplate("AI-501", "AI", "BLR", "DEL", "A320-AI", LocalTime.of(6, 0), 165, new BigDecimal("5400.00")),
                new RouteTemplate("6E-204", "6E", "BLR", "DEL", "A321-6E", LocalTime.of(11, 30), 160, new BigDecimal("4800.00")),
                new RouteTemplate("UK-812", "UK", "BLR", "DEL", "B787-UK", LocalTime.of(18, 15), 170, new BigDecimal("6200.00")),
                new RouteTemplate("AI-502", "AI", "DEL", "BLR", "A320-AI", LocalTime.of(9, 30), 170, new BigDecimal("5300.00")),
                new RouteTemplate("6E-205", "6E", "DEL", "BLR", "A321-6E", LocalTime.of(15, 0), 165, new BigDecimal("4900.00")),
                new RouteTemplate("6E-411", "6E", "BOM", "BLR", "A321-6E", LocalTime.of(7, 15), 105, new BigDecimal("3900.00")),
                new RouteTemplate("AI-631", "AI", "BLR", "BOM", "A320-AI", LocalTime.of(17, 45), 110, new BigDecimal("4200.00")),
                new RouteTemplate("6E-518", "6E", "HYD", "DEL", "A321-6E", LocalTime.of(8, 0), 135, new BigDecimal("4100.00")),
                new RouteTemplate("UK-871", "UK", "DEL", "BOM", "B787-UK", LocalTime.of(19, 0), 130, new BigDecimal("5500.00")),
                new RouteTemplate("EK-565", "EK", "BLR", "DXB", "B777-EK", LocalTime.of(10, 30), 255, new BigDecimal("14500.00")),
                new RouteTemplate("AI-131", "AI", "BOM", "LHR", "B787-UK", LocalTime.of(13, 0), 570, new BigDecimal("38000.00"))
        );

        LocalDate today = LocalDate.now();

        for (int i = 0; i < daysAhead; i++) {
            LocalDate targetDate = today.plusDays(i);
            String dateSuffix = String.format("%02d%02d", targetDate.getMonthValue(), targetDate.getDayOfMonth());

            for (RouteTemplate r : routes) {
                String flightNumber = r.flightPrefix + "-" + dateSuffix;

                if (!flightRepository.existsByFlightNumberIgnoreCase(flightNumber)) {
                    Airport fromAirport = airportRepository.findById(r.from).orElse(null);
                    Airport toAirport = airportRepository.findById(r.to).orElse(null);
                    Airline airline = airlineRepository.findById(r.airlineCode).orElse(null);
                    Aircraft aircraft = aircraftRepository.findByAircraftCode(r.aircraftCode).orElse(null);

                    if (fromAirport != null && toAirport != null && airline != null && aircraft != null) {
                        LocalDateTime dep = LocalDateTime.of(targetDate, r.depTime);
                        LocalDateTime arr = dep.plusMinutes(r.durationMins);

                        Flight f = new Flight();
                        f.setFlightNumber(flightNumber);
                        f.setAirline(airline);
                        f.setFromAirport(fromAirport);
                        f.setToAirport(toAirport);
                        f.setAircraft(aircraft);
                        f.setDepartureTs(dep);
                        f.setArrivalTs(arr);
                        f.setDurationMins(r.durationMins);
                        f.setStops((short) 0);
                        f.setBasePrice(r.basePrice);
                        f.setAvailableSeats((short) (aircraft.getTotalSeatCapacity() - 15));
                        f.setStatus(FlightStatus.SCHEDULED);

                        Flight savedFlight = flightRepository.save(f);
                        seedFlightPricing(savedFlight, r.basePrice);
                    }
                }
            }
        }
    }

    private void seedFlightPricing(Flight flight, BigDecimal baseFare) {
        // Economy
        flightPricingRepository.save(FlightPricing.builder()
                .flight(flight)
                .seatClass(CabinClass.ECONOMY)
                .baseFare(baseFare)
                .tax(baseFare.multiply(new BigDecimal("0.12")))
                .taxes(baseFare.multiply(new BigDecimal("0.12")))
                .airportFee(new BigDecimal("350.00"))
                .convenienceFee(new BigDecimal("200.00"))
                .baggageFee(BigDecimal.ZERO)
                .discount(BigDecimal.ZERO)
                .effectiveFrom(LocalDateTime.now().minusDays(1))
                .currency("INR")
                .build());

        // Business
        BigDecimal bizFare = baseFare.multiply(new BigDecimal("2.2"));
        flightPricingRepository.save(FlightPricing.builder()
                .flight(flight)
                .seatClass(CabinClass.BUSINESS)
                .baseFare(bizFare)
                .tax(bizFare.multiply(new BigDecimal("0.18")))
                .taxes(bizFare.multiply(new BigDecimal("0.18")))
                .airportFee(new BigDecimal("750.00"))
                .convenienceFee(new BigDecimal("200.00"))
                .baggageFee(BigDecimal.ZERO)
                .discount(BigDecimal.ZERO)
                .effectiveFrom(LocalDateTime.now().minusDays(1))
                .currency("INR")
                .build());
    }

    private void initSampleCoupons() {
        if (!couponRepository.existsByCouponCodeIgnoreCase("FLYNOW10")) {
            Coupon c = Coupon.builder()
                    .couponCode("FLYNOW10")
                    .discountType(DiscountType.PERCENTAGE)
                    .discountValue(new BigDecimal("10.00"))
                    .minimumBookingAmount(new BigDecimal("2500.00"))
                    .maximumDiscount(new BigDecimal("1500.00"))
                    .validFrom(LocalDateTime.now().minusDays(1))
                    .validTo(LocalDateTime.now().plusMonths(6))
                    .usageLimit(1000)
                    .usedCount(0)
                    .active(true)
                    .build();
            couponRepository.save(c);
        }
    }
}
