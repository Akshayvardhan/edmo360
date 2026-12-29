package com.edmo360.planning;

import com.edmo360.support.TestData;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class RecommendationEngineTest {

    private final RecommendationEngine engine = new RecommendationEngine(TestData.ASSUMPTIONS);

    @Test
    void sameBriefAlwaysGivesTheSamePlan() {
        assertThat(engine.recommend(TestData.mbaWebinar())).isEqualTo(engine.recommend(TestData.mbaWebinar()));
    }

    @Test
    void professionalAudienceGetsAllSixChannelsIncludingLinkedIn() {
        assertThat(engine.recommend(TestData.mbaWebinar())).hasSize(6)
                .extracting(ChannelRecommendation::channel).contains(Channel.LINKEDIN_ADS);
    }

    @Test
    void undergraduateAudienceLeavesOutLinkedIn() {
        List<ChannelRecommendation> plan = engine.recommend(brief("Undergraduate Studies", "High school seniors", 5000));

        assertThat(plan).hasSize(5).extracting(ChannelRecommendation::channel).doesNotContain(Channel.LINKEDIN_ADS);
    }

    @ParameterizedTest
    @CsvSource({"100", "750", "1999.99", "4000", "987654.32"})
    void recommendsFourToSixChannelsAndAllocatesExactlyTheBudget(BigDecimal budget) {
        List<ChannelRecommendation> plan = engine.recommend(new Brief("Any campaign", EventType.WEBINAR, "Online MBA",
                LocalDate.of(2027, 1, 14), LocalTime.NOON, "Working professionals", 100, budget));

        assertThat(plan).hasSizeBetween(4, 6);
        assertThat(plan.stream().map(ChannelRecommendation::recommendedBudget).reduce(BigDecimal.ZERO, BigDecimal::add))
                .isEqualByComparingTo(budget);
    }

    @Test
    void explanationsNameTheProgramAndLeaveNoPlaceholders() {
        assertThat(engine.recommend(TestData.mbaWebinar())).allSatisfy(r ->
                assertThat(r.rationale() + r.audience()).doesNotContain("{", "}"));
        assertThat(engine.recommend(TestData.mbaWebinar()).stream()
                .filter(r -> r.channel() == Channel.GOOGLE_SEARCH).findFirst().orElseThrow().rationale())
                .isEqualTo("Recommended because users searching for Online MBA programs demonstrate high enrollment intent.");
    }

    @Test
    void onCampusEventsCostMorePerRegistration() {
        Brief tour = new Brief("Campus tour", EventType.CAMPUS_TOUR, "Online MBA", LocalDate.of(2027, 1, 14),
                LocalTime.NOON, "Working professionals", 100, new BigDecimal("4000"));

        assertThat(cost(engine.recommend(tour), Channel.META_ADS)).isEqualByComparingTo("14.00");
        assertThat(cost(engine.recommend(TestData.mbaWebinar()), Channel.META_ADS)).isEqualByComparingTo("10.00");
    }

    @ParameterizedTest
    @CsvSource({
            "Online MBA, Working professionals aged 22-35, PROFESSIONAL",
            "Undergraduate Studies, High school juniors and seniors, UNDERGRADUATE",
            "MS in Data Science, Recent graduates in STEM subjects, GRADUATE",
            "BS in Engineering, Students who enjoy maths, UNDERGRADUATE"
    })
    void classifiesTheAudience(String program, String audience, AudienceSegment expected) {
        assertThat(AudienceSegment.classify(program, audience)).isEqualTo(expected);
    }

    private static BigDecimal cost(List<ChannelRecommendation> plan, Channel channel) {
        return plan.stream().filter(r -> r.channel() == channel).findFirst().orElseThrow().costPerRegistration();
    }

    private static Brief brief(String program, String audience, int budget) {
        return new Brief("Any campaign", EventType.WEBINAR, program, LocalDate.of(2027, 1, 14), LocalTime.NOON,
                audience, 100, BigDecimal.valueOf(budget));
    }
}
