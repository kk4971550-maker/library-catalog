package com.example.library.api;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import com.example.library.domain.Book;
import com.example.library.error.*;
import com.example.library.service.CatalogService;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest({BookController.class, MemberController.class, LoanController.class})
class ApiWebMvcTest {
  @Autowired MockMvc mvc;
  @MockitoBean CatalogService service;

  @Test
  void invalidBookHasFieldErrors() throws Exception {
    mvc.perform(
            post("/api/v1/books")
                .contentType(MediaType.APPLICATION_JSON)
                .content(
                    "{\"title\":\"\",\"author\":\"A\",\"isbn\":\"bad\",\"publicationYear\":0,\"copiesAvailable\":-1}"))
        .andExpect(status().isBadRequest())
        .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
        .andExpect(jsonPath("$.status").value(400))
        .andExpect(jsonPath("$.errors.title").isArray())
        .andExpect(jsonPath("$.errors.isbn").isArray())
        .andExpect(jsonPath("$.errors.copiesAvailable").isArray())
        .andExpect(jsonPath("$.stackTrace").doesNotExist());
  }

  @Test
  void missingBookIsProblem404() throws Exception {
    when(service.book(any())).thenThrow(DomainException.missing("Book"));
    mvc.perform(get("/api/v1/books/" + UUID.randomUUID()))
        .andExpect(status().isNotFound())
        .andExpect(jsonPath("$.status").value(404))
        .andExpect(jsonPath("$.detail").value("Book not found"));
  }

  @Test
  void unavailableBookIsProblem409() throws Exception {
    when(service.borrow(any())).thenThrow(DomainException.conflict("No copies available"));
    mvc.perform(
            post("/api/v1/loans")
                .contentType(MediaType.APPLICATION_JSON)
                .content(
                    "{\"bookId\":\""
                        + UUID.randomUUID()
                        + "\",\"memberId\":\""
                        + UUID.randomUUID()
                        + "\"}"))
        .andExpect(status().isConflict())
        .andExpect(jsonPath("$.status").value(409))
        .andExpect(jsonPath("$.detail").value("No copies available"));
  }

  @Test
  void invalidPaginationHasFieldErrors() throws Exception {
    mvc.perform(get("/api/v1/books?page=-1&size=101"))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.errors.page").isArray())
        .andExpect(jsonPath("$.errors.size").isArray());
  }

  @Test
  void invalidEmailRejected() throws Exception {
    mvc.perform(
            post("/api/v1/members")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"name\":\"Sample Reader\",\"email\":\"bad\",\"tier\":\"BASIC\"}"))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.errors.email").isArray());
  }

  @Test
  void malformedJsonIsSafeProblem() throws Exception {
    mvc.perform(post("/api/v1/books").contentType(MediaType.APPLICATION_JSON).content("{"))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.errors.body").isArray())
        .andExpect(jsonPath("$.exception").doesNotExist());
  }

  @Test
  void createReturnsLocationAnd201() throws Exception {
    UUID id = UUID.randomUUID();
    when(service.createBook(any()))
        .thenReturn(new Book(id, "Clean Code", "Robert Martin", "9780132350884", 2008, 3));
    mvc.perform(
            post("/api/v1/books")
                .contentType(MediaType.APPLICATION_JSON)
                .content(
                    "{\"title\":\"Clean Code\",\"author\":\"Robert"
                        + " Martin\",\"isbn\":\"9780132350884\",\"publicationYear\":2008,\"copiesAvailable\":3}"))
        .andExpect(status().isCreated())
        .andExpect(header().string("Location", "/api/v1/books/" + id));
  }

  @Test
  void deleteReturns204() throws Exception {
    mvc.perform(delete("/api/v1/books/" + UUID.randomUUID()))
        .andExpect(status().isNoContent())
        .andExpect(content().string(""));
  }
}
