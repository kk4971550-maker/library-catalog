package com.example.library.service;

import static com.example.library.error.DomainException.*;

import com.example.library.api.PageResponse;
import com.example.library.api.Requests.*;
import com.example.library.config.LoanProperties;
import com.example.library.domain.*;
import com.example.library.repository.CatalogRepository;
import java.time.*;
import java.util.*;
import org.springframework.stereotype.Service;

/** All reads and compound writes share this monitor: no overselling or double returns. */
@Service
public class CatalogService {
  private final CatalogRepository repo;
  private final LoanProperties properties;
  private final Clock clock;

  public CatalogService(CatalogRepository repo, LoanProperties properties, Clock clock) {
    this.repo = repo;
    this.properties = properties;
    this.clock = clock;
  }

  public synchronized Book book(UUID id) {
    return repo.book(id).orElseThrow(() -> missing("Book"));
  }

  public synchronized Member member(UUID id) {
    return repo.member(id).orElseThrow(() -> missing("Member"));
  }

  public synchronized Loan loan(UUID id) {
    return repo.loan(id).orElseThrow(() -> missing("Loan"));
  }

  public synchronized Book createBook(BookRequest r) {
    return writeBook(UUID.randomUUID(), r);
  }

  public synchronized Book updateBook(UUID id, BookRequest r) {
    book(id);
    return writeBook(id, r);
  }

  private Book writeBook(UUID id, BookRequest r) {
    if (repo.books().stream().anyMatch(b -> !b.id().equals(id) && b.isbn().equals(r.isbn())))
      throw conflict("ISBN already exists");
    Book b =
        new Book(
            id,
            r.title().strip(),
            r.author().strip(),
            r.isbn(),
            r.publicationYear(),
            r.copiesAvailable());
    repo.save(b);
    return b;
  }

  public synchronized void deleteBook(UUID id) {
    book(id);
    if (repo.loans().stream().anyMatch(l -> l.bookId().equals(id) && l.returnedAt() == null))
      throw conflict("Book has active loans");
    repo.deleteBook(id);
  }

  public synchronized Member createMember(MemberRequest r) {
    return writeMember(UUID.randomUUID(), r);
  }

  public synchronized Member updateMember(UUID id, MemberRequest r) {
    member(id);
    return writeMember(id, r);
  }

  private Member writeMember(UUID id, MemberRequest r) {
    String email = r.email().strip().toLowerCase(Locale.ROOT);
    if (repo.members().stream().anyMatch(m -> !m.id().equals(id) && m.email().equals(email)))
      throw conflict("Email already exists");
    if (activeLoans(id) > properties.limit(r.tier()))
      throw conflict("Active loans exceed the requested tier limit");
    Member m = new Member(id, r.name().strip(), email, r.tier());
    repo.save(m);
    return m;
  }

  public synchronized void deleteMember(UUID id) {
    member(id);
    if (activeLoans(id) > 0) throw conflict("Member has active loans");
    repo.deleteMember(id);
  }

  private long activeLoans(UUID memberId) {
    return repo.loans().stream()
        .filter(l -> l.memberId().equals(memberId) && l.returnedAt() == null)
        .count();
  }

  public synchronized Loan borrow(LoanRequest r) {
    Book b = book(r.bookId());
    Member m = member(r.memberId());
    if (b.copiesAvailable() == 0) throw conflict("No copies available");
    if (activeLoans(m.id()) >= properties.limit(m.tier()))
      throw conflict("Member loan limit reached");
    Instant now = clock.instant();
    Loan l =
        new Loan(
            UUID.randomUUID(),
            b.id(),
            m.id(),
            now,
            now.plus(Duration.ofDays(properties.durationDays())),
            null);
    repo.save(
        new Book(
            b.id(), b.title(), b.author(), b.isbn(), b.publicationYear(), b.copiesAvailable() - 1));
    repo.save(l);
    return l;
  }

  public synchronized Loan returnLoan(UUID id) {
    Loan l = loan(id);
    if (l.returnedAt() != null) throw conflict("Loan already returned");
    Book b = book(l.bookId());
    repo.save(
        new Book(
            b.id(), b.title(), b.author(), b.isbn(), b.publicationYear(), b.copiesAvailable() + 1));
    Loan returned =
        new Loan(l.id(), l.bookId(), l.memberId(), l.borrowedAt(), l.dueAt(), clock.instant());
    repo.save(returned);
    return returned;
  }

  public synchronized PageResponse<Book> books(int page, int size, String search) {
    String q = search.strip().toLowerCase(Locale.ROOT);
    return PageResponse.from(
        repo.books().stream()
            .filter(
                b ->
                    (b.title() + " " + b.author() + " " + b.isbn())
                        .toLowerCase(Locale.ROOT)
                        .contains(q))
            .sorted(Comparator.comparing(Book::title).thenComparing(Book::id))
            .toList(),
        page,
        size);
  }

  public synchronized PageResponse<Member> members(int page, int size, String search) {
    String q = search.strip().toLowerCase(Locale.ROOT);
    return PageResponse.from(
        repo.members().stream()
            .filter(
                m ->
                    (m.name() + " " + m.email() + " " + m.tier())
                        .toLowerCase(Locale.ROOT)
                        .contains(q))
            .sorted(Comparator.comparing(Member::name).thenComparing(Member::id))
            .toList(),
        page,
        size);
  }
}
