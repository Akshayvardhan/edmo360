package com.edmo360.planning;

import java.util.Locale;
import java.util.regex.Pattern;

/** Broad recruitment segment. It decides channel weights and cost multipliers. */
public enum AudienceSegment {
    PROFESSIONAL,
    GRADUATE,
    UNDERGRADUATE;

    private static final Pattern UNDERGRADUATE_AUDIENCE =
            Pattern.compile("high[ -]school|undergraduate|freshm[ae]n|first[ -]year|transfer student|teen");
    private static final Pattern UNDERGRADUATE_PROGRAM =
            Pattern.compile("undergraduate|bachelor|\\bb\\.?(a|s|sc|tech|ba)\\b|associate degree");
    private static final Pattern PROFESSIONAL_ANY =
            Pattern.compile("professional|executive|manager|working|employed|career|\\be?mba\\b");

    /** Keyword rules, checked most specific first, so the same brief always gives the same segment. */
    public static AudienceSegment classify(String program, String audience) {
        String who = audience.toLowerCase(Locale.ROOT);
        String what = program.toLowerCase(Locale.ROOT);
        if (UNDERGRADUATE_AUDIENCE.matcher(who).find()) {
            return UNDERGRADUATE;
        }
        if (PROFESSIONAL_ANY.matcher(who + " " + what).find()) {
            return PROFESSIONAL;
        }
        if (UNDERGRADUATE_PROGRAM.matcher(what).find()) {
            return UNDERGRADUATE;
        }
        return GRADUATE;
    }
}
