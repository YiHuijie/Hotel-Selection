package edu.polyu.comp5511.hotelselection.baseline;

import edu.polyu.comp5511.hotelselection.domain.DistanceEstimate;
import edu.polyu.comp5511.hotelselection.domain.Hotel;
import edu.polyu.comp5511.hotelselection.domain.HotelCandidate;
import edu.polyu.comp5511.hotelselection.domain.MemoryPreference;
import edu.polyu.comp5511.hotelselection.domain.Requirements;
import edu.polyu.comp5511.hotelselection.domain.RoomOffer;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Scores already filtered hotel candidates from a base score using {@link BaselineWeights}.
 * It does not call a model. At most three hotels are returned.
 */
public class BaselineRanker {
    private static final int RESULT_LIMIT = 3;
    private static final BigDecimal SCORE_MIN = BigDecimal.ZERO;
    private static final BigDecimal SCORE_MAX = new BigDecimal("100");
    private static final BigDecimal SECONDS_PER_MINUTE = new BigDecimal("60");

    public List<BaselineRanking> rank(
            Requirements requirements,
            List<HotelCandidate> candidates,
            List<BaselineReviewMatch> reviews,
            List<MemoryPreference> memory,
            List<DistanceEstimate> distances,
            LocalDate today) {
        if (requirements == null) {
            throw new IllegalArgumentException("需求不能为空。");
        }
        if (today == null) {
            throw new IllegalArgumentException("评分日期不能为空。");
        }
        List<HotelCandidate> available = candidates == null ? List.of() : candidates.stream()
                .filter(candidate -> candidate != null && candidate.hotel() != null
                        && candidate.roomOffers() != null && !candidate.roomOffers().isEmpty())
                .toList();
        if (available.isEmpty()) {
            return List.of();
        }
        Map<Long, Map<String, Double>> durations = durationsByHotel(distances, requirements.getTransportModes());
        List<ScoredRoom> scored = new ArrayList<>();
        for (HotelCandidate candidate : available) {
            ScoredRoom best = null;
            for (RoomOffer room : candidate.roomOffers()) {
                if (room == null) {
                    continue;
                }
                ScoredRoom current = scoreRoom(requirements, candidate, room, reviews, memory,
                        durations.getOrDefault(candidate.hotel().id(), Map.of()), today);
                if (best == null || roomOrder().compare(current, best) < 0) {
                    best = current;
                }
            }
            if (best != null) {
                scored.add(best);
            }
        }
        return scored.stream()
                .sorted(hotelOrder())
                .limit(RESULT_LIMIT)
                .map(room -> new BaselineRanking(room.hotelId, room.roomOfferId, room.score, room.reasons))
                .toList();
    }

    private ScoredRoom scoreRoom(
            Requirements requirements, HotelCandidate candidate, RoomOffer room,
            List<BaselineReviewMatch> reviews, List<MemoryPreference> memory,
            Map<String, Double> durations, LocalDate today) {
        Score score = new Score();
        Hotel hotel = candidate.hotel();
        addReviews(score, hotel.id(), reviews, today);
        addMemory(score, requirements, hotel, room, memory);
        addAmenities(score, requirements.getSecondaryAmenities(), hotel, room);
        addSecondaryPrice(score, requirements, room.pricePerNight());
        addRoute(score, durations);
        return new ScoredRoom(hotel.id(), room.id(), score.finish(), hotel.rating(), room.pricePerNight(),
                List.copyOf(score.reasons));
    }

    private void addReviews(Score score, long hotelId, List<BaselineReviewMatch> reviews, LocalDate today) {
        if (reviews == null) {
            return;
        }
        BigDecimal signed = BigDecimal.ZERO;
        BigDecimal absolute = BigDecimal.ZERO;
        for (BaselineReviewMatch review : reviews) {
            if (review == null || review.hotelId() != hotelId || review.preference() == null
                    || review.preference().isBlank()) {
                continue;
            }
            if (!List.of("MATCHED", "CONTRADICTED", "UNKNOWN").contains(review.result())) {
                throw new IllegalArgumentException("评价结果无效：" + review.result());
            }
            if ("UNKNOWN".equals(review.result())) {
                continue;
            }
            BigDecimal weight = review.own() ? BaselineWeights.OWN_REVIEW : otherReviewWeight(review, today);
            boolean matched = "MATCHED".equals(review.result());
            if (review.own()) {
                score.add(matched ? weight : weight.negate(),
                        "本用户评价“" + review.preference() + "”：" + (matched ? "符合" : "不符合"));
                continue;
            }
            signed = signed.add(matched ? weight : weight.negate());
            absolute = absolute.add(weight);
        }
        if (absolute.signum() == 0) {
            return;
        }
        BigDecimal contribution = BaselineWeights.OTHER_REVIEW_LIMIT.multiply(signed)
                .divide(absolute, 10, RoundingMode.HALF_UP);
        score.add(contribution, "其他评价规范化为 " + plain(contribution));
    }

    private BigDecimal otherReviewWeight(BaselineReviewMatch review, LocalDate today) {
        if (review.createdAt() == null) {
            return BaselineWeights.REVIEW_AFTER_18_MONTHS;
        }
        long months = ChronoUnit.MONTHS.between(review.createdAt().toLocalDate(), today);
        if (months <= BaselineWeights.RECENT_REVIEW_MONTHS) {
            return BaselineWeights.REVIEW_WITHIN_6_MONTHS;
        }
        if (months <= BaselineWeights.MID_REVIEW_MONTHS) {
            return BaselineWeights.REVIEW_FROM_6_TO_18_MONTHS;
        }
        return BaselineWeights.REVIEW_AFTER_18_MONTHS;
    }

    private void addMemory(Score score, Requirements requirements, Hotel hotel, RoomOffer room,
            List<MemoryPreference> memory) {
        if (memory == null) {
            return;
        }
        Set<String> seen = new LinkedHashSet<>();
        for (MemoryPreference preference : memory) {
            if (preference == null || !"AMENITY".equals(preference.type()) || preference.value() == null
                    || preference.value().isBlank() || !seen.add(preference.value())) {
                continue;
            }
            String amenity = memoryAmenity(preference.value());
            if (amenity == null || currentAmenities(requirements).contains(amenity)) {
                continue;
            }
            Boolean available = amenityAvailability(hotel, room, amenity);
            if (available == null) {
                continue;
            }
            score.add(available ? BaselineWeights.LONG_TERM_PREFERENCE : BaselineWeights.LONG_TERM_PREFERENCE.negate(),
                    "长期设施偏好“" + preference.value() + "”：" + (available ? "已确认" : "已确认没有"));
        }
    }

    private void addAmenities(Score score, List<String> amenities, Hotel hotel, RoomOffer room) {
        if (amenities == null) {
            return;
        }
        for (String amenity : amenities) {
            Boolean available = amenityAvailability(hotel, room, amenity);
            if (available == null) {
                continue;
            }
            score.add(available ? BaselineWeights.SECONDARY_AMENITY : BaselineWeights.SECONDARY_AMENITY.negate(),
                    "次要设施：" + amenityLabel(amenity) + (available ? "已确认" : "已确认没有"));
        }
    }

    private void addSecondaryPrice(Score score, Requirements requirements, BigDecimal price) {
        BigDecimal maximum = requirements.getSecondaryMaxPricePerNight();
        BigDecimal minimum = requirements.getSecondaryMinPricePerNight();
        if (price == null || (maximum == null && minimum == null)) {
            return;
        }
        if (maximum != null && price.compareTo(maximum) > 0) {
            BigDecimal excess = price.subtract(maximum);
            score.add(excess.multiply(BaselineWeights.SECONDARY_PRICE).negate(),
                    "次要价格：房价 " + plain(price) + " 高于 " + plain(maximum) + "，超出 " + plain(excess));
        } else if (minimum != null && price.compareTo(minimum) < 0) {
            BigDecimal excess = minimum.subtract(price);
            score.add(excess.multiply(BaselineWeights.SECONDARY_PRICE).negate(),
                    "次要价格：房价 " + plain(price) + " 低于 " + plain(minimum) + "，差额 " + plain(excess));
        }
    }

    private void addRoute(Score score, Map<String, Double> durations) {
        Double seconds = representativeSeconds(durations);
        if (seconds == null) {
            return;
        }
        BigDecimal minutes = BigDecimal.valueOf(seconds).divide(SECONDS_PER_MINUTE, 10, RoundingMode.HALF_UP);
        score.add(minutes.multiply(BaselineWeights.DISTANCE_PER_MINUTE).negate(),
                "路线代表耗时 " + plain(minutes) + " 分钟");
    }

    private Double representativeSeconds(Map<String, Double> durations) {
        if (durations == null || durations.isEmpty()) {
            return null;
        }
        Double driving = durations.get("driving");
        List<Double> others = durations.entrySet().stream()
                .filter(entry -> !"driving".equals(entry.getKey()))
                .map(Map.Entry::getValue)
                .toList();
        if (driving != null && !others.isEmpty()) {
            double otherMin = others.stream().min(Double::compare).orElseThrow();
            return (driving + otherMin) / 2.0;
        }
        return durations.values().stream().min(Double::compare).orElseThrow();
    }

    private Set<String> currentAmenities(Requirements requirements) {
        Set<String> amenities = new LinkedHashSet<>();
        addAll(amenities, requirements.getRequiredAmenities());
        addAll(amenities, requirements.getGeneralAmenities());
        addAll(amenities, requirements.getSecondaryAmenities());
        return amenities;
    }

    private void addAll(Set<String> target, List<String> values) {
        if (values != null) {
            target.addAll(values);
        }
    }

    private Map<Long, Map<String, Double>> durationsByHotel(List<DistanceEstimate> distances, List<String> modes) {
        Map<Long, Map<String, Double>> byHotel = new HashMap<>();
        if (distances == null || modes == null || modes.isEmpty()) {
            return byHotel;
        }
        for (DistanceEstimate estimate : distances) {
            if (estimate == null || !modes.contains(estimate.transportMode())
                    || !Double.isFinite(estimate.durationSeconds()) || estimate.durationSeconds() < 0) {
                continue;
            }
            byHotel.computeIfAbsent(estimate.hotelId(), ignored -> new HashMap<>())
                    .merge(estimate.transportMode(), estimate.durationSeconds(), Math::min);
        }
        return byHotel;
    }

    private Boolean amenityAvailability(Hotel hotel, RoomOffer room, String amenity) {
        if (amenity == null) {
            return null;
        }
        return switch (amenity) {
            case "breakfast" -> room.breakfast();
            case "hair_dryer" -> room.hairDryer();
            case "towels" -> room.towels();
            case "gym" -> hotel.gym();
            case "laundry" -> hotel.laundry();
            case "parking" -> hotel.parking();
            case "luggage_storage" -> hotel.luggageStorage();
            case "robot_service" -> hotel.robotService();
            case "restaurant" -> hotel.restaurant();
            case "taxi_service" -> hotel.taxiService();
            case "meeting_room" -> hotel.meetingRoom();
            case "accessibility" -> hotel.accessibility();
            default -> null;
        };
    }

    private String memoryAmenity(String preference) {
        return switch (preference) {
            case "breakfast", "早餐", "含早餐" -> "breakfast";
            case "gym", "健身房" -> "gym";
            case "laundry", "洗衣房", "洗衣服务" -> "laundry";
            case "parking", "停车场" -> "parking";
            case "luggage_storage", "行李寄存" -> "luggage_storage";
            case "robot_service", "机器人服务" -> "robot_service";
            case "restaurant", "餐厅" -> "restaurant";
            case "taxi_service", "叫车服务", "出租车服务" -> "taxi_service";
            case "meeting_room", "会议室" -> "meeting_room";
            case "accessibility", "无障碍设施" -> "accessibility";
            case "hair_dryer", "吹风机" -> "hair_dryer";
            case "towels", "毛巾" -> "towels";
            default -> null;
        };
    }

    private String amenityLabel(String amenity) {
        return switch (amenity) {
            case "breakfast" -> "早餐";
            case "gym" -> "健身房";
            case "laundry" -> "洗衣服务";
            case "parking" -> "停车场";
            case "luggage_storage" -> "行李寄存";
            case "robot_service" -> "机器人服务";
            case "restaurant" -> "餐厅";
            case "taxi_service" -> "出租车服务";
            case "meeting_room" -> "会议室";
            case "accessibility" -> "无障碍设施";
            case "hair_dryer" -> "吹风机";
            case "towels" -> "毛巾";
            default -> amenity;
        };
    }

    private String plain(BigDecimal value) {
        return value.stripTrailingZeros().toPlainString();
    }

    private Comparator<ScoredRoom> roomOrder() {
        return Comparator.comparingDouble((ScoredRoom room) -> room.score).reversed()
                .thenComparing(room -> room.price, Comparator.nullsLast(Comparator.naturalOrder()))
                .thenComparingLong(room -> room.roomOfferId);
    }

    private Comparator<ScoredRoom> hotelOrder() {
        return Comparator.comparingDouble((ScoredRoom room) -> room.score).reversed()
                .thenComparing(room -> room.rating, Comparator.nullsLast(Comparator.reverseOrder()))
                .thenComparing(room -> room.price, Comparator.nullsLast(Comparator.naturalOrder()))
                .thenComparingLong(room -> room.hotelId);
    }

    private static final class Score {
        private BigDecimal value = BaselineWeights.BASE_SCORE;
        private final List<String> reasons = new ArrayList<>();

        private Score() {
            reasons.add("初始评分 " + BaselineWeights.BASE_SCORE.stripTrailingZeros().toPlainString());
        }

        private void add(BigDecimal delta, String reason) {
            if (delta.signum() == 0) {
                return;
            }
            value = value.add(delta);
            reasons.add(reason);
        }

        private double finish() {
            BigDecimal rounded = value.setScale(1, RoundingMode.HALF_UP);
            if (rounded.compareTo(SCORE_MIN) < 0) {
                reasons.add("评分低于 0，记为 0");
                return 0;
            }
            if (rounded.compareTo(SCORE_MAX) > 0) {
                reasons.add("评分高于 100，记为 100");
                return 100;
            }
            return rounded.doubleValue();
        }
    }

    private record ScoredRoom(
            long hotelId, long roomOfferId, double score, Double rating, BigDecimal price, List<String> reasons) {
    }
}
