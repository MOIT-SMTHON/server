-- 알림 종류별 켜기/끄기 (계정 단위, 기본 켜짐)
ALTER TABLE users ADD COLUMN notify_follow BOOLEAN NOT NULL DEFAULT TRUE;  -- 누가 나를 팔로우함
ALTER TABLE users ADD COLUMN notify_buried BOOLEAN NOT NULL DEFAULT TRUE;  -- 친구가 새 추억을 묻음
ALTER TABLE users ADD COLUMN notify_opened BOOLEAN NOT NULL DEFAULT TRUE;  -- 친구가 내 추억을 엶

-- 마지막으로 팔로워 목록을 확인한 시각. 이후에 나를 팔로우한 사람이 "새 팔로워"
ALTER TABLE users ADD COLUMN followers_seen_at TIMESTAMPTZ;

-- 내가 팔로우한 목록(follower_id = me)을 최근 순으로
CREATE INDEX idx_follows_follower_created ON follows (follower_id, created_at DESC);
-- 나를 팔로우한 목록(following_id = me)을 최근 순으로
CREATE INDEX idx_follows_following_created ON follows (following_id, created_at DESC);
