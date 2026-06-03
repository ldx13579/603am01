package com.campus.ticket.controller;

import com.campus.ticket.entity.Event;
import com.campus.ticket.entity.TicketType;
import com.campus.ticket.service.EventService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/events")
public class EventController {
    private final EventService eventService;

    public EventController(EventService eventService) {
        this.eventService = eventService;
    }

    @GetMapping
    public List<Event> listPublishedEvents() {
        return eventService.getAllPublishedEvents();
    }

    @GetMapping("/{id}")
    public ResponseEntity<?> getEvent(@PathVariable Long id) {
        return eventService.getEventById(id)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    @GetMapping("/{id}/tickets")
    public List<TicketType> getTicketTypes(@PathVariable Long id) {
        return eventService.getTicketTypes(id);
    }

    @GetMapping("/organizer/{organizerId}")
    public List<Event> getOrganizerEvents(@PathVariable Long organizerId) {
        return eventService.getEventsByOrganizer(organizerId);
    }

    @PostMapping
    public ResponseEntity<?> createEvent(@RequestBody Map<String, Object> body) {
        try {
            Event event = new Event();
            event.setTitle((String) body.get("title"));
            event.setDescription((String) body.get("description"));
            event.setVenue((String) body.get("venue"));
            event.setEventTime(java.time.LocalDateTime.parse((String) body.get("eventTime")));
            event.setOrganizerId(Long.valueOf(body.get("organizerId").toString()));

            @SuppressWarnings("unchecked")
            List<Map<String, Object>> ticketTypesData = (List<Map<String, Object>>) body.get("ticketTypes");
            List<TicketType> ticketTypes = new java.util.ArrayList<>();
            if (ticketTypesData != null) {
                for (Map<String, Object> ttData : ticketTypesData) {
                    TicketType tt = new TicketType();
                    tt.setName((String) ttData.get("name"));
                    tt.setPrice(new java.math.BigDecimal(ttData.get("price").toString()));
                    tt.setStock(Integer.valueOf(ttData.get("stock").toString()));
                    ticketTypes.add(tt);
                }
            }

            Event saved = eventService.createEvent(event, ticketTypes);
            return ResponseEntity.ok(saved);
        } catch (Exception e) {
            return ResponseEntity.badRequest().body("创建活动失败: " + e.getMessage());
        }
    }

    @PutMapping("/{id}/cancel")
    public ResponseEntity<?> cancelEvent(@PathVariable Long id) {
        eventService.cancelEvent(id);
        return ResponseEntity.ok("活动已取消");
    }
}
