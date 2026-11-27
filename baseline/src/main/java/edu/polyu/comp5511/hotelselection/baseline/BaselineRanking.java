package edu.polyu.comp5511.hotelselection.baseline;

import java.util.List;

public record BaselineRanking(long hotelId, long roomOfferId, double score, List<String> reasons) {
    public BaselineRanking {
        reasons = reasons == null ? List.of() : List.copyOf(reasons);
    }
}
