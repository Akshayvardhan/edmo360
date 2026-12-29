package com.edmo360.dashboard;

import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

public interface UniversityEventRepository extends JpaRepository<UniversityEvent, UUID> {

    List<UniversityEvent> findTop10ByEventDateGreaterThanEqualOrderByEventDateAscEventTimeAsc(LocalDate from);
}
