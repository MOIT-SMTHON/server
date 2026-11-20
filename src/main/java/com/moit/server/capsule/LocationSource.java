package com.moit.server.capsule;

/** 캡슐 위치를 정한 방법 */
public enum LocationSource {
    /** 내 현재 GPS 좌표 그대로 */
    CURRENT,
    /** 지도에서 핀으로 좌표 지정 (바다·운동장·산처럼 넓은 곳) */
    PIN,
    /** 카카오 장소 검색·선택 (가게 등) */
    PLACE
}
