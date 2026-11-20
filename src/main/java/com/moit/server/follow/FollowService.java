package com.moit.server.follow;

import com.moit.server.common.error.BusinessException;
import com.moit.server.common.error.ErrorCode;
import com.moit.server.follow.dto.FollowStatusResponse;
import com.moit.server.follow.dto.FriendsResponse;
import com.moit.server.user.User;
import com.moit.server.user.UserRepository;
import com.moit.server.user.dto.UserResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Collection;
import java.util.List;

@Service
@RequiredArgsConstructor
public class FollowService {

    private final FollowRepository followRepository;
    private final UserRepository userRepository;

    @Transactional(readOnly = true)
    public FollowStatusResponse search(Long me, String loginId) {
        User target = userRepository.findByLoginId(loginId == null ? "" : loginId.trim())
                .orElseThrow(() -> new BusinessException(ErrorCode.NOT_FOUND, "그 아이디의 사용자가 없어요"));
        return status(me, target);
    }

    @Transactional
    public FollowStatusResponse follow(Long me, Long targetId) {
        if (me.equals(targetId)) {
            throw new BusinessException(ErrorCode.VALIDATION_FAILED, "자기 자신은 팔로우할 수 없어요");
        }
        User target = findUser(targetId);
        if (!followRepository.existsByFollowerIdAndFollowingId(me, targetId)) {
            followRepository.save(new Follow(me, targetId));
        }
        return status(me, target);
    }

    @Transactional
    public FollowStatusResponse unfollow(Long me, Long targetId) {
        User target = findUser(targetId);
        followRepository.deleteById(new FollowId(me, targetId));
        return status(me, target);
    }

    @Transactional(readOnly = true)
    public FriendsResponse friends(Long me) {
        List<UserResponse> list = followRepository.findFriends(me).stream().map(UserResponse::from).toList();
        return new FriendsResponse(list);
    }

    /** 캡슐 공개 대상(viewerIds)이 모두 내 친구인지 */
    @Transactional(readOnly = true)
    public boolean areAllFriends(Long me, Collection<Long> ids) {
        List<Long> distinct = ids.stream().distinct().toList();
        return !distinct.isEmpty() && followRepository.countFriendsAmong(me, distinct) == distinct.size();
    }

    private User findUser(Long id) {
        return userRepository.findById(id)
                .orElseThrow(() -> new BusinessException(ErrorCode.NOT_FOUND, "사용자를 찾을 수 없어요"));
    }

    private FollowStatusResponse status(Long me, User target) {
        boolean iFollow = followRepository.existsByFollowerIdAndFollowingId(me, target.getId());
        boolean followsMe = followRepository.existsByFollowerIdAndFollowingId(target.getId(), me);
        return FollowStatusResponse.of(target, iFollow, followsMe);
    }
}
