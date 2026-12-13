package com.goalguard.backend.dto.request.content;

import com.fasterxml.jackson.databind.JsonNode;
import java.math.BigDecimal;

final class ContentRequestChecks {
    private ContentRequestChecks() {}

    static boolean nonBlankText(JsonNode node) {
        return node != null && node.isTextual() && !node.textValue().isBlank();
    }

    static boolean integerAtLeast(JsonNode node, int minimum) {
        if (node == null || !(node.isNumber() || node.isTextual())) {
            return false;
        }
        try {
            return new BigDecimal(node.asText().strip()).intValueExact() >= minimum;
        } catch (NumberFormatException | ArithmeticException exception) {
            return false;
        }
    }
}
