package com.moit.server.lock;

import com.moit.server.lock.dto.LockQuestionResponse;
import com.moit.server.lock.dto.LockQuestionsResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class LockQuestionController {

    private final LockQuestionRepository lockQuestionRepository;

    @GetMapping("/lock-questions")
    @Transactional(readOnly = true)
    public LockQuestionsResponse list() {
        return new LockQuestionsResponse(lockQuestionRepository.findAllByOrderBySortOrderAscIdAsc().stream()
                .map(LockQuestionResponse::from).toList());
    }
}
