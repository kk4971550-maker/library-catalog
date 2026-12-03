package com.example.library.api;

import com.example.library.domain.Tier;
import jakarta.validation.constraints.*;
import java.util.UUID;
import org.hibernate.validator.constraints.ISBN;

public final class Requests {
  private Requests() {}

  public record BookRequest(
      @NotBlank @Size(max = 200) String title,
      @NotBlank @Size(max = 150) String author,
      @NotBlank
          @Pattern(regexp = "[0-9]{13}", message = "must contain exactly 13 digits")
          @ISBN(type = ISBN.Type.ISBN_13)
          String isbn,
      @NotNull @Min(1) @Max(9999) Integer publicationYear,
      @NotNull @Min(0) @Max(1000000) Integer copiesAvailable) {}

  public record MemberRequest(
      @NotBlank @Size(max = 150) String name,
      @NotBlank @Email @Size(max = 254) String email,
      @NotNull Tier tier) {}

  public record LoanRequest(@NotNull UUID bookId, @NotNull UUID memberId) {}
}
