package com.devlogix.ai;

import java.util.regex.Pattern;

public final class AiEvidenceQuality {
    private static final Pattern SPACING = Pattern.compile("[\\p{Z}\\s]+");
    private static final Pattern JAMO = Pattern.compile(
            "[\\p{P}]*[\u1100-\u11ff\u3130-\u318f\ua960-\ua97f\ud7b0-\ud7ff\uffa0-\uffdc]"
            + "[\u1100-\u11ff\u3130-\u318f\ua960-\ua97f\ud7b0-\ud7ff\uffa0-\uffdc\\p{P}]*");
    private static final Pattern TYPED_NOISE = Pattern.compile(
            "(?i)(?:([a-z])\\1{3,}|(asdf|qwer|zxcv|qazwsx|qwerty|abc)\\2+|asdf|qwer|zxcv|qazwsx)");
    private static final Pattern EMPTY_EXPLANATION = Pattern.compile(
            "(?i)(?:why|test|todo|dummy|n/a|none|null|undefined|그냥|모름|없음|미정|테스트|아무거나)[\\p{P}]*");

    private AiEvidenceQuality() {}

    public static boolean isBlank(String value) {
        return value == null || SPACING.matcher(value).matches() || value.isEmpty();
    }

    public static boolean isCodeNoise(String value) {
        if (isBlank(value)) return true;
        String compact = SPACING.matcher(value).replaceAll("");
        return JAMO.matcher(compact).matches() || TYPED_NOISE.matcher(compact).matches();
    }

    public static boolean lacksExplanation(String value) {
        return isCodeNoise(value) || EMPTY_EXPLANATION.matcher(value.strip()).matches();
    }
}
