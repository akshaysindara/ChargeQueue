package com.chargequeue.controller;

import com.chargequeue.dto.BookingDtos;
import com.chargequeue.security.UserPrincipal;
import com.chargequeue.service.BookingService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/bookings")
@RequiredArgsConstructor
public class BookingController {

    private final BookingService bookingService;

    @PostMapping
    public ResponseEntity<BookingDtos.BookingResponse> createBooking(
            @AuthenticationPrincipal UserPrincipal principal,
            @Valid @RequestBody BookingDtos.CreateBookingRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(bookingService.createBooking(principal.getId(), request));
    }

    @GetMapping("/my")
    public ResponseEntity<List<BookingDtos.BookingResponse>> getMyBookings(@AuthenticationPrincipal UserPrincipal principal) {
        return ResponseEntity.ok(bookingService.getMyBookings(principal.getId()));
    }

    @GetMapping("/{id}")
    public ResponseEntity<BookingDtos.BookingResponse> getBooking(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable Long id) {
        boolean isAdmin = "ROLE_ADMIN".equals(principal.getRoleName());
        return ResponseEntity.ok(bookingService.getBookingById(id, principal.getId(), isAdmin));
    }

    @PutMapping("/{id}/cancel")
    public ResponseEntity<BookingDtos.BookingResponse> cancelBooking(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable Long id) {
        boolean isAdmin = "ROLE_ADMIN".equals(principal.getRoleName());
        return ResponseEntity.ok(bookingService.cancelBooking(id, principal.getId(), isAdmin));
    }
}
