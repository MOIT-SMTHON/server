package com.moit.server.friendgroup;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Size;

import java.util.List;

/** 친구 묶음 만들기·바꾸기: 이름 + 친구 id 목록 */
public record FriendGroupRequest(
        @NotBlank(message = "묶음 이름을 적어 주세요") @Size(max = 20, message = "묶음 이름은 20자까지예요") String name,
        @NotEmpty(message = "친구를 한 명 이상 골라 주세요") @Size(max = 100, message = "한 묶음에 100명까지예요") List<Long> memberIds
) {
}
