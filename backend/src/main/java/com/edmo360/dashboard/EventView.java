package com.edmo360.dashboard;

import com.edmo360.planning.EventType;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.UUID;

public record EventView(UUID id, String title, EventType eventType, String program, LocalDate eventDate,
                        LocalTime eventTime, String location) {

    static EventView of(UniversityEvent e) {
        return new EventView(e.getId(), e.getTitle(), e.getEventType(), e.getProgram(), e.getEventDate(),
                e.getEventTime(), e.getLocation());
    }
}
