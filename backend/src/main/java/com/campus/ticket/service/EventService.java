package com.campus.ticket.service;

import com.campus.ticket.entity.Event;
import com.campus.ticket.entity.TicketType;
import com.campus.ticket.repository.EventRepository;
import com.campus.ticket.repository.TicketTypeRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

@Service
public class EventService {
    private final EventRepository eventRepository;
    private final TicketTypeRepository ticketTypeRepository;

    public EventService(EventRepository eventRepository, TicketTypeRepository ticketTypeRepository) {
        this.eventRepository = eventRepository;
        this.ticketTypeRepository = ticketTypeRepository;
    }

    public List<Event> getAllPublishedEvents() {
        return eventRepository.findByStatus("PUBLISHED");
    }

    public Optional<Event> getEventById(Long id) {
        return eventRepository.findById(id);
    }

    public List<Event> getEventsByOrganizer(Long organizerId) {
        return eventRepository.findByOrganizerId(organizerId);
    }

    @Transactional
    public Event createEvent(Event event, List<TicketType> ticketTypes) {
        Event saved = eventRepository.save(event);
        for (TicketType tt : ticketTypes) {
            tt.setEventId(saved.getId());
            ticketTypeRepository.save(tt);
        }
        return saved;
    }

    @Transactional
    public Event updateEvent(Event event) {
        return eventRepository.save(event);
    }

    public List<TicketType> getTicketTypes(Long eventId) {
        return ticketTypeRepository.findByEventId(eventId);
    }

    @Transactional
    public void cancelEvent(Long eventId) {
        eventRepository.findById(eventId).ifPresent(e -> {
            e.setStatus("CANCELLED");
            eventRepository.save(e);
        });
    }
}
