package com.edmo360.generation;

import com.edmo360.compliance.ComplianceRules;
import com.edmo360.compliance.ComplianceRules.Limits;
import com.edmo360.generation.GeneratedCopy.Generator;
import com.edmo360.planning.Brief;
import com.edmo360.planning.EventType;

import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;

/**
 * Writes copy from templates. Works offline with no API key.
 * Each format has three angles, and regenerating moves to the next one.
 */
public class TemplateGenerator implements TextGenerator {

    private static final DateTimeFormatter SHORT_DATE = DateTimeFormatter.ofPattern("MMM d", Locale.US);
    private static final DateTimeFormatter LONG_DATE = DateTimeFormatter.ofPattern("EEEE, MMMM d", Locale.US);
    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("h:mm a", Locale.US);

    private final ComplianceRules rules;

    public TemplateGenerator(ComplianceRules rules) {
        this.rules = rules;
    }

    @Override
    public GeneratedCopy generate(GenerationRequest request) {
        Words w = new Words(request.brief());
        Limits limits = rules.limits().get(request.format().key());
        int angle = Math.floorMod(request.variant(), 3);
        return switch (request.format().type()) {
            case LANDING_PAGE -> landingPage(w, limits, angle);
            case REGISTRATION_FORM -> registrationForm(w, limits, angle);
            case AD -> switch (request.format().channel()) {
                case GOOGLE_SEARCH -> googleSearch(w, limits, angle);
                case META_ADS -> metaAds(w, limits, angle);
                case LINKEDIN_ADS -> linkedInAds(w, limits, angle);
                case RETARGETING -> retargeting(w, limits, angle);
                case EMAIL -> email(w, limits, angle);
                case ORGANIC_SOCIAL -> organicSocial(w, limits, angle);
            };
        };
    }

    private GeneratedCopy googleSearch(Words w, Limits l, int angle) {
        return switch (angle) {
            case 0 -> copy(
                    fit(l.headline(), w.program + " " + w.eventTitle, w.program + " Event", w.eventTitle + " " + w.shortDate),
                    fit(l.primaryText(), "Admissions staff cover curriculum, costs and deadlines, then take your questions.",
                            "Curriculum, costs and deadlines explained."),
                    fit(l.description(), "Free " + w.event + " on " + w.shortDate + " at " + w.time + ". Ask admissions about the " + w.program + ".",
                            "Free " + w.event + " on " + w.shortDate + " at " + w.time + ". Meet admissions."),
                    "Register free");
            case 1 -> copy(
                    fit(l.headline(), "Compare " + w.program + " Options", "Meet Our Admissions Team"),
                    fit(l.primaryText(), "See how the format, workload and tuition fit your plans before you apply."),
                    fit(l.description(), "Get straight answers on the " + w.program + " at our " + w.shortDate + " " + w.event + ".",
                            "Get straight answers at our " + w.shortDate + " " + w.event + "."),
                    "Save your spot");
            default -> copy(
                    fit(l.headline(), w.program + ": Ask Us Live", "Ask Admissions Live"),
                    fit(l.primaryText(), "Bring your questions on entry requirements, financing and class schedules."),
                    fit(l.description(), "Talk to faculty and admissions on " + w.shortDate + ", " + w.time + ". No cost to attend."),
                    "Join the " + w.event);
        };
    }

    private GeneratedCopy metaAds(Words w, Limits l, int angle) {
        return switch (angle) {
            case 0 -> copy(
                    fit(l.headline(), "Explore the " + w.program, "Find your next program"),
                    fit(l.primaryText(), "Thinking about " + w.aProgram + "? Join our free " + w.event + " on " + w.shortDate + " and see what studying here looks like.",
                            "Join our free " + w.event + " on " + w.shortDate + " and see what studying here looks like."),
                    fit(l.description(), "Free " + w.event + ", " + w.shortDate),
                    "Sign up");
            case 1 -> copy(
                    fit(l.headline(), "Ask us anything about the " + w.program, "Your questions, answered live"),
                    fit(l.primaryText(), "Meet professors, hear from current students and get your " + w.program + " questions answered on " + w.shortDate + ".",
                            "Meet professors, hear from students and get your questions answered on " + w.shortDate + "."),
                    fit(l.description(), w.shortDate + " at " + w.time),
                    "Save my spot");
            default -> copy(
                    fit(l.headline(), "Could the " + w.program + " fit your life?", "Could this program fit your life?"),
                    fit(l.primaryText(), "Work, family and a degree? See how students plan their week. Free " + w.event + " on " + w.shortDate + "."),
                    fit(l.description(), "Hosted by our admissions team", "Free to attend"),
                    "Learn more");
        };
    }

    private GeneratedCopy linkedInAds(Words w, Limits l, int angle) {
        return switch (angle) {
            case 0 -> copy(
                    fit(l.headline(), "Plan your next move with the " + w.program, "Plan your next career move"),
                    fit(l.primaryText(), "How would " + w.aProgram + " fit alongside your job? Join faculty and alumni for a free " + w.event + " on " + w.shortDate + ".",
                            "How would a degree fit alongside your job? Join our free " + w.event + " on " + w.shortDate + "."),
                    fit(l.description(), "Curriculum, workload and admissions, explained by the people who run the program."),
                    "Register");
            case 1 -> copy(
                    fit(l.headline(), "Inside the " + w.program + " at Connected University", "Inside the program at Connected University"),
                    fit(l.primaryText(), "Hear how professionals balance study and work, and what our admissions team looks for in an application."),
                    fit(l.description(), "Live " + w.event + " on " + w.shortDate + " at " + w.time + ", with time for questions."),
                    "Reserve a seat");
            default -> copy(
                    fit(l.headline(), "Questions about the " + w.program + "? Ask them live.", "Questions about the program? Ask them live."),
                    fit(l.primaryText(), "Bring your questions on return to study, employer sponsorship and scheduling to our " + w.shortDate + " " + w.event + "."),
                    fit(l.description(), "A focused session for people weighing up a degree while they work."),
                    "Register");
        };
    }

    private GeneratedCopy retargeting(Words w, Limits l, int angle) {
        return switch (angle) {
            case 0 -> copy(
                    fit(l.headline(), "Still weighing your options?"),
                    fit(l.primaryText(), "You looked at the " + w.program + ". Now talk to the people behind it on " + w.shortDate + ".",
                            "Talk to the people behind the program on " + w.shortDate + "."),
                    fit(l.description(), "Join the free " + w.event + " at " + w.time + " and leave with a clear next step."),
                    "See the session");
            case 1 -> copy(
                    fit(l.headline(), "Your questions, answered live"),
                    fit(l.primaryText(), "Costs, deadlines and course load: ask our admissions team about the " + w.program + ".",
                            "Costs, deadlines and course load: ask our admissions team."),
                    fit(l.description(), "Registration takes a minute. The " + w.event + " is on " + w.shortDate + "."),
                    "Register now");
            default -> copy(
                    fit(l.headline(), "Join us on " + w.shortDate),
                    fit(l.primaryText(), "Take a closer look at the " + w.program + " with faculty and current students.",
                            "Take a closer look at the program with faculty and current students."),
                    fit(l.description(), "Places at the free " + w.event + " are still open."),
                    "Save my spot");
        };
    }

    private GeneratedCopy email(Words w, Limits l, int angle) {
        String details = w.longDate + " at " + w.time;
        return switch (angle) {
            case 0 -> copy(
                    fit(l.headline(), "You're invited: " + w.program + " " + w.event, "You're invited to our " + w.event),
                    fit(l.primaryText(), "Hello,\n\nYou asked us about the " + w.program + ", so we'd like to invite you to \"" + w.title + "\" on " + details + ".\n\n"
                            + "Our admissions team will walk through the curriculum, costs and application steps. Then the floor is yours for questions.\n\n"
                            + "We hope to see you there.\n\nConnected University Admissions"),
                    fit(l.description(), "Join us " + w.shortDate + " to meet faculty and ask your questions."),
                    "Reserve my place");
            case 1 -> copy(
                    fit(l.headline(), "Three things to know before you apply"),
                    fit(l.primaryText(), "Hello,\n\nMost applicants to the " + w.program + " ask us the same three things: what it costs, how much time it takes and what we look for.\n\n"
                            + "We'll cover all three at \"" + w.title + "\" on " + details + ".\n\n"
                            + "Can't stay for the whole session? Join for the part you need.\n\nConnected University Admissions"),
                    fit(l.description(), "Cost, time and what we look for in an application."),
                    "Register now");
            default -> copy(
                    fit(l.headline(), "What would you ask our " + w.program + " faculty?", "What would you ask our faculty?"),
                    fit(l.primaryText(), "Hello,\n\nReply with your question about the " + w.program + " and we'll do our best to answer it live at \"" + w.title + "\".\n\n"
                            + "The session is free and takes place on " + details + ".\n\nConnected University Admissions"),
                    fit(l.description(), "Send us your question and hear the answer on " + w.shortDate + "."),
                    "Save my place");
        };
    }

    private GeneratedCopy organicSocial(Words w, Limits l, int angle) {
        return switch (angle) {
            case 0 -> copy(
                    fit(l.headline(), w.title, w.eventTitle + " on " + w.shortDate),
                    fit(l.primaryText(), "Know someone considering " + w.aProgram + "? Tag them below. On " + w.longDate + " at " + w.time
                            + " our admissions team is hosting a free " + w.event + " with time for every question."),
                    fit(l.description(), "Free to attend. Registration link in our bio."),
                    "Register at the link");
            case 1 -> copy(
                    fit(l.headline(), "Ask us anything about the " + w.program, "Ask us anything about studying here"),
                    fit(l.primaryText(), "What do you wish you had asked before starting your degree? Share it in the comments and we'll put the best questions to our "
                            + w.program + " faculty on " + w.shortDate + "."),
                    fit(l.description(), "Join the free " + w.event + " on " + w.shortDate + " at " + w.time + "."),
                    "Join us");
            default -> copy(
                    fit(l.headline(), "Meet the people behind the " + w.program, "Meet the people behind the program"),
                    fit(l.primaryText(), "Faculty, admissions staff and current students, all in one place. Join us on " + w.longDate + " at " + w.time
                            + " to find out what a week in the " + w.program + " really looks like."),
                    fit(l.description(), "Free " + w.event + ". Everyone considering the program is welcome."),
                    "Save your spot");
        };
    }

    private GeneratedCopy landingPage(Words w, Limits l, int angle) {
        String when = w.longDate + " at " + w.time;
        String setting = w.onCampus ? "Spend time on campus with us" : "Join us online";
        String people = w.onCampus ? "Meet current students and tour the facilities" : "Put your questions to faculty and current students";
        String terms = "\n\nAttending is free. It is not part of the application and does not affect an admission decision.";
        return switch (angle) {
            case 0 -> page(l, w.title,
                    setting + " on " + when + ". This " + w.event + " is designed for " + w.audience
                            + ". We'll cover how the program is structured, what it costs, and how to prepare a strong application, "
                            + "with plenty of time for your questions." + terms,
                    "Meet the faculty and admissions team behind the " + w.program + ", and find out whether it fits your plans.",
                    "Register for free",
                    List.of("See the curriculum, weekly workload and schedule",
                            "Understand tuition, financing and employer support",
                            "Learn what the admissions team looks for", people));
            case 1 -> page(l, "Your " + w.program + " questions, answered live",
                    "Bring the questions a brochure can't answer. " + setting + " for \"" + w.title + "\" on " + when
                            + ". Faculty and admissions staff will talk through coursework, costs and deadlines with "
                            + w.audience + "." + terms,
                    "Get clear answers about the " + w.program + " from the people who teach it and review applications.",
                    "Save my spot",
                    List.of("Ask faculty about courses and teaching",
                            "Go through costs and payment options",
                            "Find out which documents an application needs", people));
            default -> page(l, "Is the " + w.program + " right for you?",
                    "Choosing a program is a big decision, so take a closer look first. " + setting + " for \"" + w.title
                            + "\" on " + when + ". You'll see what a typical week involves and how " + w.audience
                            + " can plan their studies." + terms,
                    "Take a closer look at the " + w.program + " before you decide on your next step.",
                    "Register for free",
                    List.of("See what a typical week of study involves",
                            "Compare the time and cost with your own plans",
                            "Get to know the steps from inquiry to application", people));
        };
    }

    private static GeneratedCopy page(Limits l, String headline, String body, String lead, String action, List<String> benefits) {
        return new GeneratedCopy(fit(l.headline(), headline), fit(l.primaryText(), body),
                fit(l.description(), lead, "Meet the faculty and admissions team, and find out whether the program fits your plans."),
                action, benefits, Generator.TEMPLATE);
    }

    private GeneratedCopy registrationForm(Words w, Limits l, int angle) {
        return copy(
                fit(l.headline(), switch (angle) {
                    case 0 -> "Register for the " + w.event;
                    case 1 -> "Save your place";
                    default -> "Join us on " + w.shortDate;
                }),
                fit(l.primaryText(), w.onCampus ? "We'll email directions and a schedule after you register."
                        : "We'll email your joining link after you register."),
                fit(l.description(), "Free to attend. Takes about a minute."),
                angle == 1 ? "Save my place" : "Complete registration");
    }

    private static GeneratedCopy copy(String headline, String primaryText, String description, String callToAction) {
        return new GeneratedCopy(headline, primaryText, description, callToAction, List.of(), Generator.TEMPLATE);
    }

    /** Returns the first candidate within the limit. If none fits, shortens the last one at a word boundary. */
    static String fit(int limit, String... candidates) {
        for (String candidate : candidates) {
            if (candidate.length() <= limit) {
                return candidate;
            }
        }
        String last = candidates[candidates.length - 1];
        int cut = last.lastIndexOf(' ', limit);
        return last.substring(0, cut > 0 ? cut : limit).replaceAll("[\\s,.:;]+$", "");
    }

    /** The brief, phrased for use inside sentences. */
    private static final class Words {
        final String title;
        final String program;
        final String aProgram;
        final String event;
        final String eventTitle;
        final String audience;
        final String shortDate;
        final String longDate;
        final String time;
        final boolean onCampus;

        Words(Brief brief) {
            title = brief.title();
            program = brief.program();
            aProgram = Article.withArticle(program);
            event = brief.eventType().noun();
            eventTitle = titleCase(brief.eventType());
            String who = brief.audience();
            boolean acronym = who.length() > 1 && Character.isUpperCase(who.charAt(1));
            audience = acronym ? who : who.substring(0, 1).toLowerCase(Locale.ROOT) + who.substring(1);
            shortDate = SHORT_DATE.format(brief.eventDate());
            longDate = LONG_DATE.format(brief.eventDate());
            time = TIME.format(brief.eventTime()) + " ET";
            onCampus = brief.eventType().isOnCampus();
        }

        private static String titleCase(EventType type) {
            StringBuilder result = new StringBuilder();
            for (String word : type.noun().split(" ")) {
                result.append(result.isEmpty() ? "" : " ").append(Character.toUpperCase(word.charAt(0))).append(word.substring(1));
            }
            return result.toString();
        }
    }
}
