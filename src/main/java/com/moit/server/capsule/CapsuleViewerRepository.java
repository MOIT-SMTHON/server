package com.moit.server.capsule;

import org.springframework.data.jpa.repository.JpaRepository;

public interface CapsuleViewerRepository extends JpaRepository<CapsuleViewer, CapsuleViewerId> {

    java.util.List<CapsuleViewer> findByCapsuleId(Long capsuleId);

    @org.springframework.data.jpa.repository.Modifying(flushAutomatically = true, clearAutomatically = true)
    @org.springframework.data.jpa.repository.Query("delete from CapsuleViewer v where v.capsuleId = :capsuleId")
    void deleteByCapsuleId(@org.springframework.data.repository.query.Param("capsuleId") Long capsuleId);

}
