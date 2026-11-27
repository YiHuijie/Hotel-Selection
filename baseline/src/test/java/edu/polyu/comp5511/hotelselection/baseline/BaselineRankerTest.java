package edu.polyu.comp5511.hotelselection.baseline;

import edu.polyu.comp5511.hotelselection.domain.DistanceEstimate;
import edu.polyu.comp5511.hotelselection.domain.Hotel;
import edu.polyu.comp5511.hotelselection.domain.HotelCandidate;
import edu.polyu.comp5511.hotelselection.domain.MemoryPreference;
import edu.polyu.comp5511.hotelselection.domain.Requirements;
import edu.polyu.comp5511.hotelselection.domain.RoomOffer;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class BaselineRankerTest {
    private static final LocalDate TODAY = LocalDate.parse("2026-11-17");
    private final BaselineRanker ranker = new BaselineRanker();

    @Test
    void ownReviewAddsSixAndStaysOutsideTheOtherReviewScale() {
        Requirements requirements = new Requirements();
        requirements.getPriorityReviewPreferences().add("安静");
        HotelCandidate ownAndOther = candidate(1, "Both", 4.0, true, room(10, 1, "180"));
        HotelCandidate ownOnly = candidate(2, "Own", 4.0, true, room(20, 2, "180"));

        List<BaselineRanking> ranked = ranker.rank(requirements, List.of(ownOnly, ownAndOther),
                List.of(review(1, 11, "安静", "MATCHED", "2026-11-01T00:00:00", true),
                        review(1, 12, "安静", "MATCHED", "2026-11-01T00:00:00", false),
                        review(2, 21, "安静", "CONTRADICTED", "2026-11-01T00:00:00", true)),
                List.of(), List.of(), TODAY);

        assertEquals(81, ranking(ranked, 1).score());
        assertTrue(ranking(ranked, 1).reasons().contains("本用户评价“安静”：符合"));
        assertTrue(ranking(ranked, 1).reasons().contains("其他评价规范化为 15"));
        assertEquals(54, ranking(ranked, 2).score());
        assertTrue(ranking(ranked, 2).reasons().contains("本用户评价“安静”：不符合"));
    }

    @Test
    void otherReviewsNormalizeByAgeWeightAndIgnoreUnknown() {
        Requirements requirements = new Requirements();
        requirements.getGeneralReviewPreferences().add("卫生");
        requirements.getSecondaryReviewPreferences().add("安静");
        HotelCandidate mixed = candidate(1, "Mixed", 4.0, false, room(10, 1, "180"));
        HotelCandidate recentOnly = candidate(2, "Recent", 4.0, false, room(20, 2, "180"));
        HotelCandidate unknown = candidate(3, "Unknown", 4.0, false, room(30, 3, "180"));

        List<BaselineRanking> ranked = ranker.rank(requirements, List.of(mixed, recentOnly, unknown),
                List.of(review(1, 11, "卫生", "MATCHED", "2026-08-01T00:00:00", false),
                        review(1, 12, "卫生", "CONTRADICTED", "2024-01-01T00:00:00", false),
                        review(1, 13, "安静", "UNKNOWN", null, false),
                        review(2, 21, "卫生", "MATCHED", "2025-05-17T00:00:00", false),
                        review(2, 22, "安静", "MATCHED", "2026-11-01T00:00:00", false),
                        review(3, 31, "卫生", "UNKNOWN", "2026-11-01T00:00:00", false)),
                List.of(), List.of(), TODAY);

        assertEquals(70, ranking(ranked, 1).score());
        assertEquals(75, ranking(ranked, 2).score());
        assertEquals(60, ranking(ranked, 3).score());
        assertTrue(ranking(ranked, 3).reasons().stream().noneMatch(reason -> reason.contains("卫生")));
    }

    @Test
    void secondaryAmenityAndPriceAdjustFromTheBaseScore() {
        Requirements requirements = new Requirements();
        requirements.getSecondaryAmenities().add("gym");
        requirements.setSecondaryMaxPricePerNight(new BigDecimal("400"));
        requirements.setSecondaryMinPricePerNight(new BigDecimal("200"));
        requirements.setMaxPricePerNight(new BigDecimal("100"));
        requirements.getRequiredAmenities().add("laundry");
        HotelCandidate within = candidate(1, "Within", 4.0, true, room(10, 1, "300"));
        HotelCandidate expensive = candidate(2, "Expensive", 4.0, false, room(20, 2, "800"));
        HotelCandidate cheap = candidate(3, "Cheap", 4.0, null, room(30, 3, "100"));

        List<BaselineRanking> ranked = ranker.rank(requirements, List.of(expensive, cheap, within),
                List.of(), List.of(), List.of(), TODAY);

        assertEquals(64, ranking(ranked, 1).score());
        assertTrue(ranking(ranked, 1).reasons().contains("次要设施：健身房已确认"));
        assertEquals(36, ranking(ranked, 2).score());
        assertTrue(ranking(ranked, 2).reasons().contains("次要价格：房价 800 高于 400，超出 400"));
        assertEquals(55, ranking(ranked, 3).score());
        assertTrue(ranking(ranked, 3).reasons().contains("次要价格：房价 100 低于 200，差额 100"));
        assertTrue(ranking(ranked, 3).reasons().stream().noneMatch(reason -> reason.contains("健身房")));
        assertTrue(ranked.stream().flatMap(item -> item.reasons().stream())
                .noneMatch(reason -> reason.contains("优先")));
    }

    @Test
    void longTermAmenityIsScoredOnceAndSkippedWhenAlreadyRequested() {
        Requirements requirements = new Requirements();
        HotelCandidate withLaundry = candidate(1, "Laundry", 4.0, false, true, room(10, 1, "180"));
        HotelCandidate without = candidate(2, "None", 4.0, false, false, room(20, 2, "180"));

        List<BaselineRanking> ranked = ranker.rank(requirements, List.of(without, withLaundry), List.of(),
                List.of(new MemoryPreference("AMENITY", "洗衣房"), new MemoryPreference("REVIEW", "安静")),
                List.of(), TODAY);

        assertEquals(List.of(1L, 2L), ranked.stream().map(BaselineRanking::hotelId).toList());
        assertEquals(65, ranked.get(0).score());
        assertEquals(55, ranked.get(1).score());
        assertTrue(ranked.get(0).reasons().contains("长期设施偏好“洗衣房”：已确认"));

        Requirements alreadyRequested = new Requirements();
        alreadyRequested.getGeneralAmenities().add("laundry");
        alreadyRequested.getSecondaryAmenities().add("gym");
        HotelCandidate both = candidate(3, "Both", 4.0, false, true, room(30, 3, "180"));
        BaselineRanking once = ranker.rank(alreadyRequested, List.of(both), List.of(),
                List.of(new MemoryPreference("AMENITY", "洗衣房")), List.of(), TODAY).get(0);
        assertEquals(56, once.score());
        assertTrue(once.reasons().stream().noneMatch(reason -> reason.contains("长期设施")));
        assertTrue(once.reasons().contains("次要设施：健身房已确认没有"));
    }

    @Test
    void distanceUsesDrivingWithTheShortestOtherMode() {
        Requirements mixed = new Requirements();
        mixed.getTransportModes().addAll(List.of("driving", "walking", "transit"));
        HotelCandidate averaged = candidate(1, "Averaged", 4.0, false, room(10, 1, "180"));
        BaselineRanking average = ranker.rank(mixed, List.of(averaged), List.of(), List.of(),
                List.of(new DistanceEstimate(1, "driving", 5000, 1200, List.of()),
                        new DistanceEstimate(1, "walking", 800, 600, List.of()),
                        new DistanceEstimate(1, "transit", 3000, 1800, List.of())),
                TODAY).get(0);
        assertEquals(58.5, average.score());
        assertTrue(average.reasons().contains("路线代表耗时 15 分钟"));

        Requirements walkingOnly = new Requirements();
        walkingOnly.getTransportModes().addAll(List.of("walking", "transit"));
        BaselineRanking shortest = ranker.rank(walkingOnly, List.of(averaged), List.of(), List.of(),
                List.of(new DistanceEstimate(1, "walking", 800, 600, List.of()),
                        new DistanceEstimate(1, "transit", 3000, 1800, List.of()),
                        new DistanceEstimate(1, "driving", 5000, 1200, List.of())),
                TODAY).get(0);
        assertEquals(59, shortest.score());

        Requirements drivingOnly = new Requirements();
        drivingOnly.getTransportModes().add("driving");
        BaselineRanking driving = ranker.rank(drivingOnly, List.of(averaged), List.of(), List.of(),
                List.of(new DistanceEstimate(1, "driving", 5000, 1200, List.of())), TODAY).get(0);
        assertEquals(58, driving.score());

        Requirements missing = new Requirements();
        missing.getTransportModes().add("walking");
        BaselineRanking unavailable = ranker.rank(missing, List.of(averaged), List.of(), List.of(),
                List.of(), TODAY).get(0);
        assertEquals(60, unavailable.score());
        assertTrue(unavailable.reasons().stream().noneMatch(reason -> reason.contains("路线")));
    }

    @Test
    void noEvidenceStaysAtSixtyAndScoresClampToTheValidRange() {
        Requirements requirements = new Requirements();
        requirements.setGeneralMaxPricePerNight(new BigDecimal("100"));
        HotelCandidate rated = candidate(1, "Rated", 4.5, false, room(10, 1, "180"));
        BaselineRanking neutral = ranker.rank(requirements, List.of(rated), List.of(), List.of(), List.of(), TODAY)
                .get(0);
        assertEquals(60, neutral.score());
        assertTrue(neutral.reasons().get(0).contains("初始评分 60"));

        List<BaselineReviewMatch> manyOwn = new java.util.ArrayList<>();
        for (int i = 0; i < 8; i++) {
            manyOwn.add(review(1, i + 1, "安静", "MATCHED", "2026-11-01T00:00:00", true));
        }
        BaselineRanking high = ranker.rank(requirements, List.of(rated), manyOwn, List.of(), List.of(), TODAY).get(0);
        assertEquals(100, high.score());

        List<BaselineReviewMatch> negative = new java.util.ArrayList<>();
        for (int i = 0; i < 12; i++) {
            negative.add(review(1, i + 1, "安静", "CONTRADICTED", "2026-11-01T00:00:00", true));
        }
        BaselineRanking low = ranker.rank(requirements, List.of(rated), negative, List.of(), List.of(), TODAY).get(0);
        assertEquals(0, low.score());
    }

    @Test
    void selectsTheHigherScoringRoomAndReturnsAtMostThreeHotels() {
        Requirements requirements = new Requirements();
        requirements.setSecondaryMaxPricePerNight(new BigDecimal("200"));
        HotelCandidate hotel = candidate(1, "Choice", null, false,
                room(11, 1, "250"), room(10, 1, "180"));
        HotelCandidate second = candidate(2, "Two", null, false, room(20, 2, "180"));
        HotelCandidate third = candidate(3, "Three", null, false, room(30, 3, "180"));
        HotelCandidate fourth = candidate(4, "Four", null, false, room(40, 4, "180"));

        List<BaselineRanking> ranked = ranker.rank(requirements, List.of(fourth, third, second, hotel),
                List.of(), List.of(), List.of(), TODAY);

        assertEquals(List.of(1L, 2L, 3L), ranked.stream().map(BaselineRanking::hotelId).toList());
        assertEquals(10, ranked.get(0).roomOfferId());
        assertEquals(60, ranked.get(0).score());
    }

    @Test
    void rejectsMissingRequirementsAndInvalidReviewResults() {
        assertEquals(List.of(), ranker.rank(new Requirements(), List.of(), List.of(), List.of(), List.of(), TODAY));
        assertThrows(IllegalArgumentException.class,
                () -> ranker.rank(null, List.of(), List.of(), List.of(), List.of(), TODAY));
        assertThrows(IllegalArgumentException.class,
                () -> ranker.rank(new Requirements(), List.of(), List.of(), List.of(), List.of(), null));
        Requirements requirements = new Requirements();
        assertThrows(IllegalArgumentException.class, () -> ranker.rank(requirements,
                List.of(candidate(1, "First", 4.0, false, room(10, 1, "180"))),
                List.of(review(1, 1, "安静", "MAYBE", null, false)), List.of(), List.of(), TODAY));
    }

    private BaselineRanking ranking(List<BaselineRanking> ranked, long hotelId) {
        return ranked.stream().filter(item -> item.hotelId() == hotelId).findFirst().orElseThrow();
    }

    private BaselineReviewMatch review(long hotelId, long reviewId, String preference, String result,
            String createdAt, boolean own) {
        return new BaselineReviewMatch(hotelId, reviewId, preference, result,
                createdAt == null ? null : LocalDateTime.parse(createdAt), own);
    }

    private HotelCandidate candidate(long id, String name, Double rating, Boolean gym, RoomOffer... rooms) {
        return candidate(id, name, rating, gym, false, rooms);
    }

    private HotelCandidate candidate(long id, String name, Double rating, Boolean gym, boolean laundry,
            RoomOffer... rooms) {
        Hotel hotel = new Hotel(id, name, "杭州市", "Central", rating,
                null, null, "", null, new BigDecimal("120.1"), new BigDecimal("30.2"),
                null, "浙江省", "西湖", 2010, 2019, null,
                gym, laundry, false, null, null, null, null, null, null);
        return new HotelCandidate(hotel, List.of(rooms));
    }

    private RoomOffer room(long id, long hotelId, String price) {
        return new RoomOffer(id, hotelId, "King", new BigDecimal(price), true,
                LocalDate.parse("2026-12-10"), LocalDate.parse("2026-12-11"), true, true);
    }
}
