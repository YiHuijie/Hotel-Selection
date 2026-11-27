package edu.polyu.comp5511.hotelselection.service;

import com.fasterxml.jackson.annotation.JsonAlias;

import java.math.BigDecimal;
import java.util.List;

public record RequirementAnalysisInput(
        String city,
        String checkIn,
        String checkOut,
        BigDecimal maxPricePerNight,
        BigDecimal generalMaxPricePerNight,
        Boolean preferNearTransit,
        List<String> requiredAmenities,
        List<String> generalAmenities,
        List<String> clearFields,
        String clarificationQuestion,
        @JsonAlias("origin") String destination,
        List<String> transportModes,
        List<String> generalReviewPreferences,
        BigDecimal minPricePerNight,
        BigDecimal generalMinPricePerNight,
        BigDecimal secondaryMinPricePerNight,
        BigDecimal secondaryMaxPricePerNight,
        List<String> priorityReviewPreferences,
        List<String> secondaryReviewPreferences,
        List<String> secondaryAmenities) {
    public RequirementAnalysisInput(
            String city, String checkIn, String checkOut,
            BigDecimal maxPricePerNight, BigDecimal generalMaxPricePerNight, Boolean preferNearTransit,
            List<String> requiredAmenities, List<String> generalAmenities, List<String> clearFields,
            String clarificationQuestion, String destination, List<String> transportModes,
            List<String> generalReviewPreferences) {
        this(city, checkIn, checkOut, maxPricePerNight, generalMaxPricePerNight, preferNearTransit,
                requiredAmenities, generalAmenities, clearFields, clarificationQuestion, destination,
                transportModes, generalReviewPreferences, null, null, null, null, null, null, null);
    }

    public RequirementAnalysisInput(
            String city,
            String checkIn,
            String checkOut,
            BigDecimal maxPricePerNight,
            BigDecimal generalMaxPricePerNight,
            Boolean preferNearTransit,
            List<String> requiredAmenities,
            List<String> generalAmenities,
            List<String> clearFields,
            String clarificationQuestion) {
        this(city, checkIn, checkOut, maxPricePerNight, generalMaxPricePerNight,
                preferNearTransit, requiredAmenities, generalAmenities, clearFields,
                clarificationQuestion, null, null, null);
    }
}
