package edu.polyu.comp5511.hotelselection.api;

import edu.polyu.comp5511.hotelselection.domain.AgentState;
import edu.polyu.comp5511.hotelselection.domain.HotelRecommendation;
import edu.polyu.comp5511.hotelselection.domain.Requirements;

import java.util.List;

public record AgentReply(
        String sessionId,
        AgentState state,
        String message,
        Requirements requirements,
        List<HotelRecommendation> recommendations,
        List<HotelCard> hotelCards,
        List<ToolObservation> observations,
        Evaluation evaluation,
        Long durationMillis) {
    public AgentReply {
        recommendations = recommendations == null ? List.of() : List.copyOf(recommendations);
        hotelCards = hotelCards == null ? List.of() : List.copyOf(hotelCards);
        observations = observations == null ? List.of() : List.copyOf(observations);
    }

    public AgentReply(String sessionId, AgentState state, String message, Requirements requirements,
            List<HotelRecommendation> recommendations, List<HotelCard> hotelCards,
            List<ToolObservation> observations) {
        this(sessionId, state, message, requirements, recommendations, hotelCards, observations, null, null);
    }

    public AgentReply(String sessionId, AgentState state, String message, Requirements requirements,
            List<HotelRecommendation> recommendations, List<HotelCard> hotelCards,
            List<ToolObservation> observations, Evaluation evaluation) {
        this(sessionId, state, message, requirements, recommendations, hotelCards, observations, evaluation, null);
    }

    public AgentReply withObservations(List<ToolObservation> value) {
        return new AgentReply(sessionId, state, message, requirements, recommendations, hotelCards, value,
                evaluation, durationMillis);
    }

    public AgentReply withEvaluation(Evaluation value) {
        return new AgentReply(sessionId, state, message, requirements, recommendations, hotelCards, observations,
                value, durationMillis);
    }

    public AgentReply withDurationMillis(long value) {
        return new AgentReply(sessionId, state, message, requirements, recommendations, hotelCards, observations,
                evaluation, value);
    }
}
