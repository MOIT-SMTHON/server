package com.moit.server.lock.dto;

import com.moit.server.lock.AnswerType;
import com.moit.server.lock.LockQuestion;

import java.util.List;

public record LockQuestionResponse(Short id, String text, AnswerType answerType, List<String> choices) {

    public static LockQuestionResponse from(LockQuestion q) {
        return new LockQuestionResponse(q.getId(), q.getText(), q.getAnswerType(), q.getChoices());
    }
}
