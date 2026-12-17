package com.recomate.session.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.List;

/** otts: 구독 중인 OTT 코드(Ott). 생략하거나 비우면 OTT 조건 없이 추천한다. */
public record CreateSessionRequest(
        @NotNull @Min(2) @Max(6) Integer participantCount,
        @NotNull @Size(min = 2, max = 6) @Valid List<@NotNull ParticipantRequest> participants,
        @Size(max = 7) List<String> otts) {

    public CreateSessionRequest(Integer participantCount, List<ParticipantRequest> participants) {
        this(participantCount, participants, null);
    }
}
