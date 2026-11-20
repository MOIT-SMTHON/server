package com.moit.server.capsule;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface CapsuleOpenRepository extends JpaRepository<CapsuleOpen, CapsuleOpenId> {

    boolean existsByCapsuleIdAndUserId(Long capsuleId, Long userId);

    List<CapsuleOpen> findByCapsuleIdOrderByOpenedAtDesc(Long capsuleId);

    long countByUserId(Long userId);

    /** 내 캡슐을 연 서로 다른 사람 수 */
    @Query("select count(distinct o.userId) from CapsuleOpen o where o.capsuleId in (select c.id from Capsule c where c.ownerId = :ownerId)")
    long countDistinctOpenersOfOwner(@Param("ownerId") Long ownerId);

    @Query("select o.capsuleId, count(o) from CapsuleOpen o where o.capsuleId in :ids group by o.capsuleId")
    List<Object[]> countByCapsuleIds(@Param("ids") List<Long> ids);
}
