package com.example.library.domain;

public record Loan(
    java.util.UUID id,
    java.util.UUID bookId,
    java.util.UUID memberId,
    java.time.Instant borrowedAt,
    java.time.Instant dueAt,
    java.time.Instant returnedAt) {}
