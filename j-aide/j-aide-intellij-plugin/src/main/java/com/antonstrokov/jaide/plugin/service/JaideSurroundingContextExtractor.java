package com.antonstrokov.jaide.plugin.service;

public class JaideSurroundingContextExtractor {

    private static final String SELECTED_CODE_MARKER = "<SELECTED_CODE>";
    private static final String INVALID_SELECTION_RANGE = "Invalid selection range";
    private static final String CONTEXT_TEMPLATE = "%s%s%s";
    private static final int CONTEXT_PART_COUNT = 2;

    public String extract(
            String documentText,
            int selectionStart,
            int selectionEnd,
            int maxLength
    ) {
        if (documentText == null || documentText.isEmpty() || maxLength <= 0) {
            return "";
        }

        if (selectionStart < 0 || selectionEnd < selectionStart || selectionEnd > documentText.length()) {
            throw new IllegalArgumentException(INVALID_SELECTION_RANGE);
        }

        final int availableAfter = documentText.length() - selectionEnd;
        final int targetLength = Math.min(maxLength, selectionStart + availableAfter);

        if (targetLength == 0) {
            return "";
        }

        final ContextLengths lengths = calculateContextLengths(selectionStart, availableAfter, targetLength);
        final String before = documentText.substring(selectionStart - lengths.before(), selectionStart);
        final String after = documentText.substring(selectionEnd, selectionEnd + lengths.after());

        return CONTEXT_TEMPLATE.formatted(before, SELECTED_CODE_MARKER, after);
    }

    private static ContextLengths calculateContextLengths(int availableBefore, int availableAfter, int targetLength) {
        int beforeLength = Math.min(availableBefore, targetLength / CONTEXT_PART_COUNT);
        int afterLength = Math.min(availableAfter, targetLength - beforeLength);
        int remaining = targetLength - beforeLength - afterLength;

        if (remaining > 0) {
            final int extraBefore = Math.min(availableBefore - beforeLength, remaining);
            beforeLength += extraBefore;
            remaining -= extraBefore;
        }

        if (remaining > 0) {
            afterLength += Math.min(availableAfter - afterLength, remaining);
        }

        return new ContextLengths(beforeLength, afterLength);
    }

    private record ContextLengths(int before, int after) {
    }
}
