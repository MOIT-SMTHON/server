package com.moit.server.profile;

import com.moit.server.capsule.CapsuleRepository;
import com.moit.server.common.error.BusinessException;
import com.moit.server.common.error.ErrorCode;
import com.moit.server.follow.FollowListRepository;
import com.moit.server.follow.FollowRepository;
import com.moit.server.user.ProfileImages;
import com.moit.server.user.User;
import com.moit.server.user.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class ProfileService {

    static final int PREVIEW = 3;

    private final UserRepository userRepository;
    private final FollowRepository followRepository;
    private final FollowListRepository followListRepository;
    private final CapsuleRepository capsuleRepository;
    private final ProfileQueryRepository profileQueryRepository;

    @Transactional(readOnly = true)
    public ProfileResponse profile(Long me, String loginId) {
        User target = find(loginId);
        Long t = target.getId();
        boolean self = me.equals(t);
        boolean iFollow = !self && followRepository.existsByFollowerIdAndFollowingId(me, t);
        boolean followsMe = !self && followRepository.existsByFollowerIdAndFollowingId(t, me);
        boolean friend = iFollow && followsMe;
        return new ProfileResponse(
                t, target.getLoginId(), target.getNickname(), ProfileImages.urlOf(target), target.getBio(),
                iFollow, followsMe, friend,
                capsuleRepository.countByOwnerId(t),
                followListRepository.countFollowers(t),
                followListRepository.countFollowing(t),
                self ? 0 : profileQueryRepository.countMutualFriends(me, t),
                self ? List.of() : profileQueryRepository.mutualFriends(me, t, PREVIEW),
                friend ? profileQueryRepository.countUnfound(me, t) : null);
    }

    @Transactional(readOnly = true)
    public MutualFriendsResponse mutualFriends(Long me, String loginId) {
        User target = find(loginId);
        return new MutualFriendsResponse(me.equals(target.getId())
                ? List.of()
                : profileQueryRepository.mutualFriends(me, target.getId(), null));
    }

    private User find(String loginId) {
        return userRepository.findByLoginId(loginId == null ? "" : loginId.trim())
                .orElseThrow(() -> new BusinessException(ErrorCode.NOT_FOUND, "그 아이디의 사용자가 없어요"));
    }
}
