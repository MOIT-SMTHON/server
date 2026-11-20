-- 캡슐 위치를 정한 방법: CURRENT(현재 GPS) | PIN(지도에서 좌표 지정) | PLACE(카카오 장소 선택)
ALTER TABLE capsules ADD COLUMN location_source VARCHAR(10) NOT NULL DEFAULT 'CURRENT';
-- 카카오 장소 id만 보관 (카카오 약관상 주소·전화 등 장소 데이터는 저장하지 않음)
ALTER TABLE capsules ADD COLUMN kakao_place_id VARCHAR(30);
