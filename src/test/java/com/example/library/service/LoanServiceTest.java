package com.example.library.service;

import static org.assertj.core.api.Assertions.*;

import com.example.library.api.Requests.*;
import com.example.library.config.LoanProperties;
import com.example.library.domain.*;
import com.example.library.error.DomainException;
import com.example.library.repository.InMemoryCatalogRepository;
import java.time.*;
import java.util.*;
import java.util.concurrent.*;
import org.junit.jupiter.api.*;

class LoanServiceTest {
  CatalogService service;
  Book book;
  Member member;

  @BeforeEach
  void setup() {
    service =
        new CatalogService(
            new InMemoryCatalogRepository(),
            new LoanProperties(2, 5, 14),
            Clock.fixed(Instant.parse("2026-01-01T10:00:00Z"), ZoneOffset.UTC));
    book =
        service.createBook(
            new BookRequest("Clean Code", "Robert Martin", "9780132350884", 2008, 10));
    member = service.createMember(new MemberRequest("Sample Reader", "sample@example.com", Tier.BASIC));
  }

  Loan borrow() {
    return service.borrow(new LoanRequest(book.id(), member.id()));
  }

  @Test
  void calculatesDueDateUsingFixedClock() {
    Loan loan = borrow();
    assertThat(loan.dueAt()).isEqualTo(Instant.parse("2026-01-15T10:00:00Z"));
    assertThat(service.book(book.id()).copiesAvailable()).isEqualTo(9);
  }

  @Test
  void rejectsWhenTierLimitReached() {
    borrow();
    borrow();
    assertThatThrownBy(this::borrow)
        .isInstanceOf(DomainException.class)
        .hasMessage("Member loan limit reached");
    assertThat(service.book(book.id()).copiesAvailable()).isEqualTo(8);
  }

  @Test
  void premiumUsesConfiguredLimit() {
    service.updateMember(
        member.id(), new MemberRequest("Sample Reader", "sample@example.com", Tier.PREMIUM));
    for (int i = 0; i < 5; i++) borrow();
    assertThatThrownBy(this::borrow).hasMessage("Member loan limit reached");
  }

  @Test
  void rejectsUnavailableBook() {
    service.updateBook(
        book.id(), new BookRequest("Clean Code", "Robert Martin", "9780132350884", 2008, 0));
    assertThatThrownBy(this::borrow).hasMessage("No copies available");
  }

  @Test
  void returnRestoresCopyAndFreesLoanSlot() {
    Loan first = borrow();
    borrow();
    Loan returned = service.returnLoan(first.id());
    assertThat(returned.returnedAt()).isEqualTo(Instant.parse("2026-01-01T10:00:00Z"));
    assertThat(service.book(book.id()).copiesAvailable()).isEqualTo(9);
    borrow();
  }

  @Test
  void repeatedReturnDoesNotAddCopies() {
    Loan l = borrow();
    service.returnLoan(l.id());
    assertThatThrownBy(() -> service.returnLoan(l.id())).hasMessage("Loan already returned");
    assertThat(service.book(book.id()).copiesAvailable()).isEqualTo(10);
  }

  @Test
  void blocksDeletionAndTierDowngradeWithActiveLoans() {
    service.updateMember(
        member.id(), new MemberRequest("Sample Reader", "sample@example.com", Tier.PREMIUM));
    borrow();
    borrow();
    borrow();
    assertThatThrownBy(() -> service.deleteBook(book.id())).hasMessage("Book has active loans");
    assertThatThrownBy(() -> service.deleteMember(member.id()))
        .hasMessage("Member has active loans");
    assertThatThrownBy(
            () ->
                service.updateMember(
                    member.id(), new MemberRequest("Sample Reader", "sample@example.com", Tier.BASIC)))
        .hasMessageContaining("exceed");
  }

  @Test
  void missingMemberDoesNotConsumeCopy() {
    assertThatThrownBy(() -> service.borrow(new LoanRequest(book.id(), UUID.randomUUID())))
        .hasMessage("Member not found");
    assertThat(service.book(book.id()).copiesAvailable()).isEqualTo(10);
  }

  @Test
  void concurrentBorrowNeverOversells() throws Exception {
    service.updateBook(
        book.id(), new BookRequest("Clean Code", "Robert Martin", "9780132350884", 2008, 1));
    try (var pool = Executors.newFixedThreadPool(8)) {
      List<Callable<Boolean>> jobs = new ArrayList<>();
      for (int i = 0; i < 20; i++)
        jobs.add(
            () -> {
              try {
                borrow();
                return true;
              } catch (DomainException e) {
                return false;
              }
            });
      int successes = 0;
      for (var result : pool.invokeAll(jobs)) if (result.get()) successes++;
      assertThat(successes).isEqualTo(1);
      assertThat(service.book(book.id()).copiesAvailable()).isZero();
    }
  }
}
