package com.chargequeue.controller;

import com.chargequeue.dto.*;
import com.chargequeue.service.AdminService;
import com.chargequeue.service.StationService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/admin")
@PreAuthorize("hasRole('ADMIN')")
@RequiredArgsConstructor
public class AdminController {

    private final AdminService adminService;
    private final StationService stationService;

    @GetMapping("/dashboard")
    public ResponseEntity<AdminDtos.AdminDashboardResponse> getDashboard() {
        return ResponseEntity.ok(adminService.getDashboardMetrics());
    }

    @GetMapping("/users")
    public ResponseEntity<List<AuthDtos.UserProfileResponse>> getAllUsers() {
        return ResponseEntity.ok(adminService.getAllUsers());
    }

    @GetMapping("/vehicles")
    public ResponseEntity<List<VehicleDtos.VehicleResponse>> getAllVehicles() {
        return ResponseEntity.ok(adminService.getAllVehicles());
    }

    @GetMapping("/bookings")
    public ResponseEntity<List<BookingDtos.BookingResponse>> getAllBookings() {
        return ResponseEntity.ok(adminService.getAllBookings());
    }

    @GetMapping("/sessions")
    public ResponseEntity<List<SessionDtos.ChargingSessionResponse>> getAllSessions() {
        return ResponseEntity.ok(adminService.getAllSessions());
    }

    @GetMapping("/queues")
    public ResponseEntity<List<QueueDtos.QueueEntryResponse>> getAllQueues() {
        return ResponseEntity.ok(adminService.getAllActiveQueues());
    }

    @GetMapping("/stations")
    public ResponseEntity<List<StationDtos.StationResponse>> getAllStations() {
        return ResponseEntity.ok(stationService.getAllStations(null));
    }
}
