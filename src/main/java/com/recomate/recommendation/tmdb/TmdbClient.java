package com.recomate.recommendation.tmdb;

import com.recomate.genre.Genre;
import com.recomate.recommendation.ContentType;
import com.recomate.recommendation.Ott;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface TmdbClient {
    /** 주어진 내부 장르에 해당하는 인기순 후보 콘텐츠를 조회한다. */
    List<TmdbContent> discover(ContentType type, Collection<Genre> genres);

    /**
     * discover와 같지만 otts 중 하나에서 한국 구독(flatrate)으로 볼 수 있는 작품만 조회한다. otts가 있을 때만 호출되며,
     * 고른 OTT가 이 매체를 제공하지 않으면 비어 있다. 기존 테스트 대역은 이 메서드 없이도 컴파일된다.
     */
    default List<TmdbContent> discover(ContentType type, Collection<Genre> genres, Collection<Ott> otts) {
        throw new UnsupportedOperationException("OTT discovery is not supported by this client");
    }

    /** 제목으로 영화·TV를 검색한다(인물·성인 콘텐츠 제외, TMDB 관련도 순). */
    default List<TmdbContent> search(String query) {
        throw new UnsupportedOperationException("Search is not supported by this client");
    }

    /**
     * 장르·국가 필터가 있는 콘텐츠를 sort 기준으로 조회한다. genre, country가 null이면 그 필터는 적용하지 않는다.
     * country는 ISO 3166-1 alpha-2 대문자 코드다. 기존 구현과 테스트 대역은 이 메서드 없이도 컴파일되도록
     * 기본 구현은 지원하지 않음을 알린다.
     */
    default List<TmdbContent> discoverPopular(ContentType type, Genre genre, String country, DiscoverSort sort) {
        throw new UnsupportedOperationException("Popular discovery is not supported by this client");
    }

    /** 콘텐츠 한 편을 조회한다. TMDB에 없거나 성인 콘텐츠면 비어 있다. */
    default Optional<TmdbContent> details(ContentType type, long id) {
        throw new UnsupportedOperationException("Detail lookup is not supported by this client");
    }

    /** 작품 상세 화면용 정보(줄거리·출연진·한국 OTT 포함)를 한 번에 조회한다. TMDB에 없거나 성인 콘텐츠면 비어 있다. */
    default Optional<TmdbContentDetail> contentDetail(ContentType type, long id) {
        throw new UnsupportedOperationException("Content detail lookup is not supported by this client");
    }
}