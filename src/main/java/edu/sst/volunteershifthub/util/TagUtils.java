package edu.sst.volunteershifthub.util;

import edu.sst.volunteershifthub.exception.BadRequestException;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public final class TagUtils {

    private TagUtils() {
    }

    /** Trims tags, drops blanks and removes case-insensitive duplicates (first spelling wins, order kept). */
    public static List<String> normalize(List<String> raw) {
        Map<String, String> unique = new LinkedHashMap<>();
        if (raw != null) {
            for (String tag : raw) {
                if (tag == null) {
                    continue;
                }
                String trimmed = tag.trim();
                if (!trimmed.isEmpty()) {
                    unique.putIfAbsent(trimmed.toLowerCase(Locale.ROOT), trimmed);
                }
            }
        }
        return new ArrayList<>(unique.values());
    }

    /** The search tag must be present and not blank, otherwise 400. */
    public static String requireSearchTag(String tag) {
        if (tag == null || tag.isBlank()) {
            throw new BadRequestException("Query parameter 'tag' must not be blank");
        }
        return tag.trim();
    }
}
