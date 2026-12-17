# 컨테이너 구성과 AWS 배포

검증한 백엔드 이미지를 ECR에 올려 기존 API Gateway REST API → Lambda 구조로 배포하는 기준입니다. 자동 AWS 배포 파이프라인은 포함하지 않습니다.

로컬 준비와 실행 명령은 [개발 환경](development.md)을 참고합니다.

## 추천 옵션·작품 검색 배포 (2026-12-17)

[#51](https://github.com/leee3kgp/recomate-backend/pull/51)의 추천 OTT·콘텐츠 종류 필터와 작품 검색 `GET /api/contents/search`(GET은 Cognito Authorizer, OPTIONS는 인증 없음)를 반영하고 새 배포 스냅샷 `ApiDeploymentContentSearchV1`을 dev Stage에 적용했습니다. 현재 dev 배포 ID는 `nh34jc`입니다. Lambda 호출 권한은 기존 `/api/contents/*` 범위를 사용합니다. 실행 역할·테이블·환경 변수·Cognito·CORS·TMDB 토큰(`UsePreviousValue`)·Stage 호출 제한은 변경하지 않았습니다. 변경 내용은 [추천 옵션·검색 마무리](final-fixes.md)를 따릅니다.

현재 이미지는 main `afad7d7`(PR #51 병합) 기준 `src-40c196631ec53e9c`, digest `sha256:db8b12db3ef6f38245a7832ba324d5cfc52f18e92f02735fc5b5e0d0496e6ac3`(ECR 게시 2026-12-17 19:49 KST)입니다. CodeBuild `d10af22c-e073-47c3-9ab1-a510ea04967d`의 빌드·읽기 전용 컨테이너 검사가 통과했습니다. 배포 전 Gradle 테스트 300개 실패 0개(DynamoDB Local 23개는 로컬 미실행, CI에서 실행), cfn-lint 1.58.0 오류·경고 0개를 확인했습니다. 변경 계획 `options-search-src-40c196631ec53e9c`에서 교체되는 리소스가 없음을 확인한 뒤 적용했고 스택 UPDATE_COMPLETE·Lambda Active/Successful(2026-12-17 19:50 KST 갱신)입니다. 추가는 검색 리소스·GET·OPTIONS와 새 배포 스냅샷이고, 이전 스냅샷 `ApiDeploymentContentDetailV1`은 대체되어 삭제됐습니다. 기존 메서드는 Lambda ARN 참조로 변경 후보에 표시됐지만 실제 변경은 없었습니다.

배포 후 [배포 환경 자동 점검](live-check.md) 131개를 모두 통과했습니다. 점검 스크립트에 없는 새 기능은 실제 호출로 확인했습니다: 검색 경로 토큰 없는 GET 401·사전 요청 200, `otts: ["NETFLIX"]`와 참여자 종류 선호(영화 안 끌림·TV 선호)를 넣은 비회원 추천 200(TOP 3 모두 TV), 잘못된 OTT 값 400. 임시 사용자 토큰으로는 검색 `매트릭스` 200(8개, 영화·TV만, 인기 목록과 같은 항목 모양, 프론트 Origin 허용, `Cache-Control: max-age=300, private`), 빈 검색어·51자·검색어 없음 400, `otts`·종류 선호를 넣은 세션 생성 201과 세션 항목의 `otts` 저장(중복 제거)·참여자 종류 선호 저장, 그 세션의 TOP 3 생성(모두 TV), 잘못된 OTT·같은 종류 선호와 비선호 동시 지정 400을 확인했습니다. `otts`는 명세대로 세션 상세 응답에 포함되지 않아 세션 테이블 항목에서 확인했습니다. 임시 사용자와 세션은 앱 탈퇴로 정리했습니다. ECR 기본 스캔은 HIGH 85·MEDIUM 124·LOW 24·UNDEFINED 3개를 보고했으며 HIGH는 모두 기반 Ubuntu 패키지(`krb5`, `expat`, `openssl`, `perl`, `pcre2`, `sqlite3`, `glibc` 등)입니다. `Dockerfile`과 빌드 설정은 이전 배포와 같고, 이전 이미지의 HIGH 14개는 2026-11-23 스캔 결과라 그 사이 공개된 CVE가 반영된 차이입니다. 기반 이미지 갱신은 별도로 진행합니다. 이전 이미지 `sha256:c1e0939d…`는 ECR 보관 규칙 범위 안에 있어 되돌릴 수 있습니다.

## 인기 목록 종류·정렬 필터 배포 (2026-11-23)

이 절은 당시 기록입니다. 현재 이미지는 위 2026-12-17 기록을 따릅니다.

[#43](https://github.com/leee3kgp/recomate-backend/pull/43)의 인기 목록 `type`·`sort` 필터를 반영한 이미지로 Lambda가 업데이트되었습니다. 이 절은 2026-12-17에 AWS에서 조회한 사실로 보충한 기록입니다.

현재 이미지는 `src-7b8dcfd4f928907d`, digest `sha256:c1e0939d6138c16fa8eca34f7dde8f9afd56804eb2980062386eedd331064bf0`(ECR 게시 2026-11-23 02:23 KST)이며, Lambda는 2026-11-23 02:25 KST에 갱신되어 Active/Successful입니다. 배포 후 [배포 환경 자동 점검](live-check.md) 127개를 모두 통과했습니다([#44](https://github.com/leee3kgp/recomate-backend/pull/44)). main 기준 Gradle 테스트는 283개 실패 0개(DynamoDB Local 23개는 로컬 미실행, CI에서 실행)입니다.

## 작품 상세 국가 정보 배포 (2026-11-19)

이 절은 당시 기록입니다. 현재 이미지는 위 2026-12-17 기록을 따릅니다.

[#40](https://github.com/leee3kgp/recomate-backend/issues/40)의 작품 상세 응답 `countries`(원산지 국가 코드, 없으면 제작 국가)를 반영한 이미지로 Lambda만 업데이트했습니다. 경로·권한·테이블·환경 변수·Cognito·CORS·TMDB 토큰(`UsePreviousValue`)·Stage 배포는 변경하지 않아 dev 배포 ID는 `jgo2is` 그대로입니다.

현재 이미지는 `feature/content-detail-country` 작업 트리 기준 `src-63f20b6cb42b8c57`, digest `sha256:f4783233c30f4c38a546571e54ef5a83a788bf3b4f0e348cd61084d67fed653e`입니다. CodeBuild `c8d8f3a2-a279-4728-a117-e479e79f4939`의 빌드·테스트·읽기 전용 컨테이너 검사가 통과했습니다. 배포 전 Gradle 테스트 269개 실패 0개(DynamoDB Local 23개는 로컬 미실행, CI에서 실행), OpenAPI 3.1 검증을 확인했습니다. 변경 계획 `content-country-src-63f20b6cb42b8c57`은 교체·추가·삭제 없이 Lambda 이미지만 바꿨고(기존 메서드는 Lambda ARN 참조로 변경 후보에 표시됐지만 실제 변경 없음), 스택 UPDATE_COMPLETE·Lambda Active/Successful입니다. 배포 후 [배포 환경 자동 점검](live-check.md) 121개를 모두 통과했습니다.

## 작품 상세 API 배포 (2026-11-17)

[#38](https://github.com/leee3kgp/recomate-backend/issues/38)의 `GET /api/contents/{mediaType}/{tmdbId}`(GET은 Cognito Authorizer, OPTIONS는 인증 없음)를 반영하고 새 배포 스냅샷 `ApiDeploymentContentDetailV1`을 dev Stage에 적용했습니다. 현재 dev 배포 ID는 `jgo2is`입니다. Lambda 호출 권한은 `/api/contents/*` 경로로 제한해 추가했습니다. 실행 역할·테이블·환경 변수·Cognito·CORS·TMDB 토큰(`UsePreviousValue`)·Stage 호출 제한은 변경하지 않았습니다. 본 작품 여부는 기존 본 작품 테이블 `Query` 권한으로 조회하고, 작품 정보 캐시 보관 시간은 기본값 30분을 사용합니다.

현재 이미지는 `feature/content-detail` 작업 트리 기준 `src-737368404129a649`, digest `sha256:c5501e52ea1b3ffae57b10e526778ad7b2b0d21fbc7212e0641fe4c3102ac8a5`입니다. CodeBuild `0b4ba3cd-52ed-48c9-998c-aa4abd0b24fc`의 빌드·테스트·읽기 전용 컨테이너 검사(새 경로 미인증 401·사전 요청 200 포함)가 통과했습니다. 배포 전 Gradle 테스트 269개 실패 0개(DynamoDB Local 23개는 로컬 미실행, CI에서 실행), cfn-lint 1.58.0 템플릿 4개 오류·경고 0개, 선택한 Guard 규칙 6개 통과, OpenAPI 3.1 검증을 확인했습니다. 변경 계획 `content-detail-src-737368404129a649`에서 교체되는 리소스가 없음을 확인한 뒤 적용했고 스택 UPDATE_COMPLETE·Lambda Active/Successful입니다. 이전 배포 스냅샷 `ApiDeploymentWatchedV1`은 새 스냅샷으로 대체되어 삭제됐고, 기존 메서드는 Lambda ARN 참조로 변경 후보에 표시됐지만 실제 변경은 없었습니다. 배포 후 [배포 환경 자동 점검](live-check.md) 121개를 모두 통과했습니다.

## 본 작품 API 배포 (2026-11-16)

[#36](https://github.com/leee3kgp/recomate-backend/issues/36)의 본 작품 테이블 `recomate-user-api-dev-watched`(키 `userId`+`contentKey`, 로컬 인덱스 `userId-watchedAt-index`, 사용량 기반 요금, 삭제 보호·PITR 켜짐, 스택 삭제 시 보존)와 `/api/users/me/watched`·`/api/users/me/watched/{mediaType}/{tmdbId}`·`/api/users/me/settings` 경로(Cognito Authorizer, OPTIONS는 인증 없음)를 반영하고 새 배포 스냅샷 `ApiDeploymentWatchedV1`을 dev Stage에 적용했습니다. 현재 dev 배포 ID는 `rl5w5l`입니다. 실행 역할에는 본 작품 테이블과 그 인덱스의 `Query`·`PutItem`·`DeleteItem`·`BatchWriteItem`만 추가했고, Lambda 환경 변수에 `WATCHED_TABLE`을 추가했습니다. Lambda 호출 권한은 기존 `/api/users/me*` 범위를 사용합니다. 사용자·세션 테이블, Cognito, CORS, TMDB 토큰(`UsePreviousValue`), Stage 호출 제한은 변경하지 않았습니다.

현재 이미지는 `feature/watched-api` 작업 트리 기준 `src-2bfaea9733bddde6`, digest `sha256:4baf40919f0941da03a3fb672b6a3c1d55b0c2012a1630f4bf20ca0073b632fa`입니다. CodeBuild `71543bb2-ba66-4762-842e-1638861d0986`의 빌드·테스트·읽기 전용 컨테이너 검사(새 경로 미인증 401·사전 요청 200 포함)가 통과했습니다. 배포 전 DynamoDB Local을 포함한 테스트 253개, cfn-lint 1.58.0 오류·경고 0개, 선택한 Guard 규칙 6개 통과, OpenAPI 3.1 검증, IAM Policy Autopilot 0.3.0 권한 대조를 확인했습니다. 변경 계획 `watched-api-src-2bfaea9733bddde6`에서 교체되는 리소스가 없음을 확인한 뒤 적용했고 스택 UPDATE_COMPLETE·Lambda Active/Successful입니다. 기존 메서드 22개는 Lambda ARN 참조로 변경 후보에 표시됐지만 실제 변경은 없었습니다.

배포 후 [배포 환경 자동 점검](live-check.md) 113개를 모두 통과했습니다. "이미 봤어요"한 작품의 본 작품 자동 저장, 새 추천에서 본 작품 제외, TMDB 정보 저장·없는 작품 404, 삭제, 설정 변경, 탈퇴 후 본 작품 삭제를 실제 호출로 확인했고 임시 사용자 2명은 정리했습니다. ECR 기본 스캔은 기반 Ubuntu 패키지(`glibc`, `pcre2`, `apt`, `perl`)에서 HIGH 14·MEDIUM 16·LOW 8개를 보고했습니다. 이전 배포 대비 늘어난 HIGH 3개는 기반 이미지의 `glibc`이며 앱 의존성과 무관합니다. 기반 이미지 갱신은 별도로 진행합니다. 이전 이미지 `sha256:86f06cfc…`는 ECR 보관 규칙 범위 안에 있어 되돌릴 수 있습니다.

## 인기 목록 API 배포 (2026-11-11)

이 절은 당시 기록입니다. 현재 이미지는 위 본 작품 API 배포 결과를 따릅니다.

[#24](https://github.com/leee3kgp/recomate-backend/issues/24)의 `GET /api/popular`(GET은 Cognito Authorizer, OPTIONS는 인증 없음)를 반영하고 새 배포 스냅샷 `ApiDeploymentPopularV1`을 dev Stage에 적용했습니다. 현재 dev 배포 ID는 `jbi0uq`입니다. Lambda 호출 권한은 `/api/popular` 경로로 제한해 추가했고, Stage 호출 제한·실행 역할·테이블·Cognito·CORS·TMDB 토큰은 변경하지 않았습니다. 인기 목록 캐시 보관 시간은 기본값 10분을 사용합니다.

현재 이미지는 main `3e38914`(PR #27 병합) 기준 `src-c070eca4df3c0eb5`, digest `sha256:86f06cfcc33aa0b92f905ba24e17ac784bcd233b5b364971b3f8cebc18a08f08`입니다. CodeBuild `52fed167-3f91-4153-9c03-73b8addeb34f`의 빌드·테스트·읽기 전용 컨테이너 검사(인기 목록 미인증 401·사전 요청 200 포함)가 통과했습니다. cfn-lint 오류·경고 0개와 선택한 Guard 규칙 위반 0개를 확인했습니다. 변경 계획 `popular-api-v1`에서 교체되는 리소스가 없음을 확인한 뒤 적용했고 스택 UPDATE_COMPLETE·Lambda Active/Successful입니다. 기존 메서드 22개는 Lambda ARN 참조로 변경 후보에 표시됐지만 실제 변경은 없었습니다.

배포 후 실제 호출로 토큰 없는 GET 401, 사전 요청 200, 임시 사용자 토큰으로 `?genre=ACTION&country=KR`·필터 없음 200(각 20개, 영화·TV 혼합), 잘못된 장르·국가 400을 확인했습니다. 같은 조합의 두 번째 요청은 3.52초에서 0.21초로 줄어 캐시 적중을 확인했고 임시 사용자는 삭제했습니다. [배포 환경 자동 점검](live-check.md) 75개도 모두 통과했고, 인기 목록 항목을 추가한 81개 점검도 통과했습니다. ECR 기본 스캔은 기반 Ubuntu 패키지(`pcre2`, `apt`, `perl`)에서 HIGH 11·MEDIUM 4개를 보고했습니다. 이전 배포 대비 늘어난 HIGH 1개는 기반 이미지의 `perl`이며 앱 의존성과 무관합니다. 기반 이미지 갱신은 별도로 진행합니다.

## 비회원 추천 API 배포 (2026-11-07)

이 절은 당시 기록입니다. 현재 이미지는 위 본 작품 API 배포 결과를 따릅니다.

[#26](https://github.com/leee3kgp/recomate-backend/issues/26)의 `POST /api/guest/recommendations`(POST·OPTIONS 인증 없음)와 공개 `GET /api/genres`를 반영하고 새 배포 스냅샷 `ApiDeploymentGuestRecommendationsV1`을 dev Stage에 적용했습니다. 당시 dev 배포 ID는 `nozpie`입니다. 비회원 POST에만 Stage 호출 제한 초당 2회·순간 5회를 두고 나머지 경로는 초당 5회·순간 10회를 유지합니다. Lambda 호출 권한은 `/api/guest/recommendations` 경로로 제한해 추가했고, 실행 역할·테이블·Cognito·CORS·TMDB 토큰은 변경하지 않았습니다.

당시 이미지는 `src-80fb45f0f51c12b9`, digest `sha256:40b1da042f5ee4ba584fc85b32e454bf82031db4fa9d94d64ab6f302862e5ac9`입니다. CodeBuild `7873fe2f-36f4-4402-a9a9-9730ea8d68c6`의 빌드·테스트·읽기 전용 컨테이너 검사(공개 장르 200, 비회원 입력 검증 400 포함)가 통과했습니다. 변경 계획 `guest-src-80fb45f0f51c12b9`에서 교체되는 리소스가 없음을 확인한 뒤 적용했고 스택 UPDATE_COMPLETE·Lambda Active/Successful입니다. 기존 메서드 18개는 Lambda ARN 참조로 변경 후보에 표시됐지만 이전과 같이 실제 변경은 없었습니다.

배포 후 [배포 환경 자동 점검](live-check.md) 75개를 모두 통과했습니다(실제 TMDB 비회원 추천·제외 포함). 비회원 경로에 동시 요청 30개를 보내 429가 반환되는 것도 확인했습니다. ECR 기본 스캔은 기반 Ubuntu 패키지(`pcre2`, `apt`)에서 HIGH 10·MEDIUM 4개를 보고했습니다. 기반 이미지 digest는 이전 배포와 같으며 이후 공개된 CVE가 반영된 결과라, 기반 이미지 갱신은 별도로 진행합니다.

## 프론트 배포 주소 CORS 추가 (2026-11-03)

[#20](https://github.com/leee3kgp/recomate-backend/issues/20)의 프론트 배포 주소 `https://d15wymuj9qezfe.cloudfront.net`을 `AllowedOrigin`에 추가했습니다. 현재 값은 `http://localhost:5173,http://127.0.0.1:5173,https://d15wymuj9qezfe.cloudfront.net`입니다. 변경 계획 `cors-frontend-cloudfront`은 이전 템플릿·이미지를 유지하고 Lambda 환경 변수만 변경했으며, 사용자 승인으로 적용해 스택 UPDATE_COMPLETE·Lambda Active/Successful입니다. 검증 결과는 [프론트엔드 배포](frontend-deployment.md)를 따릅니다.

## "이미 봤어요" 제외 API 배포 (2026-11-03)

이 절은 당시 기록입니다. 현재 이미지는 위 본 작품 API 배포 결과를 따릅니다.

[#18](https://github.com/leee3kgp/recomate-backend/issues/18)의 `POST /api/sessions/{sessionId}/exclusions`와 OPTIONS를 추가하고 새 배포 스냅샷 `ApiDeploymentSessionExclusionsV1`을 dev Stage에 반영했습니다. 현재 dev 배포 ID는 `m0s661`입니다. Lambda 호출 권한은 기존 `/api/sessions/*` 범위, 실행 역할은 기존 세션 테이블 `UpdateItem`을 사용해 IAM·테이블·Cognito·CORS·TMDB 토큰은 변경하지 않았습니다.

현재 이미지는 `src-a46b4b3fc58f8d58`, digest `sha256:886555ae9295ca32ec2d74e8eb807bc1204d08667637597cf66793906606b30d`입니다. 처음 두 번의 CodeBuild는 Docker Hub의 `429 Too Many Requests`로 기본 이미지를 받지 못해 실패했고, 아래 [배포 이미지 준비](#배포-이미지-준비)의 `BASE_REGISTRY` 설정을 추가한 뒤 CodeBuild `cd53d13b-b94e-4d2c-a369-c23fca5545e2`의 빌드·테스트·컨테이너 검사(제외 경로 포함)와 ECR 기본 스캔(발견 항목 0개)을 확인했습니다. 변경 계획 `exclusions-src-a46b4b3fc58f8d58`을 검토 후 사용자 승인으로 적용했고 스택 UPDATE_COMPLETE·Lambda Active/Successful입니다. 기존 메서드 18개는 Lambda ARN 참조로 변경 후보에 표시됐지만 ARN이 유지되어 실제 변경은 없었습니다.

실제 dev API에서 임시 Cognito 사용자로 추천 생성, 제외·재요청, 세션 상세 반영, 400·404·401·CORS, 후보 20개 소진 후 빈 결과, 재생성 409, 앱 탈퇴로 세션·Cognito 사용자 삭제까지 23개 항목을 통과했습니다. 전체 12개 경로의 미인증 401과 사전 요청 200도 확인했습니다. 탈퇴 상태 표시는 기존 정책대로 48시간 TTL로 남습니다. 이전 이미지 `sha256:5e8575ea…`는 ECR 보관 규칙 범위 안에 있어 되돌릴 수 있습니다.

## 일치율·오류 응답 배포 (2026-11-01)

이 절은 당시 기록입니다. 현재 이미지는 위 제외 API 배포 결과를 따릅니다.

`matchRate` 계산 변경, GatewayResponse 4종의 스택 관리, 여러 `AllowedOrigin`, ECR 보관 규칙을 반영했습니다. 테이블·키·Cognito·TMDB 토큰은 변경하지 않았습니다.

같은 날 `matchRate` 분모를 `min(고른 장르 수, 작품 장르 수)`로 다시 변경하고(`src-4b49820c8818dfdd`), 추천 점수의 장르 일치도에 고른 장르 충족률을 반영해 Lambda 이미지만 교체했습니다. 현재 이미지는 `src-9372226e3a7f4f50`, digest `sha256:5e8575ea148752a88d465271f36bb1efd69ca5b35e4b33902a2f5992c727a3ba`입니다. CodeBuild `a442136e-0fd3-484f-b4f5-e92a5a15e3ad`의 빌드·컨테이너 검사와 ECR 기본 스캔(발견 항목 0개)을 확인했습니다. 변경 계획 `scorer-src-9372226e3a7f4f50`을 검토 후 사용자 승인으로 적용했고 스택 UPDATE_COMPLETE·Lambda Active/Successful입니다. 현재 dev 배포 ID는 `jn1oxi`로 유지됩니다.

프론트 빌드와 실제 API로 장르가 같은 경우(일치율 1, 1), 다른 경우, 한 명이 많이 고른 경우, TV 매핑이 없는 장르 조합, 6명이 모두 다른 경우와 3인 추천을 실행해 응답을 직접 계산한 값과 비교했고, 3인 추천의 일치율(0.67, 0.5, 0.61)이 결과 그래프와 일치함을 확인했습니다. 후보는 영화·TV 인기순 첫 페이지이고 TOP 3는 작품별 점수로만 고르므로, 6명의 장르가 모두 다르면 일부 참여자의 일치율이 0일 수 있습니다. 검증 세션은 삭제했습니다.

앞선 배포의 이미지는 `src-d4e2baf18d7739c6`, digest `sha256:21bb2519ff70c775ccd6f76fc283fa06b59ab8f1bd2af046ec8f9c61cb5022df`입니다. CodeBuild `d70662be-4362-4ce7-a508-11c9c331239b`의 빌드·컨테이너 검사와 ECR 기본 스캔(발견 항목 0개)을 확인했습니다. 변경 계획 검토 후 사용자 승인으로 적용했고 두 스택 UPDATE_COMPLETE·Lambda Active/Successful입니다.

다른 주소의 401 응답 CORS, 등록되지 않은 주소의 사전 요청 403, 사용자·장르·세션 회귀를 실제 호출로 확인했습니다. 429 응답은 재현하지 않았습니다.

## 세션 삭제·추천 경로 배포 (2026-10-30)

이 절은 당시 기록입니다. 현재 이미지는 위 배포 결과를 따릅니다.

기존 스택에 `DELETE /api/sessions/{sessionId}`, `POST /api/sessions/{sessionId}/recommendations`와 추천 경로 OPTIONS를 추가하고 `ApiDeploymentSessionCommandsV1` 스냅샷을 dev Stage에 반영했습니다. 실행 역할에는 공유 세션 테이블의 `dynamodb:DeleteItem`만 추가했습니다. 테이블·키·Cognito 리소스는 변경하지 않았습니다.

현재 이미지는 `src-964fa901ac5ec4fc`, digest `sha256:19aafdda8b82be3b26d66d5bc2f6dfc9190957797b5a982fd6de59e23cc09053`입니다. CodeBuild `2516803b-e2c4-41ee-a80a-fec9debf37f9`의 linux/amd64 빌드·컨테이너 검사와 ECR 기본 스캔(발견 항목 0개), 로컬 테스트 177개 및 실제 AWS 검증 146개를 확인했습니다. 변경 계획 `recommendation-link-964fa901ac5ec4fc`를 검토 후 사용자 승인으로 적용했고 스택 UPDATE_COMPLETE·Lambda Active/Successful입니다. 현재 dev 배포 ID는 `zbut4a`이며 범위와 호출 기준은 [세션 조회·삭제 API](session-query-api.md)를 따릅니다.

Lambda의 `TMDB_ACCESS_TOKEN`은 저장소에 넣지 않고 `TmdbAccessToken` NoEcho 파라미터로 전달합니다. 스택을 다시 배포할 때는 이 파라미터에 `UsePreviousValue=true`를 지정해야 토큰이 비워지지 않습니다.

## 세션 조회 API 배포 (2026-10-30)

이 절은 조회 API 배포 당시 기록입니다. 현재 이미지는 위 삭제·추천 경로 배포 결과를 따릅니다.

기존 스택에 `GET /api/sessions`, `GET /api/sessions/{sessionId}`와 상세 OPTIONS를 추가하고 `ApiDeploymentSessionReadV1` 스냅샷을 dev Stage에 반영했습니다. 실행 역할에는 세션의 `userId-createdAt-index` ARN에 대한 Query만 추가했습니다. 테이블·키·Cognito 리소스와 기존 생성·장르·탈퇴 경로를 유지합니다.

현재 이미지는 `src-411753bd3e0c758b`, digest `sha256:edada919ec19abd83cc9fcb5b563df70a6d7ea8708d4e32af6c203cacda4aa64`입니다. CodeBuild `89d8cbd2-90f7-45f6-83b8-3af786223a92`의 linux/amd64 빌드·컨테이너 검사와 ECR 기본 스캔(발견 항목 0개), 로컬 테스트 149개 및 실제 AWS 검증 117개를 확인했습니다. 변경 계획 검증 후 사용자 승인으로 적용했고 스택 UPDATE_COMPLETE·Lambda Active/Successful입니다. 현재 dev 배포 ID는 `tt875t`이며 범위·호환성·FE 호출 기준은 [세션 조회 API](session-query-api.md)를 따릅니다.

## 장르 목록 API 배포 (2026-10-29)

이 절은 장르 배포 당시 기록입니다. 현재 이미지는 위 세션 조회 배포 결과를 따릅니다.

장르 목록 `GET /api/genres`와 사전 요청 `OPTIONS /api/genres`를 기존 Lambda에 연결하도록 `infra/user-api.yaml`을 확장했습니다. GET에는 기존 Cognito Authorizer를 적용하고 OPTIONS는 인증 없이 전달합니다. 사용자·세션 경로와 공유 RecommendationSession 테이블 설정을 유지하며 별도 Lambda·장르 테이블·데이터 권한을 추가하지 않습니다.

새 `ApiDeploymentGenreCatalogV1` 스냅샷을 기존 사용자·세션 메서드와 새 장르 메서드 모두가 준비된 뒤 생성하고 dev Stage에 적용했습니다. 당시 배포 ID는 `uky3vl`입니다. 아래 #6 이미지·실제 호출 결과는 이전 배포 기록이며 장르 기능을 포함하지 않습니다.

main의 CI 수정도 반영했습니다. GitHub Actions는 `runtime-ci` target으로 Lambda Adapter 다운로드 없이 컨테이너를 검사하고, Compose 및 Lambda 배포는 Adapter가 포함된 `runtime` target을 사용합니다. 두 target은 같은 애플리케이션과 공통 런타임 기반을 사용합니다.

당시 배포 이미지는 `src-d955fea7152f7939`, digest `sha256:f691338b35827ab3579f8317749a8a39342f9e60a5427e38f4d7e7994725911d`입니다. CodeBuild `39fd4fbf-42ff-4714-a49e-799b45012dfe`의 Docker 빌드·컨테이너 검사가 성공했고 ECR basic scan 발견 항목은 0개였습니다. 변경 계획의 서비스 사전 검증 오류 0개를 확인한 뒤 승인받아 적용했으며, 실제 장르·사용자·세션 검증 77개 항목도 통과했습니다. 세부 범위와 재현 기준은 [장르 API 문서](genre-api.md)를 따릅니다.

## #6 실제 세션 연결 배포 (2026-10-28)

공유 BE2 테이블을 `infra/sessions.yaml`의 `recomate-sessions-dev` 스택으로 생성하고, 사용자 API 스택의 `ExistingSessionsTableName=RecommendationSession`에 연결했습니다. 상세 키·삭제 보장·IAM 범위와 검증 기록은 [세션 연결 문서](session-integration.md)를 따릅니다. 이전 validation-sessions 테이블은 PreserveLegacyValidationTable=true로 유지해 기존 데이터와 스택 소유권을 보존합니다.

POST /api/sessions와 OPTIONS를 기존 Lambda에 연결하고, 새 Deployment 스냅샷으로 dev Stage에 반영했습니다. IAM Policy Autopilot을 다시 실행해 ACTIVE 조건 트랜잭션과 Scan 삭제 권한을 실제 테이블에 한정해 적용했습니다. 두 스택 적용이 완료됐고 로컬 테스트 110개, 실제 AWS 검증 항목 66개를 통과했습니다. API·공유 테이블은 개발 연동에 사용하도록 유지하며 테스트 사용자·세션은 정리했습니다.

#6 당시 이미지 태그는 `src-f603fb4e2abe4ed6`, digest는 `sha256:6393e97c1e98590ae957dbd741fc679e633291caccbf92b096b58d948f04d6f1`입니다. CodeBuild 실행 `70379989-06c3-4836-a9a9-f4c3b31d5dc8`의 Docker 빌드·읽기 전용 컨테이너 인증/CORS 검사와 ECR basic scan(COMPLETE, 발견 항목 0개)을 확인했습니다. 이 배포 검증은 2026-10-28 기록이며 위 장르 추가 배포와 구분합니다.

## 공통 실행 기준

실제 값은 [Dockerfile](../Dockerfile)과 [Compose](../compose.yaml)에서 관리합니다.

| 항목 | 설정 |
| --- | --- |
| 빌드·실행 Java | 21 |
| 기반 이미지 | JDK·JRE·Lambda Web Adapter의 digest 고정 |
| 배포 아키텍처 | `linux/amd64` / Lambda `x86_64` |
| HTTP 포트 | 8080 |
| 파일 쓰기 | 루트는 읽기 전용, 임시 파일은 `/tmp` |
| 실행 사용자 | 비관리자 UID 10001 |
| Lambda 연결 | AWS Lambda Web Adapter 1.1.0 |
| 개발용 Lambda 메모리 | 3008 MiB; 첫 요청 지연을 줄이기 위한 CPU 할당 |

ARM 기반 Mac에서는 amd64 에뮬레이션으로 빌드가 느릴 수 있습니다. 기반 이미지의 보안 패치는 digest 갱신과 재검증으로 반영합니다.

일반 테스트는 개인 AWS 로그인 없이 통과하도록 유지합니다. 컨테이너 시작 확인은 TCP 연결 검사이므로 DB·JWT·업무 API의 정상 동작까지 보장하지 않습니다.

## Docker가 없는 배포 담당 PC에서 준비

현재 PC에는 Docker가 없어 AWS CodeBuild에서 기존 Dockerfile을 빌드하는 구성을 추가했습니다. 일반 개발자의 Docker 실행 구성과 별개이며, CodeBuild 실행·ECR/S3 저장·KMS 로그 암호화 비용이 발생할 수 있습니다. 새 리소스는 모두 ap-southeast-2에 둡니다.

| 파일 | 목적 |
| --- | --- |
| `infra/build.yaml` | 비공개 소스 ZIP 버킷, 최근 이미지 5개를 보관하는 immutable ECR 저장소, CodeBuild 역할·프로젝트, 암호화된 빌드 로그 |
| `infra/user-api.yaml` | 사용자 테이블, 이전 검증용 테이블 보존, 공유 BE2 테이블 연결, 실행 역할, Lambda, 기존 API Gateway의 사용자·장르·세션·추천 경로와 개발 Stage |
| `infra/sessions.yaml` | PR #9의 sessionId 기본 키·사용자별 GSI를 사용하는 공유 RecommendationSession 테이블 |
| `infra/frontend.yaml` | 프론트 정적 파일용 비공개 S3·CloudFront와 지정 커밋 배포 CodeBuild. 절차는 [프론트엔드 배포](frontend-deployment.md) |
| `buildspec.yml` | Docker 이미지 빌드, 읽기 전용 컨테이너의 401·CORS 확인, 성공한 이미지만 ECR push |
| `scripts/package-source.py` | 환경 설정·자격 증명을 제외한 소스 ZIP과 내용 해시 생성 |
| `scripts/generate-runtime-policy.ps1` | Java SDK 호출을 Autopilot으로 분석하여 IAM 정책 초안 생성. 업로드·적용하지 않음 |
| `infra/validation-tools.json` | 프로젝트 내부 검증 도구의 버전과 공식 다운로드 체크섬 |

배포 담당자는 먼저 `python scripts/package-source.py`로 `.gradle/deployment/source.zip`과 manifest를 만듭니다. ZIP은 명시한 빌드 파일과 Java 소스만 포함하며 로컬 설정, `.env`, `.aws`, `.git`, 기존 빌드 결과는 포함하지 않습니다. 같은 소스는 줄바꿈·파일 시각 차이와 무관하게 같은 ZIP 내용 해시를 만듭니다.

검증 순서는 로컬 cfn-lint, cfn-guard 규칙 검사, CloudFormation 서비스 검사입니다. 2026-10-27에 두 템플릿의 cfn-lint 오류·경고 0개, 선택한 공식 Guard 규칙 위반 0개, 변경 계획의 서비스 검사를 확인한 뒤 개발용 배포를 완료했습니다. 적용한 공식 규칙의 버전·목록은 `infra/validation-tools.json`에 고정했습니다. DynamoDB는 기본 AWS-owned key 암호화를 사용하므로 명시적 KMS 테이블 키를 강제하는 규칙은 이 선택에 적용하지 않았습니다.

기존 Cognito User Pool·앱 클라이언트·Authorizer·jwt-test Stage는 재생성하지 않습니다. 사용자 API 5개에는 기존 Authorizer를 적용하고 OPTIONS만 인증 없이 Lambda로 전달합니다. Gateway가 Lambda보다 먼저 돌려주는 오류도 브라우저가 읽을 수 있도록 UNAUTHORIZED·ACCESS_DENIED·DEFAULT_4XX·DEFAULT_5XX GatewayResponse를 `infra/user-api.yaml`에서 관리합니다. 401 상태 코드·JSON은 보존하고, 429·504 등은 공통 오류 형식으로 반환합니다. 응답 헤더는 주소 하나만 지정할 수 있고 본문에 사용자 정보가 없으며 인증은 헤더로만 하므로 `Access-Control-Allow-Origin: *`을 사용합니다. 실제 요청의 허용 주소는 사전 요청에서 Spring이 `AllowedOrigin`으로 검사합니다.

이전 배포는 독립된 validation-sessions 테이블로 탈퇴를 검증했습니다. 이번 변경은 PR #9의 공유 sessionId 테이블과 ACTIVE 조건 트랜잭션을 대상으로 하며, 공유 테이블 생성과 애플리케이션 변경을 함께 검증해야 합니다.

CodeBuild를 시작할 때는 소스 ZIP의 S3 위치·버전을 고정하고, manifest의 SOURCE_SHA256과 `src-<해시 앞 16자리>` IMAGE_TAG를 전달합니다. 빌드 역할은 앱 데이터에 접근하지 않습니다. 실행 역할의 앱 권한은 Java 소스 분석 결과를 실제 테이블·User Pool ARN으로 좁혀 `RuntimeDataPolicy`로 관리합니다. 배포에는 push 결과의 정확한 이미지 digest를 사용합니다.

이전 2026-10-27 배포는 `recomate-build-dev`, `recomate-user-api-dev` 스택과 이미지 태그 `src-23a029271064a66b`, digest `sha256:cd52eefa7db6921b272ca0215d864dd5d7a1f0e51fc94346f9392a549bbde734`을 사용했습니다. 당시 실제 API 통합 검증 53개와 이미지 basic scan 완료(발견 항목 0개)를 확인했습니다. 1536 MiB에서 첫 요청이 26.3초로 관측되어 3008 MiB로 조정했고, 업데이트 후 첫 사전 요청 7.4초·연속 요청 0.65초를 관측했습니다. 이번 배포도 3008 MiB를 유지하며 위 공유 테이블 스택을 추가했습니다. 메모리 증가는 CPU 할당과 실행 시간당 비용에 영향을 주며 상시 실행 용량은 예약하지 않습니다. 운영 부하 검증은 별도 확인 대상입니다.

현재 프로젝트에는 지속 보관용 CloudTrail trail이 없습니다. CloudTrail 이벤트 기록의 보존 범위와 장기 감사 로그는 별도로 검토해야 하며, 이 작업에서 감사 설정을 자동 변경하지 않습니다.

## 배포 이미지 준비

```text
docker buildx build --platform linux/amd64 --provenance=false --sbom=false --load --tag recomate-backend:local .
docker compose up --no-build -d
docker compose ps
```

기본 이미지는 digest로 고정하고, 받는 위치는 `BASE_REGISTRY` 빌드 인자로 정합니다. 로컬·Compose·GitHub Actions는 기본값 `docker.io/library`(Docker Hub)를 그대로 사용합니다. CodeBuild는 공용 IP의 익명 Docker Hub 요청이 `429 Too Many Requests`로 거절된 사례(2026-11-03)가 있어 `buildspec.yml`에서 `public.ecr.aws/docker/library`(AWS가 운영하는 Docker 공식 이미지 미러)를 지정합니다. digest가 같으므로 받는 이미지 내용은 동일합니다. 기본 이미지 digest를 갱신할 때는 새 digest가 미러에도 있는지 확인한 뒤 AWS 빌드를 실행합니다.

```text
curl -s https://public.ecr.aws/token/   # 익명 토큰 발급 후
curl -I -H "Authorization: Bearer <token>" https://public.ecr.aws/v2/docker/library/eclipse-temurin/manifests/sha256:<digest>   # 200이면 사용 가능
```

Lambda 배포용 이미지는 단일 아키텍처로 만들고 provenance/SBOM attestation을 끕니다. 테스트한 최종 이미지를 다시 빌드하지 않고 그대로 push한 뒤, 최종 ECR digest로 배포 버전을 고정합니다.

## AWS 배포 순서

로컬에서 이미지를 직접 빌드할 때는 Docker가 필요하고, 위 CodeBuild 경로를 쓰면 담당 PC의 Docker는 필요하지 않습니다. AWS 작업에는 프로젝트 접근 권한이 필요하며, CLI를 사용할 때는 AWS CLI를 준비합니다. 모든 Regional 리소스는 `ap-southeast-2`에 둡니다.

1. 프로젝트 플랜과 ECR·Lambda 사용 가능 상태를 확인합니다.
2. 같은 리전의 private ECR 저장소를 준비합니다. 소스 내용 해시 기반 태그와 태그 덮어쓰기 방지 정책을 사용합니다.
3. 본인 AWS 자격 증명으로 ECR에 로그인하고 검증한 이미지를 push합니다.
4. `repository-uri@sha256:...` 형식으로 Lambda 이미지를 지정합니다.
5. x86_64 아키텍처와 실행 역할을 설정하고, 실제 시작 시간·부하에 맞춰 메모리와 타임아웃을 조정합니다.
6. 실행 역할에는 로그 및 구현된 API가 사용하는 DynamoDB·Cognito 작업만 허용합니다.
7. API Gateway의 실제 서비스 경로에 Lambda proxy 통합과 기존 Cognito Authorizer를 적용합니다.
8. Stage를 배포하고 아래 통합 검증을 수행합니다.

프론트를 배포할 때는 `AllowedOrigin`에 프론트 주소를 쉼표로 추가합니다. 개발 주소를 지우면 로컬 화면이 차단됩니다. ECR은 최근 이미지 5개만 보관하므로 배포 중인 이미지가 밀려나기 전에 새 이미지를 배포합니다.

이 프로젝트의 로컬 AWS CLI 작업에는 `--profile recomate --region ap-southeast-2`를 명시합니다. `infra/user-api.yaml`에 한글 오류 문구가 있어 Windows에서 템플릿을 파일로 전달할 때는 `AWS_CLI_FILE_ENCODING=UTF-8`을 설정합니다. 개인 프로필·액세스 키를 이미지나 Lambda에 복사하지 않습니다. Lambda는 실행 역할과 런타임 리전을 사용합니다.

## 배포 검증

- 테스트 통과, 읽기 전용 컨테이너 기동, ECR·Lambda 이미지 digest 일치.
- cold start·연속 호출의 시작 시간, 메모리, 타임아웃과 외부 API 연결.
- 실제 API 경로와 `/api` 접두사 전달.
- 정상 ID Token 및 누락·위조·만료 토큰의 인증 결과.
- 프론트 Origin의 CORS, 공통 오류 응답, 실제 데이터 저장·삭제와 실행 권한.
- 실제 API 흐름은 배포 후 [배포 환경 자동 점검](live-check.md)의 `scripts/live-check.py`로 다시 확인합니다.

기존 `/jwt-test/auth-test` MOCK 테스트와 실제 서비스 API 검증은 별개입니다. [컨테이너 CI](../.github/workflows/container-check.yml)는 빌드·테스트·일반 컨테이너 기동을 검사하며, Lambda 이벤트 변환과 FE 통합 테스트는 실제 개발용 배포에서 추가로 확인해야 합니다.

## 공식 참고 자료

- [AWS Lambda Web Adapter](https://github.com/aws/aws-lambda-web-adapter)
- [Lambda 컨테이너 이미지](https://docs.aws.amazon.com/lambda/latest/dg/images-create.html)
- [Docker Compose 빌드 설정](https://docs.docker.com/reference/compose-file/build/)
