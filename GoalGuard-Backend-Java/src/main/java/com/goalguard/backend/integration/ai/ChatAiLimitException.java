package com.goalguard.backend.integration.ai;

public class ChatAiLimitException extends RuntimeException {
    public ChatAiLimitException() { super("AI request budget exhausted or temporarily throttled"); }
}
