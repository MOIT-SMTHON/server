package com.moit.server.lock.dto;

import java.util.List;

public record LockQuestionsResponse(List<LockQuestionResponse> questions) {
}
