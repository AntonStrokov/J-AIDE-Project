package com.antonstrokov.j_aide.core.util;

import static com.antonstrokov.j_aide.core.util.Constants.JSON_CLOSING_BRACE;
import static com.antonstrokov.j_aide.core.util.Constants.JSON_MARKDOWN_FENCE;
import static com.antonstrokov.j_aide.core.util.Constants.JSON_SUMMARY_START;
import static com.antonstrokov.j_aide.core.util.Constants.MARKDOWN_FENCE;

public final class JsonResponseNormalizer {

    private JsonResponseNormalizer() {
    }

    public static String normalizeJsonCandidate(String response) {
        final String candidate = response.replace(JSON_MARKDOWN_FENCE, "")
                .replace(MARKDOWN_FENCE, "")
                .trim();

        final int start = candidate.indexOf(JSON_SUMMARY_START);
        final int end = candidate.lastIndexOf(JSON_CLOSING_BRACE);

        if (start >= 0 && start < end) {
            return candidate.substring(start, end + 1);
        }

        return candidate;
    }
}
