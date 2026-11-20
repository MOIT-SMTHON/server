CREATE TABLE users (
  id                BIGSERIAL PRIMARY KEY,
  login_id          VARCHAR(30)  NOT NULL UNIQUE,   -- 영문 소문자·숫자·_ 4~20자
  password_hash     VARCHAR(100) NOT NULL,          -- BCrypt
  nickname          VARCHAR(20)  NOT NULL,
  profile_image_key VARCHAR(255),                   -- R2 object key
  created_at        TIMESTAMPTZ  NOT NULL DEFAULT now()
);

-- 서로 팔로우(양방향 행이 모두 있음)이면 친구
CREATE TABLE follows (
  follower_id  BIGINT NOT NULL REFERENCES users(id) ON DELETE CASCADE,
  following_id BIGINT NOT NULL REFERENCES users(id) ON DELETE CASCADE,
  created_at   TIMESTAMPTZ NOT NULL DEFAULT now(),
  PRIMARY KEY (follower_id, following_id),
  CHECK (follower_id <> following_id)
);
CREATE INDEX idx_follows_following ON follows (following_id);

CREATE TABLE lock_questions (
  id          SMALLSERIAL PRIMARY KEY,
  text        VARCHAR(100) NOT NULL,
  answer_type VARCHAR(10)  NOT NULL,   -- DATE6 | CHOICE
  choices     JSONB,                   -- CHOICE일 때 선택지 배열
  sort_order  SMALLINT NOT NULL DEFAULT 0
);

CREATE TABLE capsules (
  id          BIGSERIAL PRIMARY KEY,
  owner_id    BIGINT NOT NULL REFERENCES users(id) ON DELETE CASCADE,
  lat         DOUBLE PRECISION NOT NULL,
  lng         DOUBLE PRECISION NOT NULL,
  fog_lat     DOUBLE PRECISION NOT NULL,     -- 400m 단계 안개 원 중심 (고정)
  fog_lng     DOUBLE PRECISION NOT NULL,
  place_name  VARCHAR(50),
  body        TEXT,                          -- 글 (선택, 1,000자)
  visibility  VARCHAR(10) NOT NULL,          -- FRIENDS | SELECTED | PRIVATE
  lock_type   VARCHAR(10) NOT NULL,          -- NONE | QUESTION | PIN
  question_id SMALLINT REFERENCES lock_questions(id),
  answer_hash VARCHAR(100),                  -- 질문 답 또는 PIN의 BCrypt
  open_at     TIMESTAMPTZ,                   -- 시간 잠금 (여유 있으면)
  created_at  TIMESTAMPTZ NOT NULL DEFAULT now()
);
CREATE INDEX idx_capsules_lat_lng ON capsules (lat, lng);
CREATE INDEX idx_capsules_owner ON capsules (owner_id);

CREATE TABLE capsule_media (
  id           BIGSERIAL PRIMARY KEY,
  capsule_id   BIGINT NOT NULL REFERENCES capsules(id) ON DELETE CASCADE,
  media_type   VARCHAR(5)   NOT NULL,       -- PHOTO | VIDEO | AUDIO
  object_key   VARCHAR(255) NOT NULL,
  mime_type    VARCHAR(50)  NOT NULL,
  size_bytes   BIGINT       NOT NULL,
  duration_sec INT,                         -- VIDEO, AUDIO만 (최대 120)
  sort_order   SMALLINT     NOT NULL DEFAULT 0
);
CREATE INDEX idx_media_capsule ON capsule_media (capsule_id);

CREATE TABLE capsule_viewers (
  capsule_id BIGINT NOT NULL REFERENCES capsules(id) ON DELETE CASCADE,
  user_id    BIGINT NOT NULL REFERENCES users(id) ON DELETE CASCADE,
  PRIMARY KEY (capsule_id, user_id)
);
CREATE INDEX idx_viewers_user ON capsule_viewers (user_id);

CREATE TABLE capsule_opens (
  capsule_id BIGINT NOT NULL REFERENCES capsules(id) ON DELETE CASCADE,
  user_id    BIGINT NOT NULL REFERENCES users(id) ON DELETE CASCADE,
  opened_at  TIMESTAMPTZ NOT NULL DEFAULT now(),
  PRIMARY KEY (capsule_id, user_id)
);

CREATE TABLE unlock_attempts (
  capsule_id   BIGINT NOT NULL REFERENCES capsules(id) ON DELETE CASCADE,
  user_id      BIGINT NOT NULL REFERENCES users(id) ON DELETE CASCADE,
  fail_count   INT NOT NULL DEFAULT 0,      -- 5가 되면 locked_until 설정 후 0으로
  locked_until TIMESTAMPTZ,
  PRIMARY KEY (capsule_id, user_id)
);
