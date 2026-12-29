package com.edmo360.demo;

import com.edmo360.auth.RoleName;
import com.edmo360.auth.RoleRepository;
import com.edmo360.auth.User;
import com.edmo360.auth.UserRepository;
import com.edmo360.campaign.AssetService;
import com.edmo360.campaign.CampaignService;
import com.edmo360.campaign.LaunchService;
import com.edmo360.campaign.PlanService;
import com.edmo360.campaign.dto.AssetEditRequest;
import com.edmo360.campaign.dto.CampaignView;
import com.edmo360.campaign.dto.PlanUpdateRequest;
import com.edmo360.common.TimeSource;
import com.edmo360.dashboard.UniversityEvent;
import com.edmo360.dashboard.UniversityEventRepository;
import com.edmo360.planning.Brief;
import com.edmo360.planning.Channel;
import com.edmo360.planning.EventType;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.UUID;

/**
 * Fills an empty database with fictional data. Campaigns go through the same services as real ones,
 * so the samples obey every gate and have a real audit trail.
 */
@Component
@ConditionalOnProperty("edmo.demo.enabled")
public class DemoDataSeeder implements ApplicationRunner {

    public static final String MANAGER_EMAIL = "priya.nair@example.edu";
    public static final String ADVISOR_EMAIL = "daniel.ortiz@example.edu";

    private static final Logger LOG = LoggerFactory.getLogger(DemoDataSeeder.class);

    private final UserRepository users;
    private final RoleRepository roles;
    private final PasswordEncoder passwords;
    private final CampaignService campaigns;
    private final PlanService plans;
    private final AssetService assets;
    private final LaunchService launches;
    private final UniversityEventRepository events;
    private final TimeSource time;
    private final DemoProperties properties;

    public DemoDataSeeder(UserRepository users, RoleRepository roles, PasswordEncoder passwords, CampaignService campaigns,
                          PlanService plans, AssetService assets, LaunchService launches,
                          UniversityEventRepository events, TimeSource time, DemoProperties properties) {
        this.users = users;
        this.roles = roles;
        this.passwords = passwords;
        this.campaigns = campaigns;
        this.plans = plans;
        this.assets = assets;
        this.launches = launches;
        this.events = events;
        this.time = time;
        this.properties = properties;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        if (users.count() > 0) {
            return;
        }
        User priya = addUser(MANAGER_EMAIL, "Priya Nair", RoleName.MARKETING_MANAGER);
        User marcus = addUser("marcus.webb@example.edu", "Marcus Webb", RoleName.MARKETING_MANAGER);
        addUser(ADVISOR_EMAIL, "Daniel Ortiz", RoleName.ADMISSIONS_ADVISOR);

        LocalDate today = time.today();
        seedCalendar(today);

        // Launched, goal met.
        UUID nursing = create(marcus, 12, "Nursing Career Changers Webinar", EventType.WEBINAR, "MS in Nursing",
                today.plusDays(16), "18:00", "Working professionals moving into nursing", 420, 3600);
        at(11, 4, () -> plans.applyOptimization(nursing, marcus));
        at(11, 3, () -> plans.approve(nursing, marcus));
        at(10, 6, () -> approveAll(nursing, priya));
        at(9, 2, () -> launches.launch(nursing, priya));

        // Launched, slightly under goal.
        UUID openHouse = create(priya, 9, "Spring Undergraduate Open House", EventType.OPEN_HOUSE, "Undergraduate Studies",
                today.plusDays(38), "10:00", "High school juniors, seniors and their families", 800, 7500);
        at(8, 5, () -> plans.approve(openHouse, priya));
        at(7, 3, () -> approveAll(openHouse, priya));
        at(6, 1, () -> launches.launch(openHouse, priya));

        // In review: some assets approved, one blocked by a compliance check.
        UUID dataScience = create(priya, 5, "Data Science Admissions Info Session", EventType.INFO_SESSION,
                "MS in Data Science", today.plusDays(27), "12:30", "Recent graduates in STEM subjects", 350, 3000);
        at(4, 6, () -> plans.applyOptimization(dataScience, priya));
        at(4, 5, () -> plans.approve(dataScience, priya));
        at(3, 4, () -> approve(dataScience, priya, Channel.EMAIL, Channel.ORGANIC_SOCIAL, Channel.META_ADS));
        at(2, 2, () -> editHeadline(dataScience, marcus, Channel.GOOGLE_SEARCH, "Guaranteed Data Science Jobs After Graduation"));

        // Planning.
        UUID cyber = create(marcus, 3, "Cybersecurity Skills Workshop", EventType.WORKSHOP, "Cybersecurity Certificate",
                today.plusDays(45), "17:30", "IT professionals aged 25-45", 180, 2200);
        at(1, 7, () -> plans.update(cyber, List.of(
                new PlanUpdateRequest.Item(Channel.LINKEDIN_ADS, new BigDecimal("330"), false)), marcus));
        LOG.info("Added fictional demo data. Sign in as {} or {}", MANAGER_EMAIL, ADVISOR_EMAIL);
    }

    private User addUser(String email, String name, RoleName role) {
        return users.save(new User(email, name, passwords.encode(properties.password()), roles.findByName(role), time.now()));
    }

    private void seedCalendar(LocalDate today) {
        // The date from the sample brief, for as long as it lies ahead.
        LocalDate sample = LocalDate.of(2027, 1, 14);
        LocalDate mbaWebinar = sample.isAfter(today) ? sample : today.plusDays(15);
        events.saveAll(List.of(
                event("Online MBA Admissions Webinar", EventType.WEBINAR, "Online MBA", mbaWebinar, "18:00", "Online"),
                event("Nursing Career Changers Webinar", EventType.WEBINAR, "MS in Nursing", today.plusDays(16), "18:00", "Online"),
                event("Financial Aid Drop-in", EventType.INFO_SESSION, "All programs", today.plusDays(21), "15:00", "Student Center, Room 204"),
                event("Data Science Admissions Info Session", EventType.INFO_SESSION, "MS in Data Science", today.plusDays(27), "12:30", "Online"),
                event("Spring Undergraduate Open House", EventType.OPEN_HOUSE, "Undergraduate Studies", today.plusDays(38), "10:00", "Main Campus"),
                event("Cybersecurity Skills Workshop", EventType.WORKSHOP, "Cybersecurity Certificate", today.plusDays(45), "17:30", "Innovation Hall"),
                event("Engineering Campus Tour", EventType.CAMPUS_TOUR, "BS in Engineering", today.plusDays(52), "09:30", "Engineering Quad")));
    }

    private static UniversityEvent event(String title, EventType type, String program, LocalDate date, String at, String location) {
        return new UniversityEvent(title, type, program, date, LocalTime.parse(at), location);
    }

    private UUID create(User user, int daysAgo, String title, EventType type, String program, LocalDate date,
                        String at, String audience, int goal, int budget) {
        UUID[] id = new UUID[1];
        at(daysAgo, 0, () -> id[0] = campaigns.create(new Brief(title, type, program, date, LocalTime.parse(at),
                audience, goal, BigDecimal.valueOf(budget)), user).id());
        return id[0];
    }

    private void at(int daysAgo, int hoursAgo, Runnable action) {
        time.runAt(Duration.ofDays(daysAgo).plusHours(hoursAgo), action);
    }

    private void approveAll(UUID id, User user) {
        campaigns.find(id).assets().forEach(asset -> assets.approve(id, asset.id(), asset.revision(), user));
    }

    private void approve(UUID id, User user, Channel... channels) {
        List<Channel> chosen = List.of(channels);
        campaigns.find(id).assets().stream()
                .filter(asset -> asset.channel() != null && chosen.contains(asset.channel()))
                .forEach(asset -> assets.approve(id, asset.id(), asset.revision(), user));
    }

    private void editHeadline(UUID id, User user, Channel channel, String headline) {
        CampaignView.Asset asset = campaigns.find(id).assets().stream()
                .filter(a -> a.channel() == channel).findFirst().orElseThrow();
        assets.edit(id, asset.id(), new AssetEditRequest(asset.revision(), headline, asset.primaryText(),
                asset.description(), asset.callToAction(), null, null), user);
    }
}
