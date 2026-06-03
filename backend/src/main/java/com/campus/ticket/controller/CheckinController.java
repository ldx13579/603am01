package com.campus.ticket.controller;

import com.campus.ticket.dto.CheckinStatsDTO;
import com.campus.ticket.entity.CheckinRecord;
import com.campus.ticket.service.CheckinService;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.Map;

@RestController
@RequestMapping("/api/checkin")
public class CheckinController {
    private final CheckinService checkinService;

    public CheckinController(CheckinService checkinService) {
        this.checkinService = checkinService;
    }

    @PostMapping
    public ResponseEntity<?> checkin(@RequestBody Map<String, String> body) {
        try {
            String orderNo = body.get("orderNo");
            CheckinRecord record = checkinService.checkin(orderNo);
            return ResponseEntity.ok(record);
        } catch (RuntimeException e) {
            return ResponseEntity.badRequest().body(e.getMessage());
        }
    }

    @GetMapping("/stats/{eventId}")
    public ResponseEntity<?> getCheckinStats(
            @PathVariable Long eventId,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime startTime,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime endTime) {
        if (startTime == null && endTime == null) {
            endTime = LocalDateTime.now();
            startTime = endTime.minusMonths(1);
        } else if (startTime == null) {
            startTime = endTime.minusMonths(1);
        } else if (endTime == null) {
            endTime = LocalDateTime.now();
        }
        CheckinStatsDTO stats = checkinService.getCheckinStats(eventId, startTime, endTime);
        return ResponseEntity.ok(stats);
    }
}
