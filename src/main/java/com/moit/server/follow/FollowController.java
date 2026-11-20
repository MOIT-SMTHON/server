package com.moit.server.follow;

import com.moit.server.common.security.LoginUser;
import com.moit.server.follow.dto.FollowStatusResponse;
import com.moit.server.follow.dto.FriendsResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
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

    @GetMapping("/friends")
    public FriendsResponse friends(@LoginUser Long me) {
        return followService.friends(me);
    }
}
