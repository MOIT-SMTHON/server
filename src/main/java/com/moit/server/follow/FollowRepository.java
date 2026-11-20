package com.moit.server.follow;

import com.moit.server.user.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface FollowRepository extends JpaRepository<Follow, FollowId> {

    boolean existsByFollowerIdAndFollowingId(Long followerId, Long followingId);

    /** 두 번 눌러도, 동시에 들어와도 안전한 팔로우 */
    @Modifying
    @Query(value = "INSERT INTO follows (follower_id, following_id) VALUES (:me, :target) ON CONFLICT DO NOTHING",
            nativeQuery = true)
    int insertIgnore(@Param("me") Long me, @Param("target") Long target);

    /** 서로 팔로우한 친구 목록 (닉네임순) */
    @Query("""
            select u from User u
            where u.id in (select f.followingId from Follow f where f.followerId = :me)
              and u.id in (select f.followerId from Follow f where f.followingId = :me)
            order by u.nickname, u.id
            """)
    List<User> findFriends(@Param("me") Long me);

    /** ids 중에서 나와 서로 팔로우한 사람 수 (공개 대상 검증용) */
    @Query("""
            select count(f) from Follow f
            where f.followerId = :me and f.followingId in :ids
              and exists (select 1 from Follow r where r.followerId = f.followingId and r.followingId = :me)
            """)
    long countFriendsAmong(@Param("me") Long me, @Param("ids") List<Long> ids);
}
