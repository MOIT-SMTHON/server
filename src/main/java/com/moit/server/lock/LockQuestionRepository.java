package com.moit.server.lock;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface LockQuestionRepository extends JpaRepository<LockQuestion, Short> {

    List<LockQuestion> findAllByOrderBySortOrderAscIdAsc();
}
