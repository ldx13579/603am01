package com.campus.ticket.controller;

import com.campus.ticket.dto.CheckinStatsDTO;
import com.campus.ticket.entity.CheckinRecord;
import com.campus.ticket.service.CheckinService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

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
    public ResponseEntity<?> getCheckinStats(@PathVariable Long eventId) {
        CheckinStatsDTO stats = checkinService.getCheckinStats(eventId);
        return ResponseEntity.ok(stats);
    }
}
