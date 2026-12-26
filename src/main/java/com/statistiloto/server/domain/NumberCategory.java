package com.statistiloto.server.domain;

import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.Getter;

import java.util.Arrays;
import java.util.Map;

/**
 * The categories a saved number set can have, in display order: the single source of truth.
 * Clients read them from {@code GET /api/user/numbers/categories}; saving with another key is rejected.
 */
@Getter
@JsonFormat(shape = JsonFormat.Shape.OBJECT)
public enum NumberCategory {

    USER_GENERATED("user-generated", "טפסים שהגרלתי", "Generated Forms"),
    GROUP_CALCULATED("group-calculated", "שכיחות של קבוצות מספרים", "Group Statistics"),
    LUCKY("lucky", "מספרי המזל שלי", "Lucky Numbers");

    private final String key;
    private final Map<String, String> labels;

    NumberCategory(String key, String he, String en) {
        this.key = key;
        this.labels = Map.of("he", he, "en", en);
    }

    /** @throws IllegalArgumentException if the key is not one of the categories. */
    public static void requireKnown(String key) {
        if (Arrays.stream(values()).noneMatch(c -> c.key.equals(key))) {
            throw new IllegalArgumentException("Unknown category: " + key);
        }
    }
}
