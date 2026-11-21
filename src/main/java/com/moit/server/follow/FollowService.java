package com.moit.server.follow;

import com.moit.server.common.error.BusinessException;
import com.moit.server.common.error.ErrorCode;
import com.moit.server.follow.dto.FollowStatusResponse;
import com.moit.server.follow.dto.FollowUserResponse;
import com.moit.server.follow.dto.FollowersResponse;
import com.moit.server.follow.dto.FollowingResponse;
import com.moit.server.follow.dto.FriendsResponse;
import com.moit.server.user.User;
import com.moit.server.user.UserRepository;
import com.moit.server.user.dto.UserResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Collection;
import java.util.List;

@Service
@RequiredArgsConstructor
public class FollowService {

    private final FollowRepository followRepository;
    private final UserRepository userRepository;
    private final FollowListRepository followListRepository;
    private final ApplicationEventPublisher events;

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
        boolean created = followRepository.insertIgnore(me, targetId) == 1;
        FollowStatusResponse res = status(me, target);
        // 이미 팔로우 중이면(두 번 누름) 알리지 않는다
        if (created) events.publishEvent(new UserFollowedEvent(me, targetId, res.friend()));
        return res;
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

    /**
     * 나를 팔로우한 사람 지우기 (상대 → 나 팔로우를 끊는다). 상대에게 알리지 않고, 다시 팔로우하는 것도 막지 않는다.
     * 친구였다면 친구가 끝나는 것까지 언팔로우와 같다. 이미 나를 팔로우하지 않으면 현재 상태만 돌려준다.
     */
    @Transactional
    public FollowStatusResponse removeFollower(Long me, Long followerId) {
        if (me.equals(followerId)) {
            throw new BusinessException(ErrorCode.VALIDATION_FAILED, "자기 자신은 지울 수 없어요");
        }
        User follower = findUser(followerId);
        followRepository.deleteById(new FollowId(followerId, me));
        return status(me, follower);
    }

    /** 나를 팔로우한 사람 (최근 순). 맞팔 여부와 새 팔로워 표시 포함. 읽기만 하고 "확인함"은 따로 표시한다 */
    @Transactional(readOnly = true)
    public FollowersResponse followers(Long me) {
        List<FollowUserResponse> list = followListRepository.followers(me);
        return new FollowersResponse(list, followListRepository.countNewFollowers(me));
    }

    /** 내가 팔로우한 사람 (최근 순). followsMe=false면 아직 맞팔 대기 */
    @Transactional(readOnly = true)
    public FollowingResponse following(Long me) {
        List<FollowUserResponse> list = followListRepository.following(me);
        return new FollowingResponse(list, list.stream().filter(u -> !u.followsMe()).count());
    }

    @Transactional
    public void markFollowersSeen(Long me) {
        followListRepository.markFollowersSeen(me);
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
