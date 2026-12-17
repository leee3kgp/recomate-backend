# 추천 옵션·검색 마무리 (OTT, 콘텐츠 종류, 작품 검색)

추천 화면에 있던 옵션 중 서버에 반영되지 않던 항목을 연결하고, 상단 검색을 구현합니다. 전체 스키마는 [OpenAPI](openapi.yaml)를 따릅니다.

## 변경 사항

| 항목 | 내용 |
| --- | --- |
| 구독 OTT | `POST /api/sessions`·`POST /api/guest/recommendations`에 선택 필드 `otts`(`NETFLIX`, `TVING`, `COUPANG_PLAY`, `DISNEY_PLUS`, `WAVVE`, `WATCHA`, `LAFTEL`)를 추가했습니다. 고르면 TMDB discover에 `with_watch_providers`·`watch_region=KR`·`with_watch_monetization_types=flatrate`를 붙여 한국에서 구독으로 볼 수 있는 작품만 후보로 씁니다. 세션에 함께 저장합니다. |
| OTT 제공처 번호 | 서비스마다 번호가 여러 개(광고형 요금제 등)이고 바뀔 수 있어 고정하지 않고, TMDB `/watch/providers/{movie|tv}?watch_region=KR` 목록의 이름으로 찾습니다. 목록은 매체별로 인스턴스 메모리에 보관하므로 인스턴스마다 처음 한 번만 TMDB를 더 호출합니다. TMDB가 그 매체에 싣지 않은 OTT(예: 쿠팡플레이 영화)는 해당 매체 후보가 없습니다. |
| OTT 투표 수 기준 | 국내 OTT 작품은 TMDB 투표 수가 적어 OTT 조건이 있을 때만 `vote_count.gte`를 200에서 30으로 낮춥니다. |
| 콘텐츠 종류 선호 | 참여자별 선택 필드 `likeMediaTypes`·`dislikeMediaTypes`(`movie`/`tv`)를 추가했습니다. 점수에 `10 × (종류 선호 평균 − 0.5)`(−5~+5점)를 더하고, 모든 참여자가 안 끌린다고 고른 종류는 TMDB에 요청하지 않습니다. 아무도 고르지 않으면 점수와 조회는 기존과 같습니다. |
| 이미 본 작품 빼기 | 서버 변경 없음. 추천은 원래대로 마이 페이지 설정(`excludeWatched`)을 따르고, 프론트 1단계 스위치가 이 설정을 읽고 바꿉니다. |
| 작품 검색 | `GET /api/contents/search?query=`(로그인 필요). TMDB `/search/multi`에서 영화·TV만 최대 20개를 인기 목록과 같은 항목 모양으로 돌려줍니다. 검색어는 1~50자이며 결과는 30분간 인스턴스 메모리에 보관합니다. |
| 저장 데이터 | 세션 항목에 `otts`, 참여자에 `likeMediaTypes`·`dislikeMediaTypes`가 생깁니다. 고르지 않으면 저장하지 않아 기존 항목과 모양이 같습니다. |

## 배포

- 이미지: 백엔드 Lambda 이미지를 새로 빌드해 배포합니다([컨테이너 배포](container-deployment.md)).
- `infra/user-api.yaml`: `/api/contents/search` 리소스와 GET(Cognito Authorizer)·OPTIONS(인증 없음)를 추가하고 배포 스냅샷을 `ApiDeploymentContentSearchV1`로 교체했습니다. Lambda 호출 권한은 기존 `/api/contents/*` 범위를 그대로 씁니다. 변경 계획에서 교체되는 리소스가 없는지 확인한 뒤 적용합니다.
- 프론트: 백엔드 배포 후 프론트 main을 [프론트엔드 배포](frontend-deployment.md) 순서로 재배포합니다. 새 페이지 `search.html`이 생깁니다.
