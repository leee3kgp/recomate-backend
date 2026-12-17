package com.recomate.recommendation;

import java.util.Arrays;
import java.util.List;
import java.util.Locale;

/**
 * 추천 1단계에서 고르는 국내 구독 OTT. TMDB 제공처 번호는 서비스마다 여러 개(광고형 요금제 등)이고 바뀔 수 있어
 * 코드에 고정하지 않고, TMDB 한국 제공처 목록의 이름에 keyword가 들어 있으면 같은 서비스로 본다.
 */
public enum Ott {
    NETFLIX("netflix", "넷플릭스"),
    TVING("tving", "티빙"),
    COUPANG_PLAY("coupang", "쿠팡"),
    DISNEY_PLUS("disney", "디즈니"),
    WAVVE("wavve", "웨이브"),
    WATCHA("watcha", "왓챠"),
    LAFTEL("laftel", "라프텔");

    private final List<String> keywords;

    Ott(String... keywords) {
        this.keywords = List.of(keywords);
    }

    public boolean matches(String providerName) {
        if (providerName == null) return false;
        String name = providerName.toLowerCase(Locale.ROOT);
        return keywords.stream().anyMatch(name::contains);
    }

    public static boolean isValidCode(String code) {
        return code != null && Arrays.stream(values()).anyMatch(ott -> ott.name().equals(code));
    }
}
