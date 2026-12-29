package com.edmo360.dashboard;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api")
public class DashboardController {

    private final DashboardService dashboard;

    public DashboardController(DashboardService dashboard) {
        this.dashboard = dashboard;
    }

    @GetMapping("/dashboard")
    public DashboardView overview() {
        return dashboard.overview();
    }

    /** Open to Admissions Advisors as well: the public calendar holds no campaign data. */
    @GetMapping("/events")
    public List<EventView> events() {
        return dashboard.upcomingEvents();
    }
}
