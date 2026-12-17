package com.recomate.session.service;

import com.recomate.common.ApiException;
import com.recomate.common.InvalidRequestException;
import com.recomate.genre.Genre;
import com.recomate.recommendation.ContentType;
import com.recomate.recommendation.Ott;
import com.recomate.session.domain.Participant;
import com.recomate.session.domain.RecommendationSession;
import com.recomate.session.dto.CreateSessionRequest;
import com.recomate.session.dto.ParticipantRequest;
import com.recomate.session.repository.SessionRepository;
import com.recomate.user.UserInput;
import com.recomate.user.UserService;
import java.time.Clock;
import java.time.Instant;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeFormatterBuilder;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;

@Service
public class SessionService {
    // Fixed millisecond precision keeps new GSI string keys in chronological order and matches the JS date format.
    private static final DateTimeFormatter CREATED_AT = new DateTimeFormatterBuilder().appendInstant(3).toFormatter();
    private final SessionRepository repository;
    private final UserService users;
    private final Clock clock;

    public SessionService(SessionRepository repository, UserService users, Clock clock) {
        this.repository = repository;
        this.users = users;
        this.clock = clock;
    }

    public RecommendationSession createSession(String userId, CreateSessionRequest request) {
        var participants = participants(request);
        // Initialize the profile first; the repository atomically rechecks ACTIVE when writing.
        users.profile(userId);
        var session = new RecommendationSession();
        session.setSessionId(UUID.randomUUID().toString());
        session.setUserId(userId);
        session.setParticipantCount(request.participantCount());
        session.setParticipants(participants);
        session.setOtts(otts(request));
        session.setRecommendations(new ArrayList<>());
        session.setCreatedAt(CREATED_AT.format(Instant.now(clock)));
        repository.save(session);
        return session;
    }

    public void deleteSession(String userId, String rawId) {
        if (!repository.deleteOwned(userId, SessionIds.parse(rawId))) throw ApiException.notFound();
    }

    /** Validated participants in index order with duplicate genres removed; shared with guest recommendations. */
    static ArrayList<Participant> participants(CreateSessionRequest request) {
        validate(request);
        return request.participants().stream().sorted(Comparator.comparing(ParticipantRequest::index))
                .map(p -> {
                    var participant = new Participant(p.index(), UserInput.participantName(p.name()),
                            p.genres().stream().distinct().toList());
                    participant.setLikeMediaTypes(mediaTypes(p.likeMediaTypes()));
                    participant.setDislikeMediaTypes(mediaTypes(p.dislikeMediaTypes()));
                    return participant;
                })
                .collect(Collectors.toCollection(ArrayList::new));
    }

    /** Validated OTT codes without duplicates in Ott order, or null when none were chosen; shared with guests. */
    static List<String> otts(CreateSessionRequest request) {
        if (request.otts() == null || request.otts().isEmpty()) return null;
        return Arrays.stream(Ott.values()).map(Ott::name).filter(request.otts()::contains).toList();
    }

    /** "movie" | "tv" without duplicates, or null when nothing was chosen (keeps stored items unchanged). */
    private static List<String> mediaTypes(List<String> raw) {
        if (raw == null || raw.isEmpty()) return null;
        return raw.stream().distinct().sorted().toList();
    }

    private static void validate(CreateSessionRequest request) {
        if (request == null || request.participantCount() == null || request.participantCount() < 2
                || request.participantCount() > 6 || request.participants() == null) {
            throw new InvalidRequestException("참여 인원은 2~6명이어야 합니다.");
        }
        int count = request.participantCount();
        if (request.participants().size() != count) {
            throw new InvalidRequestException("participantCount와 participants 개수가 일치하지 않습니다.");
        }
        Set<Integer> indexes = new HashSet<>();
        for (ParticipantRequest participant : request.participants()) {
            if (participant == null || participant.index() == null || participant.index() < 1
                    || participant.index() > count || !indexes.add(participant.index())) {
                throw new InvalidRequestException("참여자 index는 1부터 participantCount까지 중복 없이 지정해야 합니다.");
            }
            if (participant.genres() == null || participant.genres().isEmpty()
                    || participant.genres().stream().anyMatch(code -> !Genre.isValidCode(code))) {
                throw new InvalidRequestException("참여자별로 유효한 장르를 한 개 이상 선택해주세요.");
            }
            if (!validMediaTypes(participant.likeMediaTypes()) || !validMediaTypes(participant.dislikeMediaTypes())) {
                throw new InvalidRequestException("콘텐츠 종류는 movie 또는 tv만 선택할 수 있습니다.");
            }
            if (participant.likeMediaTypes() != null && participant.dislikeMediaTypes() != null
                    && participant.likeMediaTypes().stream().anyMatch(participant.dislikeMediaTypes()::contains)) {
                throw new InvalidRequestException("같은 콘텐츠 종류를 보고 싶은 종류와 안 끌리는 종류에 함께 넣을 수 없습니다.");
            }
        }
        if (request.otts() != null && request.otts().stream().anyMatch(code -> !Ott.isValidCode(code))) {
            throw new InvalidRequestException("OTT 코드를 확인해주세요.");
        }
    }

    private static boolean validMediaTypes(List<String> values) {
        return values == null || values.stream().allMatch(value -> ContentType.fromValue(value) != null);
    }
}
