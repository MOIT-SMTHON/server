-- 같은 업로드 파일이 두 캡슐에 동시에 붙는 것을 DB에서 막음
CREATE UNIQUE INDEX uq_media_object_key ON capsule_media (object_key);
