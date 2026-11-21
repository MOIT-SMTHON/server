package com.moit.server.follow;

import com.moit.server.common.security.LoginUser;
import com.moit.server.follow.dto.FollowStatusResponse;
import com.moit.server.follow.dto.FollowersResponse;
import com.moit.server.follow.dto.FollowingResponse;
import com.moit.server.follow.dto.FriendsResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class FollowController {

    private final FollowService followService;

    @GetMapping("/users/search")
    public FollowStatusResponse search(@LoginUser Long me, @RequestParam String loginId) {
        return followService.search(me, loginId);
    }

    @PostMapping("/follows/{userId}")
    public FollowStatusResponse follow(@LoginUser Long me, @PathVariable Long userId) {
        return followService.follow(me, userId);
    }

    @DeleteMapping("/follows/{userId}")
    public FollowStatusResponse unfollow(@LoginUser Long me, @PathVariable Long userId) {
        return followService.unfollow(me, userId);
    }

    /** 나를 팔로우한 사람. iFollow=false인 사람 옆에 "맞팔로우"(POST /follows/{id}) */
    @GetMapping("/follows/followers")
    public FollowersResponse followers(@LoginUser Long me) {
        return followService.followers(me);
    }

    /** 내가 팔로우한 사람. followsMe=false면 맞팔 대기, 옆에 "취소"(DELETE /follows/{id}) */
    @GetMapping("/follows/following")
    public FollowingResponse following(@LoginUser Long me) {
        return followService.following(me);
    }

    /** 나를 팔로우한 사람 지우기 (차단 아님: 상대가 다시 팔로우할 수 있음) */
    @DeleteMapping("/follows/followers/{userId}")
    public FollowStatusResponse removeFollower(@LoginUser Long me, @PathVariable Long userId) {
        return followService.removeFollower(me, userId);
    }

    /** 팔로워 목록을 봤다 → 새 팔로워 수(newCount, /me의 stats.newFollowerCount)가 0이 된다 */
    @PostMapping("/follows/followers/seen")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void markFollowersSeen(@LoginUser Long me) {
        followService.markFollowersSeen(me);
    }

    @GetMapping("/friends")
    public FriendsResponse friends(@LoginUser Long me) {
        return followService.friends(me);
    }
}
