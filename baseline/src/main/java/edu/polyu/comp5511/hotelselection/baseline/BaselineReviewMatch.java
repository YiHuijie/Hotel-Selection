package edu.polyu.comp5511.hotelselection.baseline;

import java.time.LocalDateTime;

public record BaselineReviewMatch(
        long hotelId,
        long reviewId,
        String preference,
        String result,
        LocalDateTime createdAt,
        boolean own) {
}
