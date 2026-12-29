package com.edmo360.dashboard;

import com.edmo360.planning.EventType;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.UUID;

/** An entry in the university calendar. Not every event has a campaign. */
@Entity
@Table(name = "university_events")
public class UniversityEvent {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    private String title;

    @Enumerated(EnumType.STRING)
    private EventType eventType;

    private String program;
    private LocalDate eventDate;
    private LocalTime eventTime;
    private String location;

    protected UniversityEvent() {
    }

    public UniversityEvent(String title, EventType eventType, String program, LocalDate eventDate,
                           LocalTime eventTime, String location) {
        this.title = title;
        this.eventType = eventType;
        this.program = program;
        this.eventDate = eventDate;
        this.eventTime = eventTime;
        this.location = location;
    }

    public UUID getId() {
        return id;
    }

    public String getTitle() {
        return title;
    }

    public EventType getEventType() {
        return eventType;
    }

    public String getProgram() {
        return program;
    }

    public LocalDate getEventDate() {
        return eventDate;
    }

    public LocalTime getEventTime() {
        return eventTime;
    }

    public String getLocation() {
        return location;
    }
}
