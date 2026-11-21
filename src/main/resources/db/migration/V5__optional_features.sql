-- 기획서 "여유 있으면" 기능

-- 직접 쓰는 잠금 질문 (lock_type = CUSTOM). 답은 answer_hash에 BCrypt로
ALTER TABLE capsules ADD COLUMN custom_question VARCHAR(100);
-- 24시간 이내 수정 기록
ALTER TABLE capsules ADD COLUMN updated_at TIMESTAMPTZ;

-- 자주 쓰는 친구 묶음
CREATE TABLE friend_groups (
  id         BIGSERIAL PRIMARY KEY,
  owner_id   BIGINT NOT NULL REFERENCES users(id) ON DELETE CASCADE,
  name       VARCHAR(20) NOT NULL,
  created_at TIMESTAMPTZ NOT NULL DEFAULT now()
);
CREATE INDEX idx_friend_groups_owner ON friend_groups (owner_id);

CREATE TABLE friend_group_members (
  group_id BIGINT NOT NULL REFERENCES friend_groups(id) ON DELETE CASCADE,
  user_id  BIGINT NOT NULL REFERENCES users(id) ON DELETE CASCADE,
  PRIMARY KEY (group_id, user_id)
);

-- 웹 푸시 구독 (기기·브라우저마다 하나)
CREATE TABLE push_subscriptions (
  id         BIGSERIAL PRIMARY KEY,
  user_id    BIGINT NOT NULL REFERENCES users(id) ON DELETE CASCADE,
  endpoint   TEXT NOT NULL UNIQUE,
  p256dh     VARCHAR(200) NOT NULL,
  auth       VARCHAR(100) NOT NULL,
  created_at TIMESTAMPTZ NOT NULL DEFAULT now()
);
CREATE INDEX idx_push_user ON push_subscriptions (user_id);
