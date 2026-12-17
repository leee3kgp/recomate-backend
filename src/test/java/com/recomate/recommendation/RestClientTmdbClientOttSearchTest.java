package com.recomate.recommendation;

import static org.assertj.core.api.Assertions.assertThat;

import com.recomate.genre.Genre;
import com.recomate.recommendation.tmdb.RestClientTmdbClient;
import com.recomate.recommendation.tmdb.TmdbContent;
import com.sun.net.httpserver.HttpServer;
import java.net.InetSocketAddress;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Set;
import java.util.concurrent.CopyOnWriteArrayList;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/** 로컬 HTTP 서버를 TMDB 대신 띄워 OTT 조건 조회와 제목 검색의 실제 쿼리·응답 매핑을 확인한다. */
class RestClientTmdbClientOttSearchTest {
    private static final List<String> REQUESTS = new CopyOnWriteArrayList<>();
    private static HttpServer server;

    @BeforeAll
    static void start() throws Exception {
        server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/", exchange -> {
            String path = exchange.getRequestURI().getPath();
            String query = exchange.getRequestURI().getRawQuery();
            REQUESTS.add(path + "?" + (query == null ? "" : URLDecoder.decode(query, StandardCharsets.UTF_8)));
            String json = switch (path) {
                case "/watch/providers/movie", "/watch/providers/tv" -> """
                        {"results": [
                          {"provider_id": 8, "provider_name": "Netflix", "display_priority": 1},
                          {"provider_id": 1796, "provider_name": "Netflix basic with Ads", "display_priority": 2},
                          {"provider_id": 97, "provider_name": "Watcha", "display_priority": 3},
                          {"provider_id": 356, "provider_name": "wavve", "display_priority": 4}]}""";
                case "/search/multi" -> """
                        {"results": [
                          {"id": 603, "media_type": "movie", "title": "매트릭스", "release_date": "1999-03-31",
                           "vote_average": 8.2, "vote_count": 26000, "popularity": 80.0, "genre_ids": [28, 878]},
                          {"id": 6384, "media_type": "person", "name": "키아누 리브스", "popularity": 50.0},
                          {"id": 1, "media_type": "movie", "adult": true, "title": "성인", "vote_average": 5.0},
                          {"id": 1399, "media_type": "tv", "name": "왕좌의 게임", "first_air_date": "2011-04-17",
                           "vote_average": 8.5, "vote_count": 25000, "popularity": 90.0, "genre_ids": [18]}]}""";
                default -> """
                        {"results": [
                          {"id": 10, "title": "영화", "name": "드라마", "release_date": "2026-11-01",
                           "first_air_date": "2026-11-01", "vote_average": 7.5, "vote_count": 300, "popularity": 10.0,
                           "genre_ids": [28, 10759]}]}""";
            };
            byte[] bytes = json.getBytes(StandardCharsets.UTF_8);
            exchange.getResponseHeaders().set("Content-Type", "application/json");
            exchange.sendResponseHeaders(200, bytes.length);
            try (var out = exchange.getResponseBody()) { out.write(bytes); }
        });
        server.start();
    }

    @AfterAll
    static void stop() {
        server.stop(0);
    }

    @BeforeEach
    void clear() {
        REQUESTS.clear();
    }

    private static RestClientTmdbClient client() {
        return new RestClientTmdbClient("http://127.0.0.1:" + server.getAddress().getPort(), "test-token");
    }

    @Test
    void plainDiscoveryKeepsExistingQuery() {
        client().discover(ContentType.MOVIE, List.of(Genre.ACTION));

        assertThat(REQUESTS).hasSize(1);
        assertThat(REQUESTS.get(0)).startsWith("/discover/movie?").contains("vote_count.gte=200", "with_genres=28")
                .doesNotContain("with_watch_providers", "watch_region");
    }

    @Test
    void ottDiscoveryMatchesProviderNamesAndCachesTheProviderList() {
        var client = client();

        List<TmdbContent> found = client.discover(ContentType.MOVIE, List.of(Genre.ACTION), Set.of(Ott.NETFLIX, Ott.WAVVE));
        client.discover(ContentType.MOVIE, List.of(Genre.ACTION), Set.of(Ott.NETFLIX));

        assertThat(found).extracting(TmdbContent::id).containsExactly(10L);
        assertThat(REQUESTS.get(0)).startsWith("/watch/providers/movie?").contains("watch_region=KR");
        // 광고형 요금제(1796)도 넷플릭스로 보고 OR(|)로 묶는다.
        assertThat(REQUESTS.get(1)).startsWith("/discover/movie?")
                .contains("with_watch_providers=8|356|1796", "watch_region=KR", "with_watch_monetization_types=flatrate",
                        "vote_count.gte=30");
        // 제공처 목록은 한 번만 조회한다.
        assertThat(REQUESTS).hasSize(3);
        assertThat(REQUESTS.get(2)).startsWith("/discover/movie?").contains("with_watch_providers=8|1796");
    }

    @Test
    void ottMissingFromTheProviderListReturnsNothingWithoutDiscovery() {
        List<TmdbContent> found = client().discover(ContentType.TV, List.of(Genre.ACTION), Set.of(Ott.LAFTEL));

        assertThat(found).isEmpty();
        assertThat(REQUESTS).hasSize(1);
        assertThat(REQUESTS.get(0)).startsWith("/watch/providers/tv?");
    }

    @Test
    void searchKeepsMoviesAndTvOnlyAndEncodesTheQuery() {
        List<TmdbContent> found = client().search("매트릭스 & 리로디드");

        assertThat(found).extracting(TmdbContent::id).containsExactly(603L, 1399L);
        assertThat(found.get(0).type()).isEqualTo(ContentType.MOVIE);
        assertThat(found.get(0).genres()).containsExactlyInAnyOrder(Genre.ACTION, Genre.SF);
        assertThat(found.get(1).type()).isEqualTo(ContentType.TV);
        assertThat(found.get(1).title()).isEqualTo("왕좌의 게임");
        assertThat(REQUESTS.get(0)).startsWith("/search/multi?")
                .contains("query=매트릭스 & 리로디드", "language=ko-KR", "include_adult=false");
    }
}
