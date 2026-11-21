# MOIT Server

**MOIT — MEMORY를 잇다.** 특정 장소에 추억을 묻어두면, 친구가 그 장소에 가까이 갈수록 추억이 단계적으로 드러나는 위치 기반 타임캡슐 서비스의 백엔드입니다.

- 400m 안: "근처에 추억 N건" (흐린 안개 원만 표시)
- 200m 안: 정확한 위치 공개
- 100m 안: 열기 (잠금이 있으면 질문이나 비밀번호)

## 기술 스택

| 영역 | 사용 |
|---|---|
| 언어·프레임워크 | Java 21, Spring Boot 4.2 (Web MVC, Data JPA, Security, Validation) |
| 인증 | 아이디·비밀번호 + JWT(HS256, 30일), Spring Security OAuth2 Resource Server |
| DB | PostgreSQL 17, Flyway 마이그레이션 |
| 미디어 | Cloudflare R2 (S3 호환, AWS SDK v2). 서버를 거치지 않고 서명 URL로 직접 업로드·열람 |
| API 문서 | springdoc (Swagger UI) |
| 배포 | Railway (Dockerfile) |

## 로컬 실행

필요한 것: JDK 21, Docker 호환 런타임(Docker Desktop 또는 OrbStack)

```bash
cp .env.example .env          # 값 채우기 (아래 환경 변수 표)
./gradlew bootRun             # compose.yaml의 Postgres가 자동으로 같이 켜짐
```

- 서버: http://localhost:8080
- Swagger UI: http://localhost:8080/swagger-ui.html (오른쪽 위 **Authorize**에 로그인 응답의 `accessToken`을 넣으면 인증 API도 호출 가능)
- 헬스체크: http://localhost:8080/actuator/health
- 테스트: `./gradlew test` (Docker가 켜져 있어야 함)

로컬 DB 접속 정보는 `compose.yaml`이 자동으로 넣어주므로 `.env`의 `SPRING_DATASOURCE_*`는 비워도 됩니다.

## 환경 변수

비밀값은 **`.env`(커밋되지 않음) 또는 배포 환경 변수에만** 넣습니다. `application.yml`에는 자리(`${...}`)만 있습니다.

| 변수 | 필수 | 설명 |
|---|---|---|
| `JWT_SECRET` | O | 32자 이상 랜덤 문자열. `openssl rand -base64 48`. 없으면 서버가 켜지지 않음 |
| `SPRING_DATASOURCE_URL` | 배포 시 O | `jdbc:postgresql://host:port/db` 형식 |
| `SPRING_DATASOURCE_USERNAME` / `SPRING_DATASOURCE_PASSWORD` | 배포 시 O | DB 계정 |
| `CORS_ALLOWED_ORIGINS` | O | 프론트 주소, 콤마로 구분. 예: `https://moit.vercel.app,http://localhost:5173` |
| `R2_ACCOUNT_ID` | 업로드 시 O | Cloudflare 계정 ID |
| `R2_ACCESS_KEY_ID` / `R2_SECRET_ACCESS_KEY` | 업로드 시 O | R2 API 토큰 (Object Read & Write, 해당 버킷만) |
| `R2_BUCKET` | 업로드 시 O | 비공개 버킷 이름 |
| `VAPID_PUBLIC_KEY` / `VAPID_PRIVATE_KEY` | 웹 푸시 시 O | `npx web-push generate-vapid-keys`로 만듦. 없으면 푸시만 꺼짐 |
| `VAPID_SUBJECT` | — | 푸시 서비스에 알리는 연락처 (기본: 프론트 주소) |
| `PORT` | — | 서버 포트 (기본 8080, Railway가 자동 지정) |

카카오 키는 서버에 필요 없습니다. 지도와 장소 검색은 프론트가 카카오 JavaScript 키로 처리하고, 서버는 좌표와 카카오 장소 id만 받습니다.

## API

Base URL `/api` · JSON · 시간은 ISO 8601(UTC) · 거리는 m
인증: `Authorization: Bearer {accessToken}` (가입·로그인·잠금 질문 목록 제외)

| 메서드 · 경로 | 하는 일 |
|---|---|
| `POST /auth/signup` · `POST /auth/login` | 가입·로그인, 토큰 발급 |
| `POST /auth/refresh` | 로그인 유지: 지금 토큰을 새 30일 토큰으로 교체 |
| `GET /me` | 내 정보 + 통계 (묻은 수, 연 수, 내 캡슐을 연 친구 수, 팔로워·팔로잉 수, 새 팔로워 수) |
| `PATCH /me` | 닉네임·프로필 사진·소개 글 바꾸기 (`profileImageKey`, `removeProfileImage`, `bio`: 80자, 빈 문자열이면 지움, 줄바꿈은 공백) |
| `GET /me/capsules` | 내가 묻은 캡슐 (최신순) |
| `GET /me/opened` | 내가 연 추억 (최근에 연 순) |
| `GET /users/search?loginId=` | 아이디로 사용자 찾기 + 팔로우 상태 |
| `POST /follows/{userId}` · `DELETE /follows/{userId}` | 팔로우 · 취소 |
| `GET /follows/followers` | 나를 팔로우한 사람 (최근 순). `iFollow=false`면 맞팔로우 대상, `isNew`·`newCount`로 새 팔로워 표시 |
| `GET /follows/following` | 내가 팔로우한 사람 (최근 순). `followsMe=false`면 맞팔 대기, `pendingCount` |
| `DELETE /follows/followers/{userId}` | 나를 팔로우한 사람 지우기 (상대에게 안 알림, 차단 아님) |
| `GET /users/{loginId}/profile` | 프로필: 팔로워·팔로잉 수, 관계, 함께 아는 친구 수·미리보기 3명. 추억 수(`buriedCount`)는 내 프로필에서만 (남이면 null) |
| `GET /users/{loginId}/mutual-friends` | 함께 아는 친구 전체 (닉네임 순) |
| `POST /follows/followers/seen` | 팔로워 목록을 확인함 → 새 팔로워 수가 0이 됨 |
| `GET /friends` | 서로 팔로우한 친구 |
| `GET·POST /friend-groups` · `PUT·DELETE /friend-groups/{id}` | 자주 쓰는 친구 묶음 (최대 20개, 친구만) |
| `GET /lock-questions` | 잠금 질문 목록 |
| `POST /uploads/presign` | 미디어 업로드용 서명 URL (10분). `purpose: PROFILE`이면 프로필 사진 1장 |
| `POST /capsules` | 캡슐 묻기 (현재 위치 / 좌표 지정 / 카카오 장소, 현재 위치 500m 안) |
| `GET /capsules/nearby?lat&lng&accuracy` | 주변 캡슐, 단계별 (FOG / REVEALED / OPENABLE / OPENED / MINE) |
| `GET /capsules/known` | 지도용: 내가 묻은 것 + 내가 연 것, 거리 무관 |
| `GET /capsules/watch?lat&lng` | 안드로이드 지오펜스용 (안 연 친구 캡슐, 10km 안 최대 100개) |
| `POST /capsules/{id}/open` | 거리·잠금 확인 후 열기 |
| `GET /capsules/{id}` | 내가 묻었거나 이미 연 캡슐 다시 보기 |
| `PATCH /capsules/{id}` | 묻은 뒤 24시간 안에만: 글·장소명·공개 범위 고치기 |
| `GET /push/config` · `POST /push/subscriptions` · `POST /push/unsubscribe` | 웹 푸시 구독 (누가 나를 팔로우함, 친구가 내 추억을 엶) |
| `GET·PATCH /me/notification-settings` | 알림 종류별 켜기/끄기 `{follow, opened}` (계정 단위, 기본 켜짐). PATCH는 바꿀 칸만 |

요청·응답 예시는 Swagger UI에서 확인하세요.

### 에러 형식

```json
{ "code": "WRONG_ANSWER", "message": "답이 맞지 않아요", "data": { "remainingAttempts": 3 } }
```

| HTTP | code | 상황 |
|---|---|---|
| 400 | `VALIDATION_FAILED` | 형식·개수·길이 위반 (`data.field`에 문제 칸) |
| 400 | `WRONG_ANSWER` | 잠금 답 틀림, `data.remainingAttempts` |
| 401 | `UNAUTHORIZED` | 토큰 없음·만료, 로그인 실패 |
| 403 | `FORBIDDEN` | 볼 수 없는 캡슐, 친구가 아닌 사람을 공개 대상으로 지정 |
| 404 | `NOT_FOUND` | 없는 캡슐·사용자 |
| 409 | `DUPLICATE_LOGIN_ID` | 이미 있는 아이디 |
| 422 | `TOO_FAR` | 열기 거리 밖, 또는 묻을 위치가 현재 위치에서 500m 밖. `data.distance` |
| 423 | `LOCKED_OUT` | 5번 틀려 30분 대기 중, `data.retryAfterSec` |
| 423 | `NOT_YET` | 시간 잠금 전, `data.openAt` |

## 주요 규칙

- **거리 판정은 서버가 기준**입니다. 열기는 `100m + min(accuracy, 30m)` 안이어야 하고, `nearby`의 OPENABLE도 같은 기준입니다.
- **FOG 단계에는 정확한 좌표와 묻은 사람을 내려주지 않습니다.** 안개 원 중심은 캡슐에서 50~150m 떨어진 임의 지점이고, 묻을 때 한 번만 정해 고정합니다.
- **열람은 사람마다 따로**입니다. 한 사람이 열어도 다른 친구에게는 여전히 잠긴 상태로 보입니다. 한 번 연 추억은 친구 관계가 끊겨도 계속 볼 수 있습니다.
- **잠금 답**은 정리(날짜 6자리, 선택지, PIN 4자리, 직접 쓴 질문은 공백·대소문자 무시) 후 BCrypt로 저장합니다. 형식이 맞는데 틀리면 기회를 하나 쓰고, 5번 틀리면 30분 대기합니다.
- **수정**은 묻은 뒤 24시간 안에 글·장소명·공개 범위만 됩니다. 위치·미디어·잠금은 바꿀 수 없습니다.
- **웹 푸시**는 누가 나를 팔로우함, 친구가 내 추억을 엶 두 가지입니다. 구독 주소는 알려진 푸시 서비스만 받습니다. 받는 사람이 그 종류를 꺼 두면 보내지 않습니다.
- **추억이 있다는 사실은 근처에서 갑자기 발견돼야 합니다.** 그래서 묻었다는 알림을 보내지 않고, 다른 사람 프로필의 추억 개수(`buriedCount`)도 주지 않습니다 (null, 내 프로필에서만 숫자).
- **시간 잠금(`openAt`)** 추억은 그 시각 전까지 묻은 사람 말고는 주변 추억·가장 가까운 거리·지오펜스 어디에도 나오지 않습니다. 시각이 지나면 저절로 나타나고, 따로 알림은 없습니다. 묻은 사람에게는 `/me/capsules`, `/capsules/known`(MINE), `/capsules/{id}`에 `openAt`이 들어갑니다 (없으면 칸이 빠짐).
- **팔로우 알림**은 새로 팔로우했을 때 한 번만 갑니다 (두 번 눌러도 한 번). 이미 상대가 나를 팔로우 중이면 "친구가 됐어요"로 갑니다.
- **미디어**: 사진 5장(10MB), 동영상 1개(2분, 200MB), 음성 1개(2분, 20MB). 서명 URL에 Content-Type과 크기가 묶여 있어 다른 파일로 바꿔 올릴 수 없고, 캡슐을 만들 때 실제로 업로드됐는지 확인합니다.

## 패키지 구조

```
com.moit.server
├─ common/   config(Security, CORS, R2, OpenAPI), security(JWT), error, geo(거리 계산)
├─ auth/     가입·로그인
├─ user/     내 정보, 알림 설정(notification)
├─ profile/  다른 사람 프로필, 함께 아는 친구
├─ follow/   팔로우·친구·사용자 검색
├─ friendgroup/ 자주 쓰는 친구 묶음
├─ push/     웹 푸시 구독·발송
├─ lock/     잠금 질문, 답 정리
├─ media/    R2 서명 URL, 미디어 정책
└─ capsule/  묻기, 주변 조회(단계 판정), 열기, 목록
```

DB 스키마는 `src/main/resources/db/migration`(Flyway)에서만 바꿉니다. JPA는 `ddl-auto: validate`입니다.

## Railway 배포

1. Railway 프로젝트에 **PostgreSQL**을 추가합니다.
2. 같은 프로젝트에 이 GitHub 레포로 서비스를 만듭니다. 루트의 `Dockerfile`로 빌드됩니다.
3. 서비스 **Variables**에 위 환경 변수를 넣습니다. DB는 Railway Postgres 값을 참조합니다.
   ```
   SPRING_DATASOURCE_URL=jdbc:postgresql://${{Postgres.PGHOST}}:${{Postgres.PGPORT}}/${{Postgres.PGDATABASE}}
   SPRING_DATASOURCE_USERNAME=${{Postgres.PGUSER}}
   SPRING_DATASOURCE_PASSWORD=${{Postgres.PGPASSWORD}}
   ```
   Railway가 주는 `DATABASE_URL`(`postgresql://...`)은 JDBC 형식이 아니라 그대로 쓸 수 없습니다.
4. **Settings → Networking**에서 도메인을 생성하고, **Healthcheck Path**를 `/actuator/health`로 설정합니다.
5. 첫 배포 때 Flyway가 테이블과 기본 잠금 질문을 자동으로 만듭니다.
6. 프론트 도메인이 정해지면 `CORS_ALLOWED_ORIGINS`와 R2 버킷 CORS에 추가합니다.
