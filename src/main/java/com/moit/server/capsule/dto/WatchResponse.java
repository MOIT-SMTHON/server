package com.moit.server.capsule.dto;

import java.util.List;

/** 안드로이드 지오펜스 등록용. 좌표는 앱 안에서만 쓰고 화면에 표시하지 않는다. */
public record WatchResponse(List<Region> regions) {

    public record Region(Long capsuleId, double lat, double lng, int radius) {
    }
}
