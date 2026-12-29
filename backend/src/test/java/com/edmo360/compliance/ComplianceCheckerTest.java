package com.edmo360.compliance;

import com.edmo360.compliance.AssetContent.FormFieldContent;
import com.edmo360.support.TestData;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

import java.util.List;
import java.util.stream.Stream;

import static com.edmo360.support.TestData.googleAd;
import static org.assertj.core.api.Assertions.assertThat;

class ComplianceCheckerTest {

    private static final FormFieldContent EMAIL = new FormFieldContent("email", "Email address", "EMAIL", true);
    private static final FormFieldContent CONSENT = new FormFieldContent("emailConsent", "I agree to receive emails", "CHECKBOX", true);

    private final ComplianceChecker checker = new ComplianceChecker(TestData.RULES);

    record ClaimCase(String text, String rule) {
    }

    /** The browser's checker runs the same file, which keeps the two implementations in step. */
    static Stream<ClaimCase> claimCases() {
        return Stream.of(TestData.read("/compliance-cases.json", ClaimCase[].class));
    }

    @ParameterizedTest
    @MethodSource("claimCases")
    void findsPromisesAndAllowsHonestCopy(ClaimCase example) {
        List<String> failed = failures(new AssetContent("LANDING_PAGE", "Join us", example.text(), "About the event",
                "Register", List.of("Meet faculty"), null));

        assertThat(failed).isEqualTo(example.rule() == null ? List.of() : List.of(example.rule()));
    }

    @Test
    void googleHeadlineOf30CharactersPassesAnd31Fails() {
        assertThat(failures(googleAd("x".repeat(30), "Free webinar"))).isEmpty();
        assertThat(failures(googleAd("x".repeat(31), "Free webinar"))).containsExactly("HEADLINE");
    }

    @Test
    void googleHeadlineFailureExplainsTheProblemAndTheFix() {
        CheckResult result = checker.check(googleAd("x".repeat(34), "Free webinar")).get(0);

        assertThat(result.message()).isEqualTo("34/30 characters. Your headline exceeds Google's 30-character limit.");
        assertThat(result.recommendation()).isEqualTo("Remove at least 4 characters.");
    }

    @Test
    void googleDescriptionOf90CharactersPassesAnd91Fails() {
        assertThat(failures(googleAd("Online MBA Webinar", "x".repeat(90)))).isEmpty();
        assertThat(failures(googleAd("Online MBA Webinar", "x".repeat(91)))).containsExactly("DESCRIPTION");
    }

    @Test
    void emptyCopyFails() {
        assertThat(failures(new AssetContent("GOOGLE_SEARCH", " ", "Text", null, "", List.of(), null)))
                .containsExactly("HEADLINE", "DESCRIPTION", "CALL_TO_ACTION");
    }

    @Test
    void claimsAreFoundInBenefitsAndFormLabelsToo() {
        assertThat(failures(new AssetContent("LANDING_PAGE", "Join us", "Text", "About", "Register",
                List.of("Guaranteed admission"), null))).containsExactly("NO_ADMISSION_PROMISE");
        assertThat(failures(form(EMAIL, CONSENT, new FormFieldContent("x", "Claim your guaranteed job", "TEXT", false))))
                .containsExactly("NO_OUTCOME_GUARANTEE");
    }

    @Test
    void formNeedsARequiredConsentCheckbox() {
        FormFieldContent optional = new FormFieldContent("emailConsent", "I agree", "CHECKBOX", false);
        FormFieldContent wrongType = new FormFieldContent("emailConsent", "I agree", "TEXT", true);

        assertThat(failures(form(EMAIL, CONSENT))).isEmpty();
        assertThat(failures(form(EMAIL))).containsExactly("EMAIL_CONSENT");
        assertThat(failures(form(EMAIL, optional))).containsExactly("EMAIL_CONSENT");
        assertThat(failures(form(EMAIL, wrongType))).containsExactly("EMAIL_CONSENT");
    }

    @Test
    void formFieldsMustBeUsable() {
        assertThat(failures(form(CONSENT))).containsExactly("FORM_FIELDS");
        assertThat(failures(form(EMAIL, EMAIL, CONSENT))).containsExactly("FORM_FIELDS");
        assertThat(failures(form(EMAIL, CONSENT, new FormFieldContent("name", " ", "TEXT", true)))).containsExactly("FORM_FIELDS");
    }

    @Test
    void absoluteWordingWarnsWithoutBlocking() {
        List<CheckResult> results = checker.check(googleAd("The best MBA in town", "Free webinar"));

        assertThat(ComplianceChecker.passes(results)).isTrue();
        assertThat(results).anyMatch(r -> r.status() == CheckResult.Status.WARNING && r.code().equals("ABSOLUTE_WORDING"));
    }

    private static AssetContent form(FormFieldContent... fields) {
        return new AssetContent("REGISTRATION_FORM", "Register", "", "", "Complete registration", List.of(), List.of(fields));
    }

    private List<String> failures(AssetContent asset) {
        return checker.check(asset).stream().filter(CheckResult::isFailed).map(CheckResult::code).toList();
    }
}
