-- 묻기 알림은 없앴다 (추억은 근처에서 갑자기 발견돼야 하므로). 더 쓰지 않는 칸을 지운다.
ALTER TABLE users DROP COLUMN IF EXISTS notify_buried;
