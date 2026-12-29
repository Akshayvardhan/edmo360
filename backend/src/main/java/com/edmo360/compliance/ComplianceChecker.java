package com.edmo360.compliance;

import com.edmo360.compliance.AssetContent.FormFieldContent;
import com.edmo360.compliance.ComplianceRules.ClaimRule;
import com.edmo360.compliance.ComplianceRules.Limits;

import java.text.Normalizer;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;

/** Runs every rule against an asset. This is the server-side authority: approval and launch both call it. */
public class ComplianceChecker {

    private static final Pattern INVISIBLE = Pattern.compile("[\\u00AD\\u200B-\\u200F\\u2060\\uFEFF]");
    private static final Pattern APOSTROPHES = Pattern.compile("[\\u2018\\u2019\\u02BC]");
    private static final Pattern SEPARATORS = Pattern.compile("[\\s_*\\u2010-\\u2015-]+");

    private final ComplianceRules rules;
    private final Pattern negatedClaim;
    private final Map<ClaimRule, List<Pattern>> patterns = new LinkedHashMap<>();

    public ComplianceChecker(ComplianceRules rules) {
        this.rules = rules;
        this.negatedClaim = Pattern.compile(rules.negatedClaim());
        Stream.concat(rules.claims().stream(), rules.cautions().stream())
                .forEach(rule -> patterns.put(rule, rule.patterns().stream().map(Pattern::compile).toList()));
    }

    public List<CheckResult> check(AssetContent asset) {
        List<CheckResult> results = new ArrayList<>();
        Limits limits = rules.limits().get(asset.format());
        if (limits == null) {
            throw new IllegalArgumentException("No compliance limits for " + asset.format());
        }
        results.add(checkText("HEADLINE", "Headline", asset.headline(), limits.headline(), asset.format(), true));
        // A form is identified by its headline and fields. Its intro copy is optional.
        boolean bodyRequired = !asset.isForm();
        results.add(checkText("PRIMARY_TEXT", "Primary text", asset.primaryText(), limits.primaryText(),
                asset.format(), bodyRequired));
        results.add(checkText("DESCRIPTION", "Description", asset.description(), limits.description(),
                asset.format(), bodyRequired));
        results.add(checkText("CALL_TO_ACTION", "Call to action", asset.callToAction(), limits.callToAction(),
                asset.format(), true));

        List<String> texts = allText(asset);
        rules.claims().forEach(rule -> results.add(checkClaim(rule, texts, true)));
        rules.cautions().forEach(rule -> results.add(checkClaim(rule, texts, false)));
        if (asset.isForm()) {
            results.add(checkConsent(asset.formFields()));
            results.add(checkFormFields(asset.formFields()));
        }
        return List.copyOf(results);
    }

    public static boolean passes(List<CheckResult> results) {
        return results.stream().noneMatch(CheckResult::isFailed);
    }

    private CheckResult checkText(String code, String label, String value, int limit, String format, boolean required) {
        String text = value == null ? "" : value.strip();
        int length = text.codePointCount(0, text.length());
        String count = length + "/" + limit + " characters";
        if (text.isEmpty()) {
            return required
                    ? CheckResult.failed(code, label, "The " + label.toLowerCase(Locale.ROOT) + " is empty.",
                    "Write a " + label.toLowerCase(Locale.ROOT) + " of up to " + limit + " characters.")
                    : CheckResult.passed(code, label, "Optional, left empty");
        }
        if (length > limit) {
            String owner = format.equals("GOOGLE_SEARCH") ? "Google's" : "the";
            return CheckResult.failed(code, label,
                    count + ". Your " + label.toLowerCase(Locale.ROOT) + " exceeds " + owner + " " + limit
                            + "-character limit.",
                    "Remove at least " + (length - limit) + (length - limit == 1 ? " character." : " characters."));
        }
        return CheckResult.passed(code, label, count);
    }

    private CheckResult checkClaim(ClaimRule rule, List<String> texts, boolean mandatory) {
        for (String text : texts) {
            String searchable = negatedClaim.matcher(normalize(text)).replaceAll(" ");
            for (Pattern pattern : patterns.get(rule)) {
                Matcher matcher = pattern.matcher(searchable);
                if (matcher.find()) {
                    String message = rule.message() + " Found: \"" + matcher.group().strip() + "\".";
                    return mandatory
                            ? CheckResult.failed(rule.code(), rule.label(), message, rule.recommendation())
                            : CheckResult.warning(rule.code(), rule.label(), message, rule.recommendation());
                }
            }
        }
        return CheckResult.passed(rule.code(), rule.label(), "No issues found");
    }

    private CheckResult checkConsent(List<FormFieldContent> fields) {
        boolean present = fields.stream().anyMatch(field -> field.key().equals(rules.form().consentKey())
                && field.type().equals("CHECKBOX") && field.required());
        return present
                ? CheckResult.passed("EMAIL_CONSENT", "Email consent", "Required consent checkbox is present")
                : CheckResult.failed("EMAIL_CONSENT", "Email consent",
                "The form has no required email marketing consent checkbox.",
                "Add the email consent field and keep it required.");
    }

    private CheckResult checkFormFields(List<FormFieldContent> fields) {
        String problem = null;
        Set<String> keys = new HashSet<>();
        for (FormFieldContent field : fields) {
            if (field.label() == null || field.label().isBlank()) {
                problem = "A form field has no label.";
            } else if (!rules.form().supportedTypes().contains(field.type())) {
                problem = "\"" + field.label() + "\" has an unsupported field type.";
            } else if (!keys.add(field.key())) {
                problem = "\"" + field.label() + "\" appears more than once.";
            }
        }
        boolean hasEmail = fields.stream().anyMatch(field -> field.key().equals(rules.form().emailKey())
                && field.type().equals("EMAIL") && field.required());
        if (problem == null && !hasEmail) {
            problem = "The form has no required email field, so registrants cannot be contacted.";
        }
        return problem == null
                ? CheckResult.passed("FORM_FIELDS", "Form fields", fields.size() + " valid fields")
                : CheckResult.failed("FORM_FIELDS", "Form fields", problem, "Fix the field and save the form.");
    }

    private static List<String> allText(AssetContent asset) {
        Stream<String> copy = Stream.of(asset.headline(), asset.primaryText(), asset.description(), asset.callToAction());
        Stream<String> benefits = asset.benefits() == null ? Stream.empty() : asset.benefits().stream();
        Stream<String> labels = asset.formFields() == null ? Stream.empty()
                : asset.formFields().stream().map(FormFieldContent::label);
        return Stream.of(copy, benefits, labels).flatMap(s -> s).filter(text -> text != null && !text.isBlank()).toList();
    }

    /** Undoes formatting tricks that would hide a claim, such as curly quotes, dashes or zero-width characters. */
    static String normalize(String text) {
        String folded = Normalizer.normalize(text, Normalizer.Form.NFKC);
        folded = INVISIBLE.matcher(folded).replaceAll("");
        folded = APOSTROPHES.matcher(folded).replaceAll("'");
        return SEPARATORS.matcher(folded).replaceAll(" ").toLowerCase(Locale.ROOT).strip();
    }
}
