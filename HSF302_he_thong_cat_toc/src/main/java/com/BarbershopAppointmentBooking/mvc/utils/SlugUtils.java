package com.BarbershopAppointmentBooking.mvc.utils;

import java.text.Normalizer;
import java.util.Locale;
import java.util.regex.Pattern;

public final class SlugUtils {
    private static final Pattern COMBINING_MARKS = Pattern.compile("\\p{InCombiningDiacriticalMarks}+");
    private static final Pattern NON_ALNUM = Pattern.compile("[^a-z0-9]+");

    private SlugUtils() {
    }

    public static String toSlug(String raw) {
        if (raw == null || raw.isBlank()) {
            return "bai-viet";
        }
        String normalized = raw.replace('đ', 'd').replace('Đ', 'D');
        normalized = Normalizer.normalize(normalized, Normalizer.Form.NFD);
        normalized = COMBINING_MARKS.matcher(normalized).replaceAll("").toLowerCase(Locale.ROOT);
        String slug = NON_ALNUM.matcher(normalized).replaceAll("-");
        slug = slug.replaceAll("^-+|-+$", "");
        if (slug.isEmpty()) {
            return "bai-viet";
        }
        return slug.length() > 200 ? slug.substring(0, 200).replaceAll("-+$", "") : slug;
    }
}
