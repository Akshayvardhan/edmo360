package com.edmo360.generation;

import com.edmo360.compliance.AssetContent;
import com.edmo360.compliance.CheckResult;
import com.edmo360.compliance.ComplianceChecker;
import com.edmo360.planning.Brief;
import com.edmo360.planning.Channel;
import com.edmo360.planning.EventType;
import com.edmo360.support.TestData;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.EnumSource;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class TemplateGeneratorTest {

    private final TemplateGenerator generator = new TemplateGenerator(TestData.RULES);
    private final ComplianceChecker checker = new ComplianceChecker(TestData.RULES);

    @ParameterizedTest
    @EnumSource(EventType.class)
    void everyDraftPassesEveryCheckEvenForLongNames(EventType type) {
        for (String program : List.of("Online MBA", "Master of Science in Applied Computational Biology and Bioinformatics")) {
            Brief brief = new Brief("Meet the Faculty: " + program, type, program, LocalDate.of(2027, 9, 22),
                    LocalTime.of(12, 30), "Working professionals aged 22-35", 500, new BigDecimal("4000"));
            for (CopyFormat format : allFormats()) {
                for (int variant = 0; variant < 3; variant++) {
                    GeneratedCopy copy = generator.generate(new GenerationRequest(brief, format, variant));
                    assertThat(checker.check(new AssetContent(format.key(), copy.headline(), copy.primaryText(),
                            copy.description(), copy.callToAction(), copy.benefits(), null)))
                            .as("%s, variant %d, %s", format.key(), variant, copy)
                            .noneMatch(CheckResult::isFailed);
                }
            }
        }
    }

    @Test
    void copyMentionsTheProgramAndDate() {
        GeneratedCopy copy = generator.generate(new GenerationRequest(TestData.mbaWebinar(), CopyFormat.ad(Channel.GOOGLE_SEARCH), 0));

        assertThat(copy.headline()).isEqualTo("Online MBA Webinar");
        assertThat(copy.description()).contains("Jan 14", "Online MBA");
    }

    @Test
    void regeneratingGivesDifferentCopy() {
        for (CopyFormat format : allFormats()) {
            GeneratedCopy first = generator.generate(new GenerationRequest(TestData.mbaWebinar(), format, 0));
            GeneratedCopy second = generator.generate(new GenerationRequest(TestData.mbaWebinar(), format, 1));
            assertThat(second).as(format.key()).isNotEqualTo(first);
        }
    }

    @Test
    void regeneratingTheLandingPageChangesTheWholePage() {
        for (int variant = 0; variant < 3; variant++) {
            GeneratedCopy before = generator.generate(new GenerationRequest(TestData.mbaWebinar(), CopyFormat.landingPage(), variant));
            GeneratedCopy after = generator.generate(new GenerationRequest(TestData.mbaWebinar(), CopyFormat.landingPage(), variant + 1));
            assertThat(after.headline()).isNotEqualTo(before.headline());
            assertThat(after.primaryText()).isNotEqualTo(before.primaryText());
            assertThat(after.description()).isNotEqualTo(before.description());
            assertThat(after.benefits()).isNotEqualTo(before.benefits());
        }
    }

    @ParameterizedTest
    @CsvSource({"Online MBA, an", "MBA, an", "MSc Finance, an", "Undergraduate Biology, an", "Honors College, an",
            "Master of Science, a", "PhD in History, a", "BSc Physics, a", "STEM Certificate, a", "University Diploma, a"})
    void programNamesGetTheRightArticle(String program, String article) {
        assertThat(Article.withArticle(program)).isEqualTo(article + " " + program);
    }

    private static List<CopyFormat> allFormats() {
        List<CopyFormat> formats = new ArrayList<>(List.of(CopyFormat.landingPage(), CopyFormat.registrationForm()));
        for (Channel channel : Channel.values()) {
            formats.add(CopyFormat.ad(channel));
        }
        return formats;
    }
}
