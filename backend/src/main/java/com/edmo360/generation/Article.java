package com.edmo360.generation;

import java.util.regex.Pattern;

/** Chooses "a" or "an" by how a program name sounds: an Online MBA, an MBA, a Master of Science, a University Diploma. */
final class Article {

    private static final Pattern SPELLED_OUT = Pattern.compile("[A-Z]{2,3}|[A-Z]{2,}[a-z]\\w*|[B-DF-HJ-NP-TV-Z]{4,}");
    private static final String LETTERS_WITH_VOWEL_SOUND = "AEFHILMNORSX";
    private static final Pattern VOWEL_SOUND = Pattern.compile("(?i)(?!uni|use|eu|one\\b)[aeiou].*|(?:honou?r|hour|heir).*");

    private Article() {
    }

    static String withArticle(String name) {
        String word = name.split("[^\\p{L}\\p{N}]", 2)[0];
        boolean an = SPELLED_OUT.matcher(word).matches()
                ? LETTERS_WITH_VOWEL_SOUND.indexOf(word.charAt(0)) >= 0
                : VOWEL_SOUND.matcher(word).matches();
        return (an ? "an " : "a ") + name;
    }
}
