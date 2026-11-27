package edu.polyu.comp5511.hotelselection.domain;

import com.fasterxml.jackson.annotation.JsonAlias;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

public class Requirements {
    private String city;
    private LocalDate checkIn;
    private LocalDate checkOut;
    private BigDecimal maxPricePerNight;
    private BigDecimal generalMaxPricePerNight;
    private BigDecimal minPricePerNight;
    private BigDecimal generalMinPricePerNight;
    private BigDecimal secondaryMinPricePerNight;
    private BigDecimal secondaryMaxPricePerNight;
    private boolean preferNearTransit;
    private String destination;
    private String declinedRelaxation;
    private final List<String> requiredAmenities = new ArrayList<>();
    private final List<String> generalAmenities = new ArrayList<>();
    private final List<String> generalReviewPreferences = new ArrayList<>();
    private final List<String> priorityReviewPreferences = new ArrayList<>();
    private final List<String> secondaryReviewPreferences = new ArrayList<>();
    private final List<String> secondaryAmenities = new ArrayList<>();
    private final List<String> unverifiedAmenities = new ArrayList<>();
    private final List<String> transportModes = new ArrayList<>();
    private final List<RelaxedCondition> appliedRelaxations = new ArrayList<>();

    public String getCity() { return city; }
    public void setCity(String city) { this.city = city; }
    public LocalDate getCheckIn() { return checkIn; }
    public void setCheckIn(LocalDate checkIn) { this.checkIn = checkIn; }
    public LocalDate getCheckOut() { return checkOut; }
    public void setCheckOut(LocalDate checkOut) { this.checkOut = checkOut; }
    public BigDecimal getMaxPricePerNight() { return maxPricePerNight; }
    public void setMaxPricePerNight(BigDecimal maxPricePerNight) { this.maxPricePerNight = maxPricePerNight; }
    public BigDecimal getGeneralMaxPricePerNight() { return generalMaxPricePerNight; }
    @JsonAlias("preferredMaxPricePerNight")
    public void setGeneralMaxPricePerNight(BigDecimal value) { generalMaxPricePerNight = value; }
    public BigDecimal getMinPricePerNight() { return minPricePerNight; }
    public void setMinPricePerNight(BigDecimal value) { minPricePerNight = value; }
    public BigDecimal getGeneralMinPricePerNight() { return generalMinPricePerNight; }
    @JsonAlias("preferredMinPricePerNight")
    public void setGeneralMinPricePerNight(BigDecimal value) { generalMinPricePerNight = value; }
    public BigDecimal getSecondaryMinPricePerNight() { return secondaryMinPricePerNight; }
    public void setSecondaryMinPricePerNight(BigDecimal value) { secondaryMinPricePerNight = value; }
    public BigDecimal getSecondaryMaxPricePerNight() { return secondaryMaxPricePerNight; }
    public void setSecondaryMaxPricePerNight(BigDecimal value) { secondaryMaxPricePerNight = value; }
    public boolean isPreferNearTransit() { return preferNearTransit; }
    public void setPreferNearTransit(boolean preferNearTransit) { this.preferNearTransit = preferNearTransit; }
    public String getDestination() { return destination; }
    @JsonAlias("origin")
    public void setDestination(String destination) { this.destination = destination; }
    public String getDeclinedRelaxation() { return declinedRelaxation; }
    public void setDeclinedRelaxation(String value) { declinedRelaxation = value; }
    public List<String> getRequiredAmenities() { return requiredAmenities; }
    public List<String> getGeneralAmenities() { return generalAmenities; }
    @JsonAlias("preferredAmenities")
    public void setGeneralAmenities(List<String> values) {
        generalAmenities.clear();
        if (values != null) generalAmenities.addAll(values);
    }
    public List<String> getGeneralReviewPreferences() { return generalReviewPreferences; }
    @JsonAlias("reviewPreferences")
    public void setGeneralReviewPreferences(List<String> values) {
        generalReviewPreferences.clear();
        if (values != null) generalReviewPreferences.addAll(values);
    }
    public List<String> getPriorityReviewPreferences() { return priorityReviewPreferences; }
    public List<String> getSecondaryReviewPreferences() { return secondaryReviewPreferences; }
    public List<String> getSecondaryAmenities() { return secondaryAmenities; }
    public List<String> getUnverifiedAmenities() { return unverifiedAmenities; }
    public List<String> getTransportModes() { return transportModes; }
    public List<RelaxedCondition> getAppliedRelaxations() { return appliedRelaxations; }
    public void setAppliedRelaxations(List<RelaxedCondition> values) {
        appliedRelaxations.clear();
        if (values != null) {
            appliedRelaxations.addAll(values);
        }
    }
}
