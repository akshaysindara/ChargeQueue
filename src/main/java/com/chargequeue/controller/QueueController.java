package com.chargequeue.controller;

import com.chargequeue.dto.QueueDtos;
import com.chargequeue.security.UserPrincipal;
import com.chargequeue.service.QueueService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/queue")
@RequiredArgsConstructor
public class QueueController {

    private final QueueService queueService;

    @GetMapping("/station/{stationId}")
    public ResponseEntity<List<QueueDtos.QueueEntryResponse>> getStationQueue(@PathVariable Long stationId) {
        return ResponseEntity.ok(queueService.getStationQueue(stationId));
    }

    @GetMapping("/my")
    public ResponseEntity<List<QueueDtos.QueueEntryResponse>> getMyQueues(@AuthenticationPrincipal UserPrincipal principal) {
        return ResponseEntity.ok(queueService.getUserQueueEntries(principal.getId()));
    }

    @PostMapping("/join")
    public ResponseEntity<QueueDtos.QueueEntryResponse> joinQueue(
            @AuthenticationPrincipal UserPrincipal principal,
            @Valid @RequestBody QueueDtos.JoinQueueRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(queueService.joinQueue(principal.getId(), request));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> leaveQueue(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable Long id) {
        boolean isAdmin = "ROLE_ADMIN".equals(principal.getRoleName());
        queueService.leaveQueue(principal.getId(), id, isAdmin);
        return ResponseEntity.noContent().build();
    }
}
