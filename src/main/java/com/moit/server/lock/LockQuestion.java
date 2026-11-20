package com.moit.server.lock;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.util.List;

/** 서버가 제공하는 잠금 질문 (Flyway V2로 기본 5개). 읽기 전용. */
@Entity
@Table(name = "lock_questions")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class LockQuestion {

    @Id
    private Short id;

    @Column(nullable = false, length = 100)
    private String text;

    @Enumerated(EnumType.STRING)
    @Column(name = "answer_type", nullable = false, length = 10)
    private AnswerType answerType;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(columnDefinition = "jsonb")
    private List<String> choices;

    @Column(name = "sort_order", nullable = false)
    private Short sortOrder;
}
