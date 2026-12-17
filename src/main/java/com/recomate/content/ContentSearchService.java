package com.recomate.content;

import com.github.benmanes.caffeine.cache.Cache;
import com.github.benmanes.caffeine.cache.Caffeine;
import com.github.benmanes.caffeine.cache.Ticker;
import com.recomate.common.ApiException;
import com.recomate.popular.PopularResponse;
import com.recomate.recommendation.tmdb.TmdbClient;
import com.recomate.recommendation.tmdb.TmdbContent;
import java.time.Duration;
import java.util.List;
import java.util.Locale;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

/**
 * 영화·TV 제목 검색. 결과는 모든 사용자에게 같으므로 소문자로 맞춘 검색어를 키로 인스턴스 메모리에 잠시 보관한다.
 * TMDB 오류(502)는 캐시하지 않는다.
 */
@Service
public class ContentSearchService {
    static final int MAX_QUERY_LENGTH = 50;
    static final int MAX_RESULTS = 20;
    private static final int MAX_CACHED_QUERIES = 500;

    private final TmdbClient tmdb;
    private final Cache<String, List<TmdbContent>> cache;

    @Autowired
    public ContentSearchService(TmdbClient tmdb, @Value("${recomate.content.cache-minutes:30}") long cacheMinutes) {
        this(tmdb, Duration.ofMinutes(cacheMinutes), Ticker.systemTicker());
    }

    ContentSearchService(TmdbClient tmdb, Duration ttl, Ticker ticker) {
        this.tmdb = tmdb;
        this.cache = Caffeine.newBuilder().expireAfterWrite(ttl).maximumSize(MAX_CACHED_QUERIES).ticker(ticker).build();
    }

    public ContentSearchResponse search(String raw) {
        String query = raw == null ? "" : raw.strip().replaceAll("\\s+", " ");
        if (query.isEmpty() || query.codePointCount(0, query.length()) > MAX_QUERY_LENGTH
                || query.chars().anyMatch(Character::isISOControl)) {
            throw ApiException.validation("검색어는 1~" + MAX_QUERY_LENGTH + "자로 입력해주세요.");
        }
        List<TmdbContent> found = cache.get(query.toLowerCase(Locale.ROOT), ignored -> List.copyOf(tmdb.search(query)));
        return new ContentSearchResponse(query, found.stream().limit(MAX_RESULTS).map(PopularResponse.Item::from).toList());
    }

    void clearCache() {
        cache.invalidateAll();
    }
}
