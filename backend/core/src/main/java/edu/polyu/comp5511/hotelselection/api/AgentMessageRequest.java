package edu.polyu.comp5511.hotelselection.api;

import jakarta.validation.constraints.NotBlank;

public record AgentMessageRequest(@NotBlank String userId, @NotBlank String text, String ranking) {
    public AgentMessageRequest(String userId, String text) {
        this(userId, text, null);
    }
}
