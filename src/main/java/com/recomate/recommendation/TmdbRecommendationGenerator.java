package com.recomate.recommendation;

import com.recomate.genre.Genre;
import com.recomate.recommendation.RecommendationScorer.MediaPreference;
import com.recomate.recommendation.RecommendationScorer.Scored;
import com.recomate.recommendation.tmdb.TmdbClient;
import com.recomate.recommendation.tmdb.TmdbContent;
import com.recomate.session.domain.Participant;
import com.recomate.session.domain.Recommendation;
import com.recomate.session.domain.RecommendationSession;
import com.recomate.session.domain.SessionAnalysis;
import com.recomate.session.service.RecommendationGenerator;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.IntStream;
import java.util.stream.Stream;
import org.springframework.stereotype.Component;

/** Joins TMDB candidates and scoring into the stored TOP 3 and analysis shape. */
@Component
public class TmdbRecommendationGenerator implements RecommendationGenerator {
    private static final int LIMIT = 3;
    /** Bounded so the session item stays far below the DynamoDB 400 KB item limit. */
    static final int CANDIDATE_LIMIT = 20;
    private final TmdbClient tmdb;
    private final RecommendationScorer scorer;

    public TmdbRecommendationGenerator(TmdbClient tmdb, RecommendationScorer scorer) {
        this.tmdb = tmdb;
        this.scorer = scorer;
    }

    @Override
    public Result generate(RecommendationSession session, Set<String> excluded) {
        Map<Integer, Set<Genre>> participants = participants(session);
        Set<Genre> genres = EnumSet.noneOf(Genre.class);
        participants.values().forEach(genres::addAll);
        Map<Integer, MediaPreference> preferences = preferences(session);
        Set<Ott> otts = otts(session);
        // Filter before scoring so balanced picking (#35) only ever sees allowed titles.
        List<TmdbContent> candidates = contentTypes(preferences).stream()
                .flatMap(type -> discover(type, genres, otts).stream())
                .filter(content -> !excluded.contains(RecommendationSession.contentKey(content.type().value(), content.id())))
                .toList();
        List<Scored> ranked = scorer.top(participants, preferences, candidates, Integer.MAX_VALUE);
        List<Scored> top = scorer.pickBalanced(ranked, participants.keySet(), LIMIT);
        List<Recommendation> recommendations = IntStream.range(0, top.size())
                .mapToObj(index -> recommendation(index + 1, top.get(index))).toList();
        List<Recommendation> next = ranked.stream().filter(scored -> !top.contains(scored))
                .limit(CANDIDATE_LIMIT).map(scored -> recommendation(null, scored)).toList();
        return new Result(recommendations, analysis(participants, genresOf(top)), next);
    }

    @Override
    public SessionAnalysis analyze(RecommendationSession session, List<Recommendation> recommendations) {
        List<Set<Genre>> titles = recommendations.stream().map(item -> {
            Set<Genre> genres = EnumSet.noneOf(Genre.class);
            if (item.getGenres() != null) {
                item.getGenres().stream().filter(Genre::isValidCode).map(Genre::valueOf).forEach(genres::add);
            }
            return genres;
        }).toList();
        return analysis(participants(session), titles);
    }

    /** OTT를 고르지 않았으면 기존 조회를 그대로 쓴다. */
    private List<TmdbContent> discover(ContentType type, Set<Genre> genres, Set<Ott> otts) {
        return otts.isEmpty() ? tmdb.discover(type, genres) : tmdb.discover(type, genres, otts);
    }

    /** 모든 참여자가 안 끌린다고 고른 종류는 조회하지 않는다. 둘 다 빠지면 둘 다 조회한다. */
    private static List<ContentType> contentTypes(Map<Integer, MediaPreference> preferences) {
        List<ContentType> types = Stream.of(ContentType.values())
                .filter(type -> preferences.isEmpty()
                        || !preferences.values().stream().allMatch(preference -> preference.dislike().contains(type)))
                .toList();
        return types.isEmpty() ? List.of(ContentType.values()) : types;
    }

    private static Set<Ott> otts(RecommendationSession session) {
        Set<Ott> result = EnumSet.noneOf(Ott.class);
        if (session.getOtts() != null) {
            session.getOtts().stream().filter(Ott::isValidCode).map(Ott::valueOf).forEach(result::add);
        }
        return result;
    }

    private static Map<Integer, MediaPreference> preferences(RecommendationSession session) {
        Map<Integer, MediaPreference> result = new LinkedHashMap<>();
        if (session.getParticipants() == null) return result;
        for (Participant participant : session.getParticipants()) {
            result.put(participant.getIndex(), new MediaPreference(
                    mediaTypes(participant.getLikeMediaTypes()), mediaTypes(participant.getDislikeMediaTypes())));
        }
        return result;
    }

    private static Set<ContentType> mediaTypes(List<String> values) {
        Set<ContentType> result = EnumSet.noneOf(ContentType.class);
        if (values != null) {
            values.stream().map(ContentType::fromValue).filter(Objects::nonNull).forEach(result::add);
        }
        return result;
    }

    private static List<Set<Genre>> genresOf(List<Scored> top) {
        return top.stream().map(scored -> scored.content().genres()).toList();
    }

    private static Map<Integer, Set<Genre>> participants(RecommendationSession session) {
        Map<Integer, Set<Genre>> result = new LinkedHashMap<>();
        if (session.getParticipants() == null) return result;
        for (Participant participant : session.getParticipants()) {
            Set<Genre> genres = EnumSet.noneOf(Genre.class);
            if (participant.getGenres() != null) {
                participant.getGenres().stream().filter(Genre::isValidCode).map(Genre::valueOf).forEach(genres::add);
            }
            result.put(participant.getIndex(), genres);
        }
        return result;
    }

    private static Recommendation recommendation(Integer rank, Scored scored) {
        TmdbContent content = scored.content();
        var value = new Recommendation();
        value.setRank(rank);
        value.setTmdbId(content.id());
        value.setMediaType(content.type().value());
        value.setTitle(content.title());
        value.setPosterPath(content.posterPath());
        value.setReleaseYear(content.releaseYear());
        value.setVoteAverage(content.voteAverage());
        value.setGenres(content.genres().stream().sorted().map(Genre::name).toList());
        value.setScore(scored.score());
        value.setMatchedParticipants(scored.matchedParticipants());
        return value;
    }

    private static SessionAnalysis analysis(Map<Integer, Set<Genre>> participants, List<Set<Genre>> top) {
        var analysis = new SessionAnalysis();
        analysis.setGenreScores(genreScores(participants.values()));
        List<SessionAnalysis.ParticipantMatch> matches = new ArrayList<>();
        participants.forEach((index, selected) -> matches.add(participantMatch(index, selected, top)));
        analysis.setParticipantMatch(matches);
        return analysis;
    }

    private static List<SessionAnalysis.GenreScore> genreScores(Collection<Set<Genre>> selections) {
        return Genre.all().stream().map(genre -> {
            var score = new SessionAnalysis.GenreScore();
            score.setGenre(genre.name());
            score.setCount((int) selections.stream().filter(selected -> selected.contains(genre)).count());
            return score;
        }).filter(score -> score.getCount() > 0)
                .sorted(Comparator.comparingInt(SessionAnalysis.GenreScore::getCount).reversed()).toList();
    }

    /** Match rate averages, over the recommended titles, each title's genre overlap with this participant. */
    private static SessionAnalysis.ParticipantMatch participantMatch(int index, Set<Genre> selected, List<Set<Genre>> top) {
        double total = top.stream().mapToDouble(genres -> genreOverlap(selected, genres)).sum();
        var match = new SessionAnalysis.ParticipantMatch();
        match.setIndex(index);
        match.setMatchRate(top.isEmpty() ? 0 : Math.round(100.0 * total / top.size()) / 100.0);
        return match;
    }

    /** Divides by the smaller set so choosing many genres does not cap the rate below 1. */
    private static double genreOverlap(Set<Genre> selected, Set<Genre> genres) {
        int possible = Math.min(selected.size(), genres.size());
        if (possible == 0) return 0;
        return (double) selected.stream().filter(genres::contains).count() / possible;
    }
}
