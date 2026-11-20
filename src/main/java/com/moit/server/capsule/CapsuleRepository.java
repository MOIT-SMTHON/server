package com.moit.server.capsule;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface CapsuleRepository extends JpaRepository<Capsule, Long> {

    List<Capsule> findByOwnerIdOrderByCreatedAtDescIdDesc(Long ownerId);

    long countByOwnerId(Long ownerId);
}
