package com.chargequeue.config;

import com.chargequeue.entity.*;
import com.chargequeue.repository.*;
import com.chargequeue.service.StationService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;

@Component
@RequiredArgsConstructor
@Slf4j
public class DataInitializer implements CommandLineRunner {

    private final RoleRepository roleRepository;
    private final UserRepository userRepository;
    private final VehicleRepository vehicleRepository;
    private final ChargingStationRepository stationRepository;
    private final ChargerRepository chargerRepository;
    private final StationService stationService;
    private final PasswordEncoder passwordEncoder;

    @Value("${chargequeue.seed.enabled:true}")
    private boolean seedEnabled;

    @Override
    @Transactional
    public void run(String... args) {
        Role driverRole = roleRepository.findByName(RoleName.ROLE_DRIVER)
                .orElseGet(() -> roleRepository.save(Role.builder().name(RoleName.ROLE_DRIVER).build()));
        Role adminRole = roleRepository.findByName(RoleName.ROLE_ADMIN)
                .orElseGet(() -> roleRepository.save(Role.builder().name(RoleName.ROLE_ADMIN).build()));

        if (!seedEnabled) {
            return;
        }

        if (!userRepository.existsByEmailIgnoreCase("admin@chargequeue.in")) {
            userRepository.save(User.builder()
                    .fullName("ChargeQueue Admin")
                    .email("admin@chargequeue.in")
                    .mobileNumber("+91-9840000001")
                    .passwordHash(passwordEncoder.encode("Admin@123"))
                    .role(adminRole)
                    .enabled(true)
                    .build());
        }

        User demoDriver = userRepository.findByEmailIgnoreCase("driver@chargequeue.in")
                .orElseGet(() -> userRepository.save(User.builder()
                        .fullName("Arjun Kumar")
                        .email("driver@chargequeue.in")
                        .mobileNumber("+91-9840000002")
                        .passwordHash(passwordEncoder.encode("Driver@123"))
                        .role(driverRole)
                        .enabled(true)
                        .build()));

        if (vehicleRepository.findByUserIdOrderByCreatedAtDesc(demoDriver.getId()).isEmpty()) {
            vehicleRepository.save(Vehicle.builder()
                    .user(demoDriver)
                    .registrationNumber("TN09EV2026")
                    .manufacturer("Tata")
                    .model("Nexon EV Max")
                    .vehicleCategory(VehicleCategory.SUV)
                    .batteryCapacityKwh(new BigDecimal("40.50"))
                    .currentBatteryPct(new BigDecimal("28.00"))
                    .desiredBatteryPct(new BigDecimal("85.00"))
                    .supportedConnectorType(ConnectorType.CCS2)
                    .maxAcPowerKw(new BigDecimal("7.20"))
                    .maxDcPowerKw(new BigDecimal("50.00"))
                    .efficiencyKwhPer100Km(new BigDecimal("14.50"))
                    .build());
        }

        if (stationRepository.count() == 0) {
            seedTamilNaduSampleStations();
            log.info("Seeded sample Tamil Nadu EV charging stations for demonstration.");
        }
    }

    private void seedTamilNaduSampleStations() {
        List<ChargingStation> stations = List.of(
                buildStation("Chennai Anna Nagar EV Hub [Sample]", "ChargeQueue TN Demo", "2nd Avenue, Anna Nagar", "Chennai", "Chennai", "600040", 13.0850, 80.2101, "+91-44-4000-1001", "24x7", "Restroom, Cafe, WiFi, Security", "16.50"),
                buildStation("Chennai OMR Thoraipakkam Fast Charge [Sample]", "TN GreenGrid Demo", "Old Mahabalipuram Road, Thoraipakkam", "Chennai", "Chennai", "600097", 12.9369, 80.2367, "+91-44-4000-1002", "24x7", "Lounge, Convenience Store, CCTV", "18.00"),
                buildStation("Coimbatore RS Puram Mobility Point [Sample]", "Kovai EV Demo", "DB Road, RS Puram", "Coimbatore", "Coimbatore", "641002", 11.0086, 76.9510, "+91-422-400-1003", "24x7", "Cafe, Restroom, Parking", "15.50"),
                buildStation("Madurai Bypass SuperHub [Sample]", "Madurai Power Demo", "NH44 Bypass Road, Ellis Nagar", "Madurai", "Madurai", "625016", 9.9195, 78.0970, "+91-452-400-1004", "24x7", "Food Court, Restroom, Covered Bay", "16.00"),
                buildStation("Tiruchirappalli Central EV Plaza [Sample]", "Trichy Volt Demo", "Williams Road, Cantonment", "Tiruchirappalli", "Tiruchirappalli", "620001", 10.8050, 78.6856, "+91-431-400-1005", "06:00-23:00", "Waiting Lounge, Water, Restroom", "15.00"),
                buildStation("Salem Five Roads Highway Charger [Sample]", "Salem Charge Demo", "Five Roads Junction, Meyyanur", "Salem", "Salem", "636004", 11.6745, 78.1322, "+91-427-400-1006", "24x7", "Tea Stall, Restroom, Highway Access", "15.75"),
                buildStation("Erode Perundurai Road EV Station [Sample]", "Kongu EV Demo", "Perundurai Main Road, Thindal", "Erode", "Erode", "638012", 11.3204, 77.6845, "+91-424-400-1007", "24x7", "Parking, Restroom", "14.80"),
                buildStation("Tirunelveli Vannarpettai Hub [Sample]", "Nellai Grid Demo", "Trivandrum High Road, Vannarpettai", "Tirunelveli", "Tirunelveli", "627003", 8.7274, 77.7280, "+91-462-400-1008", "24x7", "Cafe, CCTV, Restroom", "15.25"),
                buildStation("Vellore Katpadi Junction EV Point [Sample]", "Vellore Volt Demo", "Katpadi Main Road, Near VIT", "Vellore", "Vellore", "632014", 12.9692, 79.1559, "+91-416-400-1009", "24x7", "Snacks, WiFi, Covered Parking", "16.20"),
                buildStation("Thanjavur Medical College Road Hub [Sample]", "Cauvery EV Demo", "Medical College Road", "Thanjavur", "Thanjavur", "613004", 10.7586, 79.1088, "+91-4362-400-1010", "06:00-22:30", "Restroom, Waiting Area", "14.50"),
                buildStation("Kanyakumari Cape Highway Charger [Sample]", "Cape EV Demo", "NH44 Kovalam Road, Kanyakumari", "Kanyakumari", "Kanyakumari", "629702", 8.0883, 77.5385, "+91-4652-400-1011", "24x7", "Tourist Info, Restroom, Cafe", "17.00")
        );

        int idx = 1;
        for (ChargingStation st : stations) {
            ChargingStation saved = stationRepository.save(st);
            createSampleChargers(saved, idx++);
            stationService.refreshStationAvailability(saved.getId());
        }
    }

    private ChargingStation buildStation(String name, String operator, String address, String city, String district,
                                         String postal, double lat, double lng, String contact, String hours,
                                         String facilities, String price) {
        return ChargingStation.builder()
                .name(name)
                .operatorName(operator)
                .address(address)
                .city(city)
                .district(district)
                .state("Tamil Nadu")
                .postalCode(postal)
                .latitude(lat)
                .longitude(lng)
                .contactInfo(contact)
                .operatingHours(hours)
                .status(StationStatus.OPEN)
                .facilities(facilities)
                .basePricePerKwh(new BigDecimal(price))
                .isSampleData(true)
                .build();
    }

    private void createSampleChargers(ChargingStation station, int idx) {
        BigDecimal base = station.getBasePricePerKwh();
        List<Charger> chargers = List.of(
                Charger.builder().station(station).chargerCode("P" + idx + "-DC1").connectorType(ConnectorType.CCS2).chargerType(ChargerType.DC).powerRatingKw(new BigDecimal("60.00")).status(ChargerStatus.AVAILABLE).pricePerKwh(base.add(new BigDecimal("2.00"))).build(),
                Charger.builder().station(station).chargerCode("P" + idx + "-DC2").connectorType(ConnectorType.CCS2).chargerType(ChargerType.DC).powerRatingKw(new BigDecimal("30.00")).status(idx % 3 == 0 ? ChargerStatus.OCCUPIED : ChargerStatus.AVAILABLE).pricePerKwh(base).build(),
                Charger.builder().station(station).chargerCode("P" + idx + "-AC1").connectorType(ConnectorType.TYPE_2).chargerType(ChargerType.AC).powerRatingKw(new BigDecimal("22.00")).status(ChargerStatus.AVAILABLE).pricePerKwh(base.subtract(new BigDecimal("2.00"))).build(),
                Charger.builder().station(station).chargerCode("P" + idx + "-DC3").connectorType(ConnectorType.CHADEMO).chargerType(ChargerType.DC).powerRatingKw(new BigDecimal("50.00")).status(idx % 4 == 0 ? ChargerStatus.OUT_OF_SERVICE : ChargerStatus.AVAILABLE).pricePerKwh(base).build()
        );
        chargerRepository.saveAll(chargers);
    }
}
