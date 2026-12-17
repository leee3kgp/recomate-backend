package com.recomate.session.dto;

import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.List;

/**
 * likeMediaTypes·dislikeMediaTypes: 보고 싶은/안 끌리는 콘텐츠 종류("movie" | "tv"). 생략할 수 있고,
 * 같은 종류를 양쪽에 함께 넣을 수 없다.
 */
public record ParticipantRequest(
        @NotNull Integer index,
        String name,
        @NotEmpty List<String> genres,
        @Size(max = 2) List<String> likeMediaTypes,
        @Size(max = 2) List<String> dislikeMediaTypes) {

    public ParticipantRequest(Integer index, String name, List<String> genres) {
        this(index, name, genres, null, null);
    }
}
