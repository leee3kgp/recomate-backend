package com.recomate.session.domain;

import java.util.ArrayList;
import java.util.List;
import software.amazon.awssdk.enhanced.dynamodb.mapper.annotations.DynamoDbBean;

/** 세션 참여자 (오프라인 경험형: 계정 연동 없이 index + 장르만 저장). */
@DynamoDbBean
public class Participant {
    private Integer index;
    private String name;
    private List<String> genres = new ArrayList<>();
    // 콘텐츠 종류 선호("movie" | "tv"). 고르지 않았으면 null이라 기존 항목과 모양이 같다.
    private List<String> likeMediaTypes;
    private List<String> dislikeMediaTypes;

    public Participant() {}

    public Participant(Integer index, List<String> genres) {
        this(index, null, genres);
    }

    public Participant(Integer index, String name, List<String> genres) {
        this.index = index;
        this.name = name;
        this.genres = genres;
    }

    public Integer getIndex() { return index; }
    public void setIndex(Integer index) { this.index = index; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public List<String> getGenres() { return genres; }
    public void setGenres(List<String> genres) { this.genres = genres; }
    public List<String> getLikeMediaTypes() { return likeMediaTypes; }
    public void setLikeMediaTypes(List<String> likeMediaTypes) { this.likeMediaTypes = likeMediaTypes; }
    public List<String> getDislikeMediaTypes() { return dislikeMediaTypes; }
    public void setDislikeMediaTypes(List<String> dislikeMediaTypes) { this.dislikeMediaTypes = dislikeMediaTypes; }
}
