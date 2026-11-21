package com.moit.server.media;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.List;

public interface CapsuleMediaRepository extends JpaRepository<CapsuleMedia, Long> {

    long countByCapsuleId(Long capsuleId);

    boolean existsByObjectKeyIn(Collection<String> objectKeys);

    List<CapsuleMedia> findByCapsuleIdOrderByMediaTypeAscSortOrderAscIdAsc(Long capsuleId);

    List<CapsuleMedia> findByCapsuleIdInOrderBySortOrderAscIdAsc(Collection<Long> capsuleIds);
}
