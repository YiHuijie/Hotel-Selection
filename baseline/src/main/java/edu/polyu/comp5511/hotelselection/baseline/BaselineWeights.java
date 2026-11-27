package edu.polyu.comp5511.hotelselection.baseline;

import java.math.BigDecimal;

/**
 * Tunable baseline scoring numbers. Change weights here; the ranker only reads these constants.
 */
public final class BaselineWeights {
    public static final BigDecimal BASE_SCORE = new BigDecimal("60");
    public static final BigDecimal DISTANCE_PER_MINUTE = new BigDecimal("0.1");
    public static final BigDecimal OWN_REVIEW = new BigDecimal("6");
    public static final BigDecimal REVIEW_WITHIN_6_MONTHS = new BigDecimal("5");
    public static final BigDecimal REVIEW_FROM_6_TO_18_MONTHS = new BigDecimal("3");
    public static final BigDecimal REVIEW_AFTER_18_MONTHS = new BigDecimal("1");
    public static final BigDecimal OTHER_REVIEW_LIMIT = new BigDecimal("15");
    public static final int RECENT_REVIEW_MONTHS = 6;
    public static final int MID_REVIEW_MONTHS = 18;
    public static final BigDecimal LONG_TERM_PREFERENCE = new BigDecimal("5");
    public static final BigDecimal SECONDARY_AMENITY = new BigDecimal("4");
    public static final BigDecimal SECONDARY_PRICE = new BigDecimal("0.05");

    private BaselineWeights() {
    }
}
