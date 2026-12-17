package com.recomate.recommendation;

import com.recomate.genre.Genre;
import com.recomate.recommendation.tmdb.TmdbContent;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.springframework.stereotype.Component;

/**
 * 점수 = 100 × (0.6×그룹 장르 일치도 + 0.25×평점 + 0.15×인기도) + 콘텐츠 종류 보정. 일치하는 참여자가 없으면 제외한다.
 * 그룹 장르 일치도 = (장르가 겹치는 참여자 비율 + 참여자별 고른 장르 충족률 평균) ÷ 2.
 * 앞 항은 더 많은 참여자를 챙기고, 뒤 항은 고른 장르를 더 많이 담은 작품을 앞세운다.
 * 콘텐츠 종류 보정 = 10 × (종류 선호 평균 − 0.5), -5~+5점. 참여자마다 작품 종류(영화/TV)가 보고 싶은 종류면 1,
 * 안 끌리는 종류면 0, 고르지 않았으면 0.5이므로 아무도 고르지 않으면 보정은 0이다.
 */
@Component
public class RecommendationScorer {
    static final double W_GENRE = 0.6;
    static final double W_RATING = 0.25;
    static final double W_POPULARITY = 0.15;
    static final double MEDIA_BONUS = 10;

    public record Scored(TmdbContent content, double score, List<Integer> matchedParticipants) {}

    /** 참여자 한 명의 콘텐츠 종류 선호 */
    public record MediaPreference(Set<ContentType> like, Set<ContentType> dislike) {
        public static final MediaPreference NONE = new MediaPreference(Set.of(), Set.of());

        double fit(ContentType type) {
            return like.contains(type) ? 1 : dislike.contains(type) ? 0 : 0.5;
        }
    }

    /** participants: 참여자 index → 선택한 내부 장르 */
    public List<Scored> top(Map<Integer, Set<Genre>> participants, Collection<TmdbContent> candidates, int limit) {
        return top(participants, Map.of(), candidates, limit);
    }

    /** preferences: 참여자 index → 콘텐츠 종류 선호. 없는 참여자는 고르지 않은 것으로 본다. */
    public List<Scored> top(Map<Integer, Set<Genre>> participants, Map<Integer, MediaPreference> preferences,
                            Collection<TmdbContent> candidates, int limit) {
        if (participants.isEmpty()) return List.of();
        double maxPopularity = candidates.stream().mapToDouble(TmdbContent::popularity).max().orElse(0);
        Set<String> seen = new HashSet<>();
        return candidates.stream()
                .filter(c -> seen.add(c.type().value() + ":" + c.id()))
                .map(c -> score(participants, preferences, c, maxPopularity))
                .filter(s -> !s.matchedParticipants().isEmpty())
                .sorted(Comparator.comparingDouble(Scored::score).reversed()
                        .thenComparing(Comparator.comparingDouble((Scored s) -> s.content().voteAverage()).reversed())
                        .thenComparingLong(s -> s.content().id()))
                .limit(limit)
                .toList();
    }

    /**
     * ranked(점수순)에서 limit개를 고른다. 1위는 최고 점수 작품이고, 이후에는 아직 일치하는 작품이 없는
     * 참여자를 가장 많이 추가하는 작품을 우선한다(동점은 점수순). 더 챙길 참여자가 없으면 점수순으로 채운다.
     * 결과는 점수 내림차순이다.
     */
    public List<Scored> pickBalanced(List<Scored> ranked, Collection<Integer> participants, int limit) {
        List<Scored> pool = new ArrayList<>(ranked);
        List<Scored> picked = new ArrayList<>();
        Set<Integer> uncovered = new HashSet<>(participants);
        while (picked.size() < limit && !pool.isEmpty()) {
            Scored next = pool.get(0);
            if (!picked.isEmpty()) {
                int best = gain(next, uncovered);
                for (Scored candidate : pool) {
                    int gain = gain(candidate, uncovered);
                    if (gain > best) {
                        next = candidate;
                        best = gain;
                    }
                }
            }
            picked.add(next);
            pool.remove(next);
            uncovered.removeAll(next.matchedParticipants());
        }
        picked.sort(Comparator.comparingDouble(Scored::score).reversed());
        return picked;
    }

    private static int gain(Scored scored, Set<Integer> uncovered) {
        return (int) scored.matchedParticipants().stream().filter(uncovered::contains).count();
    }

    private Scored score(Map<Integer, Set<Genre>> participants, Map<Integer, MediaPreference> preferences,
                         TmdbContent content, double maxPopularity) {
        List<Integer> matched = participants.entrySet().stream()
                .filter(e -> e.getValue().stream().anyMatch(content.genres()::contains))
                .map(Map.Entry::getKey).sorted().toList();
        double covered = (double) matched.size() / participants.size();
        double depth = participants.values().stream()
                .mapToDouble(selected -> selectedShare(selected, content.genres())).average().orElse(0);
        double genreMatch = (covered + depth) / 2;
        double rating = Math.min(content.voteAverage(), 10) / 10;
        double popularity = maxPopularity > 0 ? Math.log1p(content.popularity()) / Math.log1p(maxPopularity) : 0;
        double media = participants.keySet().stream()
                .mapToDouble(index -> preferences.getOrDefault(index, MediaPreference.NONE).fit(content.type()))
                .average().orElse(0.5);
        double score = 100 * (W_GENRE * genreMatch + W_RATING * rating + W_POPULARITY * popularity)
                + MEDIA_BONUS * (media - 0.5);
        return new Scored(content, Math.round(score * 10) / 10.0, matched);
    }

    private static double selectedShare(Set<Genre> selected, Set<Genre> genres) {
        if (selected.isEmpty()) return 0;
        return (double) selected.stream().filter(genres::contains).count() / selected.size();
    }
}
