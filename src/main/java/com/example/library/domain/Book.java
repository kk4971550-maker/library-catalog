package com.example.library.domain;

public record Book(
    java.util.UUID id,
    String title,
    String author,
    String isbn,
    int publicationYear,
    int copiesAvailable) {}
