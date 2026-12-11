package com.chargequeue.controller;

import com.chargequeue.dto.SessionDtos;
import com.chargequeue.security.UserPrincipal;
import com.chargequeue.service.ChargingSessionService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/sessions")
@RequiredArgsConstructor
public class ChargingSessionController {

    private final ChargingSessionService sessionService;

    @PostMapping("/start")
    public ResponseEntity<SessionDtos.ChargingSessionResponse> startSession(
            @AuthenticationPrincipal UserPrincipal principal,
            @RequestBody SessionDtos.StartSessionRequest request) {
        boolean isAdmin = "ROLE_ADMIN".equals(principal.getRoleName());
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(sessionService.startSession(principal.getId(), request, isAdmin));
    }

    @GetMapping("/my")
    public ResponseEntity<List<SessionDtos.ChargingSessionResponse>> getMySessions(
            @AuthenticationPrincipal UserPrincipal principal) {
        return ResponseEntity.ok(sessionService.getMySessions(principal.getId()));
    }

    @GetMapping("/{id}")
    public ResponseEntity<SessionDtos.ChargingSessionResponse> getSession(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable Long id) {
        boolean isAdmin = "ROLE_ADMIN".equals(principal.getRoleName());
        return ResponseEntity.ok(sessionService.getSessionById(id, principal.getId(), isAdmin));
    }

    @PutMapping("/{id}/complete")
    public ResponseEntity<SessionDtos.ChargingSessionResponse> completeSession(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable Long id,
            @RequestBody(required = false) SessionDtos.CompleteSessionRequest request) {
        boolean isAdmin = "ROLE_ADMIN".equals(principal.getRoleName());
        return ResponseEntity.ok(sessionService.completeSession(id, principal.getId(), isAdmin, request));
    }
}
