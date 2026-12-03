package com.example.library;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest(properties = {"library.loans.basic-limit=1", "library.loans.duration-days=7"})
@AutoConfigureMockMvc
class CatalogIntegrationTest {
  @Autowired MockMvc mvc;
  @Autowired ObjectMapper json;

  String create(String path, String body) throws Exception {
    var result =
        mvc.perform(post(path).contentType("application/json").content(body))
            .andExpect(status().isCreated())
            .andReturn();
    return json.readTree(result.getResponse().getContentAsString()).get("id").asText();
  }

  @Test
  void fullLifecycleAndConfiguredLimit() throws Exception {
    String b =
        create(
            "/api/v1/books",
            "{\"title\":\"Clean Code\",\"author\":\"Robert"
                + " Martin\",\"isbn\":\"9780132350884\",\"publicationYear\":2008,\"copiesAvailable\":2}");
    String m =
        create(
            "/api/v1/members",
            "{\"name\":\"Sample Reader\",\"email\":\"sample@example.com\",\"tier\":\"BASIC\"}");
    String request = "{\"bookId\":\"" + b + "\",\"memberId\":\"" + m + "\"}";
    String l = create("/api/v1/loans", request);
    mvc.perform(post("/api/v1/loans").contentType("application/json").content(request))
        .andExpect(status().isConflict());
    mvc.perform(get("/api/v1/books/" + b)).andExpect(jsonPath("$.copiesAvailable").value(1));
    mvc.perform(get("/api/v1/books?search=clean&page=0&size=1"))
        .andExpect(jsonPath("$.totalElements").value(1));
    mvc.perform(post("/api/v1/loans/" + l + "/return")).andExpect(status().isOk());
    mvc.perform(get("/api/v1/books/" + b)).andExpect(jsonPath("$.copiesAvailable").value(2));
    mvc.perform(delete("/api/v1/books/" + b)).andExpect(status().isNoContent());
    mvc.perform(delete("/api/v1/members/" + m)).andExpect(status().isNoContent());
  }

  @Test
  void healthIsUp() throws Exception {
    mvc.perform(get("/actuator/health"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.status").value("UP"));
  }

  @Test
  void memberCrudSearchAndDuplicateEmail() throws Exception {
    String body =
        """
        {"name":"Anita","email":"anita@example.com","tier":"BASIC"}
        """;
    String id = create("/api/v1/members", body);
    mvc.perform(post("/api/v1/members").contentType("application/json").content(body))
        .andExpect(status().isConflict());
    mvc.perform(get("/api/v1/members/" + id))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.name").value("Anita"));
    mvc.perform(
            put("/api/v1/members/" + id)
                .contentType("application/json")
                .content(body.replace("BASIC", "PREMIUM")))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.tier").value("PREMIUM"));
    mvc.perform(get("/api/v1/members?search=ANITA&page=0&size=1"))
        .andExpect(jsonPath("$.totalElements").value(1));
    mvc.perform(delete("/api/v1/members/" + id)).andExpect(status().isNoContent());
    mvc.perform(get("/api/v1/members/" + id)).andExpect(status().isNotFound());
  }
}
