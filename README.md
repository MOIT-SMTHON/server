# MOIT · Server

> **MOIT — MEMORY를 잇다**
> 장소에 추억을 묻어 두면, 친구가 그곳에 가까워질수록 추억이 단계적으로 드러나는 **위치 기반 타임캡슐** 서비스의 백엔드입니다.

> [!NOTE]
> 2026년 11월 SMTHON 해커톤 결과물입니다. 해커톤이 끝나 배포 환경은 모두 내렸고, [로컬에서 실행](#실행)할 수 있습니다. 서비스 소개와 화면은 [MOIT-SMTHON](https://github.com/MOIT-SMTHON)에 있습니다.

| 저장소 | 역할 | 스택 |
|---|---|---|
| **server** (여기) | Spring Boot API, 거리 단계 판정, 잠금, 미디어 서명 URL | Java 21 · Spring Boot 4.2 · PostgreSQL 17 |
| [web](https://github.com/MOIT-SMTHON/web) | PWA, 카카오맵 지도 화면 (iPhone·Android 공용 화면) | React 19 · Vite 8 · TypeScript |
| [app](https://github.com/MOIT-SMTHON/app) | 안드로이드 앱 (웹뷰 + 백그라운드 지오펜스 알림) | React Native · Expo |

## 하는 일

웹·앱이 보낸 위치로 **거리 단계를 판정**하고, 공개 범위와 잠금을 확인하고, 미디어 업로드용 **서명 URL**을 발급합니다.

| 친구와 캡슐 사이 거리 | 보이는 것 |
|---|---|
| 400m 밖 | 아무것도 보이지 않음 |
| 200 ~ 400m | 흐린 안개 원. "이 근처 어딘가에 있다"는 것만 표시 |
| 100 ~ 200m | 정확한 위치 공개 (아직 열 수 없음) |
| 100m 안 | 열기. 잠금이 있으면 질문이나 PIN |

- 추억은 사진·영상·음성·글로 만들고, **서로 팔로우한 친구**나 **지정한 사람**에게만 공개합니다.
- 열람은 사람마다 따로 기록됩니다. 한 사람이 열어도 다른 친구에게는 여전히 잠겨 있습니다.
- 추억이 있다는 사실은 근처에 가서야 알게 됩니다. 묻었다는 알림을 보내지 않고, 다른 사람의 추억 개수도 보여 주지 않습니다.

### 시스템 구성

```mermaid
flowchart LR
    subgraph Client
        A["Android 앱<br/>(Expo, WebView)"]
        W["Web PWA<br/>(React, 카카오맵)"]
    end
    A -- "위치·방향 전달" --> W
    A -- "GET /capsules/watch<br/>지오펜스 목록" --> S
    W -- "REST API (JWT)" --> S["Spring Boot<br/>(Railway)"]
    S --> DB[("PostgreSQL<br/>Flyway")]
    S -- "서명 URL 발급" --> W
    W -- "미디어 직접 업로드·열람" --> R2[("Cloudflare R2")]
```

- 미디어는 서버를 거치지 않고, 서버가 발급한 **서명 URL로 R2에 직접 업로드·열람**합니다.
- 안드로이드 앱은 같은 웹을 웹뷰로 띄우고, 웹이 할 수 없는 **고정밀 위치·나침반·백그라운드 지오펜스**만 네이티브로 처리합니다.

## 기술적으로 고민한 부분

### 1. 거리 판정은 서버가 기준
클라이언트는 현재 좌표와 GPS 정확도만 보내고, 거리와 단계는 서버가 계산해 내려줍니다. 프론트를 조작해도 단계를 건너뛸 수 없습니다.
거리는 구면 거리 공식인 **하버사인**으로 계산하며, 같은 식을 Java(`GeoUtils`)와 SQL(`CapsuleQueryRepository`)에서 씁니다.
→ [`StageResolver`](src/main/java/com/moit/server/capsule/StageResolver.java)

### 2. GPS 오차 보정, 단 상한 있음
열기 판정 거리는 `100m + min(accuracy, 30m)`입니다. 실제로 도착한 사람이 GPS 튐 때문에 못 여는 일을 막되, accuracy를 부풀려 멀리서 여는 건 최대 130m로 묶었습니다. 지도에 "열 수 있음"을 표시하는 조회 API와 실제 열기 API가 **같은 함수**를 써서 화면과 결과가 어긋나지 않습니다.

### 3. 안개 단계에서 정확한 위치 숨기기
안개 원의 중심은 캡슐에서 **임의 방향으로 50~150m 떨어진 점**이고 반지름은 200m라서, 캡슐은 항상 원 안에 있지만 중심으로 위치를 알 수는 없습니다.
- 중심은 **묻을 때 한 번만 정해 DB에 고정**합니다. 조회할 때마다 새로 뽑으면 여러 번 조회한 결과를 평균 내서 실제 위치를 추정할 수 있기 때문입니다.
- 안개 단계 응답에는 실제 좌표·장소명·작성자를 **아예 넣지 않습니다.** 화면에서 숨기는 게 아니라 서버가 보내지 않습니다.

### 4. 인덱스를 타는 반경 검색
① 위경도 **사각형 범위**로 후보를 거르고(`(lat, lng)` 인덱스 사용, 경도 폭은 cos(위도)로 보정), ② 남은 후보만 하버사인으로 정확히 계산해 원 안의 것을 가까운 순으로 자릅니다. 친구 관계 같은 **공개 범위 조건도 같은 쿼리**에서 처리해, 볼 수 없는 데이터는 처음부터 가져오지 않습니다.

### 5. 위치 조작에 대한 다층 방어
GPS 좌표는 클라이언트 값이라 서버만으로 완벽히 검증할 수 없습니다. 그래서 조작하더라도 얻는 게 적도록 막았습니다.
- 친구·지정 대상에게만 조회됨
- 질문 또는 PIN 잠금 (BCrypt 저장, **5번 틀리면 30분 대기**)
- 시간 잠금 전에는 목록에서 아예 제외
- 묻기도 현재 위치 500m 안에서만 가능

### 6. 미디어 업로드 검증
서명 URL에 Content-Type과 크기를 묶어 다른 파일로 바꿔 올릴 수 없게 했고, 캡슐을 만들 때 R2에 실제로 올라갔는지 확인한 뒤 **요청 값이 아니라 R2에 있는 값**으로 저장합니다.

## 기술 스택

| 영역 | 사용 |
|---|---|
| 언어·프레임워크 | Java 21, Spring Boot 4.2 (Web MVC, Data JPA, Security, Validation) |
| 인증 | 아이디·비밀번호 + JWT (HS256, 30일), Spring Security OAuth2 Resource Server |
| DB | PostgreSQL 17, Flyway 마이그레이션 (`ddl-auto: validate`) |
| 미디어 | Cloudflare R2 (S3 호환, AWS SDK v2), 서명 URL |
| 알림 | Web Push (VAPID) |
| API 문서 | springdoc (Swagger UI) |
| 배포 | Docker, Railway |

## 폴더 구조

```
com.moit.server
├─ common/      config(Security, CORS, R2, OpenAPI), security(JWT), error, geo(거리 계산)
├─ auth/        가입·로그인
├─ user/        내 정보, 알림 설정
├─ profile/     다른 사람 프로필, 함께 아는 친구
├─ follow/      팔로우·친구·사용자 검색
├─ friendgroup/ 자주 쓰는 친구 묶음
├─ push/        웹 푸시 구독·발송
├─ lock/        잠금 질문, 답 정리
├─ media/       R2 서명 URL, 미디어 정책
└─ capsule/     묻기, 주변 조회(단계 판정), 열기, 목록
```

## 실행

필요한 것: JDK 21, Docker 호환 런타임 (Docker Desktop 또는 OrbStack)

```bash
cp .env.example .env    # JWT_SECRET 등 값 채우기 (아래 환경 변수 표)
./gradlew bootRun       # compose.yaml의 Postgres가 자동으로 함께 켜짐
./gradlew test          # 단계 판정·거리 계산·답 정리 등 단위 테스트 (Docker 필요)
```

- 서버: http://localhost:8080
- Swagger UI: http://localhost:8080/swagger-ui.html (로그인 응답의 `accessToken`을 **Authorize**에 넣으면 인증 API도 호출 가능)
- 헬스체크: http://localhost:8080/actuator/health

로컬 DB 접속 정보는 `compose.yaml`이 자동으로 넣어 주므로 `.env`의 `SPRING_DATASOURCE_*`는 비워도 됩니다. 사진 업로드를 써 보려면 R2 버킷과 키가 필요합니다.

<details>
<summary><b>환경 변수</b></summary>

비밀값은 **`.env`(커밋되지 않음) 또는 배포 환경 변수에만** 넣습니다. `application.yml`에는 자리(`${...}`)만 있습니다.

| 변수 | 필수 | 설명 |
|---|---|---|
| `JWT_SECRET` | O | 32자 이상 랜덤 문자열. `openssl rand -base64 48`. 없으면 서버가 켜지지 않음 |
| `SPRING_DATASOURCE_URL` | 배포 시 O | `jdbc:postgresql://host:port/db` 형식 |
| `SPRING_DATASOURCE_USERNAME` / `SPRING_DATASOURCE_PASSWORD` | 배포 시 O | DB 계정 |
| `CORS_ALLOWED_ORIGINS` | O | 프론트 주소, 쉼표로 구분. 예: `http://localhost:5173` |
| `R2_ACCOUNT_ID` | 업로드 시 O | Cloudflare 계정 ID |
| `R2_ACCESS_KEY_ID` / `R2_SECRET_ACCESS_KEY` | 업로드 시 O | R2 API 토큰 (Object Read & Write, 해당 버킷만) |
| `R2_BUCKET` | 업로드 시 O | 비공개 버킷 이름 |
| `VAPID_PUBLIC_KEY` / `VAPID_PRIVATE_KEY` | 웹 푸시 시 O | `npx web-push generate-vapid-keys`로 생성. 없으면 푸시만 꺼짐 |
| `VAPID_SUBJECT` | — | 푸시 서비스에 알리는 연락처 |
| `PORT` | — | 서버 포트 (기본 8080) |

카카오 키는 서버에 필요 없습니다. 지도와 장소 검색은 프론트가 처리하고, 서버는 좌표와 카카오 장소 id만 받습니다 (카카오 약관상 주소 등 장소 데이터는 저장하지 않음).

</details>

<details>
<summary><b>API 목록</b></summary>

Base URL `/api` · JSON · 시간은 ISO 8601(UTC) · 거리는 m
인증: `Authorization: Bearer {accessToken}` (가입·로그인·잠금 질문 목록 제외)

| 메서드 · 경로 | 하는 일 |
|---|---|
| `POST /auth/signup` · `POST /auth/login` | 가입·로그인, 토큰 발급 |
| `POST /auth/refresh` | 로그인 유지: 새 30일 토큰으로 교체 |
| `GET /me` · `PATCH /me` | 내 정보·통계 조회, 닉네임·프로필 사진·소개 글 수정 |
| `GET /me/capsules` · `GET /me/opened` | 내가 묻은 캡슐, 내가 연 추억 |
| `GET /users/search?loginId=` | 아이디로 사용자 찾기 + 팔로우 상태 |
| `POST·DELETE /follows/{userId}` | 팔로우 · 취소 |
| `GET /follows/followers` · `GET /follows/following` | 팔로워·팔로잉 목록 (새 팔로워, 맞팔 대기 표시) |
| `DELETE /follows/followers/{userId}` · `POST /follows/followers/seen` | 팔로워 지우기, 새 팔로워 확인 처리 |
| `GET /users/{loginId}/profile` · `GET /users/{loginId}/mutual-friends` | 프로필, 함께 아는 친구 |
| `GET /friends` | 서로 팔로우한 친구 |
| `GET·POST /friend-groups` · `PUT·DELETE /friend-groups/{id}` | 자주 쓰는 친구 묶음 |
| `GET /lock-questions` | 잠금 질문 목록 |
| `POST /uploads/presign` | 미디어 업로드용 서명 URL (10분) |
| `POST /capsules` | 캡슐 묻기 (현재 위치 / 좌표 지정 / 카카오 장소, 현재 위치 500m 안) |
| `GET /capsules/nearby?lat&lng&accuracy` | 주변 캡슐, 단계별 (FOG / REVEALED / OPENABLE / OPENED / MINE) |
| `GET /capsules/known` | 지도용: 내가 묻은 것 + 내가 연 것 |
| `GET /capsules/watch?lat&lng` | 안드로이드 지오펜스용 (안 연 친구 캡슐, 10km 안 최대 100개) |
| `POST /capsules/{id}/open` | 거리·시간·잠금 확인 후 열기 |
| `GET /capsules/{id}` · `PATCH /capsules/{id}` | 다시 보기, 묻은 뒤 24시간 안 수정 |
| `GET /push/config` · `POST /push/subscriptions` · `POST /push/unsubscribe` | 웹 푸시 구독 |
| `GET·PATCH /me/notification-settings` | 알림 종류별 켜기/끄기 |

에러 형식:

```json
{ "code": "WRONG_ANSWER", "message": "답이 맞지 않아요", "data": { "remainingAttempts": 3 } }
```

| HTTP | code | 상황 |
|---|---|---|
| 400 | `VALIDATION_FAILED` | 형식·개수·길이 위반 (`data.field`) |
| 400 | `WRONG_ANSWER` | 잠금 답 틀림 (`data.remainingAttempts`) |
| 401 | `UNAUTHORIZED` | 토큰 없음·만료, 로그인 실패 |
| 403 | `FORBIDDEN` | 볼 수 없는 캡슐 |
| 404 | `NOT_FOUND` | 없는 캡슐·사용자 |
| 409 | `DUPLICATE_LOGIN_ID` | 이미 있는 아이디 |
| 422 | `TOO_FAR` | 열기 거리 밖, 또는 묻을 위치가 500m 밖 (`data.distance`) |
| 423 | `LOCKED_OUT` | 5번 틀려 30분 대기 중 (`data.retryAfterSec`) |
| 423 | `NOT_YET` | 시간 잠금 전 (`data.openAt`) |

요청·응답 예시는 Swagger UI에서 확인할 수 있습니다.

</details>

<details>
<summary><b>당시 배포 방법 (Railway)</b></summary>

1. Railway 프로젝트에 **PostgreSQL**을 추가합니다.
2. 같은 프로젝트에 이 저장소로 서비스를 만듭니다. 루트의 `Dockerfile`로 빌드됩니다.
3. 서비스 **Variables**에 환경 변수를 넣습니다. DB는 Railway Postgres 값을 참조합니다.
   ```
   SPRING_DATASOURCE_URL=jdbc:postgresql://${{Postgres.PGHOST}}:${{Postgres.PGPORT}}/${{Postgres.PGDATABASE}}
   SPRING_DATASOURCE_USERNAME=${{Postgres.PGUSER}}
   SPRING_DATASOURCE_PASSWORD=${{Postgres.PGPASSWORD}}
   ```
   Railway가 주는 `DATABASE_URL`(`postgresql://...`)은 JDBC 형식이 아니라 그대로 쓸 수 없습니다.
4. **Settings → Networking**에서 도메인을 만들고 **Healthcheck Path**를 `/actuator/health`로 설정합니다.
5. 첫 배포 때 Flyway가 테이블과 기본 잠금 질문을 만듭니다.

</details>

## 한계와 개선 방향

- **위치 위변조 감지 없음:** 안드로이드 mock location 감지, 짧은 시간의 비현실적인 이동 속도 검증을 추가할 수 있습니다.
- **반경 검색 확장:** 데이터가 크게 늘면 PostGIS 공간 인덱스(GiST)로 옮길 수 있습니다. 거리 계산이 쿼리 한 곳에 모여 있어 교체가 쉽습니다.
- **부하 테스트 미실시:** 해커톤 기간에는 단위 테스트까지만 했습니다.
