package com.recomate.content;

import com.recomate.popular.PopularResponse;
import java.util.List;

/** 검색 결과. query는 앞뒤 공백을 지우고 연속 공백을 하나로 줄인 실제 검색어이며, items는 인기 목록과 같은 모양이다. */
public record ContentSearchResponse(String query, List<PopularResponse.Item> items) {}
