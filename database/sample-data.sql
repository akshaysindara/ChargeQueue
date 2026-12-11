-- ChargeQueue Sample Demonstration Data (Tamil Nadu, India)
-- NOTE: All stations and chargers below are SAMPLE DEMONSTRATION RECORDS (is_sample_data = TRUE)
-- intended for academic/prototype demonstration and testing.

USE chargequeue;

INSERT IGNORE INTO roles (id, name) VALUES
(1, 'ROLE_DRIVER'),
(2, 'ROLE_ADMIN');

-- Sample Tamil Nadu Charging Stations across 10+ major cities
INSERT IGNORE INTO charging_stations
(id, name, operator_name, address, city, district, state, postal_code, latitude, longitude, contact_info, operating_hours, status, facilities, base_price_per_kwh, is_sample_data)
VALUES
(1, 'Chennai Anna Nagar EV Hub [Sample]', 'ChargeQueue TN Demo', '2nd Avenue, Anna Nagar', 'Chennai', 'Chennai', 'Tamil Nadu', '600040', 13.0850, 80.2101, '+91-44-4000-1001', '24x7', 'OPEN', 'Restroom, Cafe, WiFi, Security', 16.50, TRUE),
(2, 'Chennai OMR Thoraipakkam Fast Charge [Sample]', 'TN GreenGrid Demo', 'Old Mahabalipuram Road, Thoraipakkam', 'Chennai', 'Chennai', 'Tamil Nadu', '600097', 12.9369, 80.2367, '+91-44-4000-1002', '24x7', 'OPEN', 'Lounge, Convenience Store, CCTV', 18.00, TRUE),
(3, 'Coimbatore RS Puram Mobility Point [Sample]', 'Kovai EV Demo', 'DB Road, RS Puram', 'Coimbatore', 'Coimbatore', 'Tamil Nadu', '641002', 11.0086, 76.9510, '+91-422-400-1003', '24x7', 'OPEN', 'Cafe, Restroom, Parking', 15.50, TRUE),
(4, 'Madurai Bypass SuperHub [Sample]', 'Madurai Power Demo', 'NH44 Bypass Road, Ellis Nagar', 'Madurai', 'Madurai', 'Tamil Nadu', '625016', 9.9195, 78.0970, '+91-452-400-1004', '24x7', 'OPEN', 'Food Court, Restroom, Covered Bay', 16.00, TRUE),
(5, 'Tiruchirappalli Central EV Plaza [Sample]', 'Trichy Volt Demo', 'Williams Road, Cantonment', 'Tiruchirappalli', 'Tiruchirappalli', 'Tamil Nadu', '620001', 10.8050, 78.6856, '+91-431-400-1005', '06:00-23:00', 'OPEN', 'Waiting Lounge, Water, Restroom', 15.00, TRUE),
(6, 'Salem Five Roads Highway Charger [Sample]', 'Salem Charge Demo', 'Five Roads Junction, Meyyanur', 'Salem', 'Salem', 'Tamil Nadu', '636004', 11.6745, 78.1322, '+91-427-400-1006', '24x7', 'OPEN', 'Tea Stall, Restroom, Highway Access', 15.75, TRUE),
(7, 'Erode Perundurai Road EV Station [Sample]', 'Kongu EV Demo', 'Perundurai Main Road, Thindal', 'Erode', 'Erode', 'Tamil Nadu', '638012', 11.3204, 77.6845, '+91-424-400-1007', '24x7', 'OPEN', 'Parking, Restroom', 14.80, TRUE),
(8, 'Tirunelveli Vannarpettai Hub [Sample]', 'Nellai Grid Demo', 'Trivandrum High Road, Vannarpettai', 'Tirunelveli', 'Tirunelveli', 'Tamil Nadu', '627003', 8.7274, 77.7280, '+91-462-400-1008', '24x7', 'OPEN', 'Cafe, CCTV, Restroom', 15.25, TRUE),
(9, 'Vellore Katpadi Junction EV Point [Sample]', 'Vellore Volt Demo', 'Katpadi Main Road, Near VIT', 'Vellore', 'Vellore', 'Tamil Nadu', '632014', 12.9692, 79.1559, '+91-416-400-1009', '24x7', 'OPEN', 'Snacks, WiFi, Covered Parking', 16.20, TRUE),
(10, 'Thanjavur Medical College Road Hub [Sample]', 'Cauvery EV Demo', 'Medical College Road', 'Thanjavur', 'Thanjavur', 'Tamil Nadu', '613004', 10.7586, 79.1088, '+91-4362-400-1010', '06:00-22:30', 'OPEN', 'Restroom, Waiting Area', 14.50, TRUE),
(11, 'Kanyakumari Cape Highway Charger [Sample]', 'Cape EV Demo', 'NH44 Kovalam Road, Kanyakumari', 'Kanyakumari', 'Kanyakumari', 'Tamil Nadu', '629702', 8.0883, 77.5385, '+91-4652-400-1011', '24x7', 'OPEN', 'Tourist Info, Restroom, Cafe', 17.00, TRUE);
