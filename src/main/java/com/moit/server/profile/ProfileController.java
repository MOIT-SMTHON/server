package com.moit.server.profile;

import com.moit.server.common.security.LoginUser;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/users/{loginId}")
@RequiredArgsConstructor
public class ProfileController {

    private final ProfileService profileService;

    /** 다른 사람(또는 나)의 프로필: 숫자·관계·함께 아는 친구 미리보기·못 찾은 추억 수 */
    @GetMapping("/profile")
    public ProfileResponse profile(@LoginUser Long me, @PathVariable String loginId) {
        return profileService.profile(me, loginId);
    }

    /** 함께 아는 친구 전체 (닉네임 순). 그 사람의 친구 목록 전체가 아니라 나도 아는 사람만 */
    @GetMapping("/mutual-friends")
    public MutualFriendsResponse mutualFriends(@LoginUser Long me, @PathVariable String loginId) {
        return profileService.mutualFriends(me, loginId);
    }
}
