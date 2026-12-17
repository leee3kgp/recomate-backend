package com.recomate.recommendation;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.recomate.genre.Genre;
import com.recomate.recommendation.RecommendationScorer.Scored;
import com.recomate.recommendation.tmdb.TmdbContent;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Test;

class RecommendationScorerTest {
    private final RecommendationScorer scorer = new RecommendationScorer();

    private static TmdbContent content(long id, double rating, double popularity, Genre... genres) {
        return new TmdbContent(id, ContentType.MOVIE, "title" + id, null, 2024, rating, 1000, popularity, Set.of(genres));
    }

    private static final Map<Integer, Set<Genre>> GROUP =
            Map.of(1, Set.of(Genre.ACTION), 2, Set.of(Genre.DRAMA));

    @Test
    void contentMatchingEveryoneBeatsHighRatedContentMatchingOne() {
        TmdbContent all = content(1, 6.0, 50, Genre.ACTION, Genre.DRAMA);
        TmdbContent one = content(2, 9.5, 50, Genre.ACTION);

        List<Scored> result = scorer.top(GROUP, List.of(one, all), 3);

        assertEquals(List.of(1L, 2L), result.stream().map(s -> s.content().id()).toList());
        assertEquals(List.of(1, 2), result.get(0).matchedParticipants());
        assertEquals(List.of(1), result.get(1).matchedParticipants());
    }

    @Test
    void contentWithMoreChosenGenresBeatsHigherRatedPartialMatch() {
        Map<Integer, Set<Genre>> sameTaste =
                Map.of(1, Set.of(Genre.ACTION, Genre.SF), 2, Set.of(Genre.ACTION, Genre.SF));
        TmdbContent both = content(1, 7.0, 20, Genre.ACTION, Genre.SF);
        TmdbContent partial = content(2, 8.5, 80, Genre.ACTION, Genre.CRIME);
        TmdbContent single = content(3, 8.5, 80, Genre.ACTION);

        List<Scored> result = scorer.top(sameTaste, List.of(partial, single, both), 3);

        assertEquals(1L, result.get(0).content().id());
    }

    @Test
    void contentSharedByEveryoneBeatsContentFullyMatchingOne() {
        Map<Integer, Set<Genre>> differentTaste =
                Map.of(1, Set.of(Genre.ACTION, Genre.SF), 2, Set.of(Genre.ROMANCE, Genre.COMEDY));
        TmdbContent shared = content(1, 6.0, 50, Genre.ACTION, Genre.COMEDY);
        TmdbContent oneOnly = content(2, 8.0, 50, Genre.ACTION, Genre.SF);

        assertEquals(1L, scorer.top(differentTaste, List.of(oneOnly, shared), 3).get(0).content().id());
    }

    @Test
    void genreMatchAveragesCoverageAndChosenGenreShare() {
        Map<Integer, Set<Genre>> group = Map.of(1, Set.of(Genre.ACTION, Genre.SF), 2, Set.of(Genre.ACTION));

        Scored scored = scorer.top(group, List.of(content(1, 8.0, 50, Genre.ACTION)), 1).get(0);

        assertEquals(87.5, scored.score());
    }

    @Test
    void excludesContentMatchingNobody() {
        TmdbContent none = content(3, 9.0, 80, Genre.HORROR);

        assertTrue(scorer.top(GROUP, List.of(none), 3).isEmpty());
    }

    @Test
    void removesDuplicateContent() {
        TmdbContent a = content(4, 8.0, 10, Genre.ACTION);

        assertEquals(1, scorer.top(GROUP, List.of(a, a), 3).size());
    }

    @Test
    void returnsAtMostLimit() {
        List<TmdbContent> many = List.of(
                content(5, 7.0, 10, Genre.ACTION), content(6, 7.1, 10, Genre.ACTION),
                content(7, 7.2, 10, Genre.ACTION), content(8, 7.3, 10, Genre.ACTION));

        assertEquals(3, scorer.top(GROUP, many, 3).size());
    }

    private List<Long> pickedIds(List<TmdbContent> contents, int limit) {
        List<Scored> ranked = scorer.top(GROUP, contents, Integer.MAX_VALUE);
        return scorer.pickBalanced(ranked, GROUP.keySet(), limit).stream().map(s -> s.content().id()).toList();
    }

    @Test
    void pickBalancedIncludesLowerScoredContentThatCoversAnUncoveredParticipant() {
        List<TmdbContent> contents = List.of(
                content(1, 9.0, 50, Genre.ACTION), content(2, 8.5, 50, Genre.ACTION),
                content(3, 8.0, 50, Genre.ACTION), content(4, 5.0, 5, Genre.DRAMA));

        assertEquals(List.of(1L, 2L, 3L), scorer.top(GROUP, contents, 3).stream().map(s -> s.content().id()).toList());
        assertEquals(List.of(1L, 2L, 4L), pickedIds(contents, 3));
    }

    @Test
    void pickBalancedFallsBackToScoreOrderWhenNobodyMoreCanBeCovered() {
        List<TmdbContent> contents = List.of(
                content(1, 9.0, 50, Genre.ACTION), content(2, 8.5, 50, Genre.ACTION),
                content(3, 8.0, 50, Genre.ACTION), content(4, 7.0, 50, Genre.ACTION));

        assertEquals(List.of(1L, 2L, 3L), pickedIds(contents, 3));
    }

    @Test
    void pickBalancedKeepsTopScoreFirstAndReturnsAtMostWhatExists() {
        TmdbContent best = content(1, 9.5, 80, Genre.ACTION, Genre.DRAMA);
        TmdbContent other = content(2, 5.0, 5, Genre.DRAMA);

        assertEquals(List.of(1L, 2L), pickedIds(List.of(other, best), 3));
        assertTrue(scorer.pickBalanced(List.of(), GROUP.keySet(), 3).isEmpty());
    }

    @Test
    void scoreStaysWithinZeroToHundred() {
        Scored s = scorer.top(GROUP, List.of(content(9, 10.0, 100, Genre.ACTION, Genre.DRAMA)), 1).get(0);

        assertEquals(100.0, s.score());
    }

    @Test
    void mediaPreferenceMovesScoreByAtMostFivePointsAndIsNeutralWhenUnset() {
        TmdbContent movie = content(1, 8.0, 50, Genre.ACTION, Genre.DRAMA);
        double neutral = scorer.top(GROUP, List.of(movie), 1).get(0).score();
        var like = new RecommendationScorer.MediaPreference(Set.of(ContentType.MOVIE), Set.of());
        var dislike = new RecommendationScorer.MediaPreference(Set.of(), Set.of(ContentType.MOVIE));

        double unset = scorer.top(GROUP, Map.of(), List.of(movie), 1).get(0).score();
        double everyoneLikes = scorer.top(GROUP, Map.of(1, like, 2, like), List.of(movie), 1).get(0).score();
        double everyoneDislikes = scorer.top(GROUP, Map.of(1, dislike, 2, dislike), List.of(movie), 1).get(0).score();
        double split = scorer.top(GROUP, Map.of(1, like, 2, dislike), List.of(movie), 1).get(0).score();

        assertEquals(neutral, unset);
        assertEquals(neutral + 5, everyoneLikes, 0.11);
        assertEquals(neutral - 5, everyoneDislikes, 0.11);
        assertEquals(neutral, split, 0.11);
    }

    @Test
    void preferredMediaTypeBreaksCloseScores() {
        TmdbContent movie = content(1, 8.0, 50, Genre.ACTION, Genre.DRAMA);
        TmdbContent tv = new TmdbContent(2, ContentType.TV, "title2", null, 2024, 8.2, 1000, 50,
                Set.of(Genre.ACTION, Genre.DRAMA));
        var likesMovies = new RecommendationScorer.MediaPreference(Set.of(ContentType.MOVIE), Set.of());

        assertEquals(2L, scorer.top(GROUP, List.of(movie, tv), 2).get(0).content().id());
        assertEquals(1L, scorer.top(GROUP, Map.of(1, likesMovies, 2, likesMovies), List.of(movie, tv), 2)
                .get(0).content().id());
    }
}
