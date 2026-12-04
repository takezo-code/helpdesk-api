package com.portfolio.helpdesk.controller;

import com.jayway.jsonpath.JsonPath;
import com.portfolio.helpdesk.TestcontainersConfiguration;
import com.portfolio.helpdesk.repository.UserRepository;
import com.portfolio.helpdesk.security.JwtService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import static org.hamcrest.Matchers.everyItem;
import static org.hamcrest.Matchers.is;
import static org.hamcrest.Matchers.startsWith;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * @Transactional on a test class: each test runs inside a transaction that is rolled back at the end,
 * so tickets created by one test never affect the counts of another.
 */
@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
@Transactional
class TicketControllerIntegrationTest {

    @Autowired
    private MockMvc mockMvc;
    @Autowired
    private JwtService jwtService;
    @Autowired
    private UserRepository userRepository;

    private String token;

    /** Creates a token directly (no HTTP login needed) for the seeded customer. */
    @BeforeEach
    void setUp() {
        token = "Bearer " + jwtService.generateToken(userRepository.findByEmail("customer@helpdesk.com").orElseThrow());
    }

    @Test
    void createReturns201WithLocationAndOpenStatus() throws Exception {
        mockMvc.perform(post("/api/tickets")
                        .header("Authorization", token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(ticketJson("VPN down", "HIGH")))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", startsWith("http://localhost/api/tickets/")))
                .andExpect(jsonPath("$.status").value("OPEN"))
                .andExpect(jsonPath("$.customer.name").value("Customer Demo"))
                .andExpect(jsonPath("$.technician").isEmpty());
    }

    @Test
    void createWithInvalidBodyReturnsFieldErrors() throws Exception {
        mockMvc.perform(post("/api/tickets")
                        .header("Authorization", token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"title": "", "description": "", "priority": null}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.length()").value(3));
    }

    @Test
    void getUpdateAndDeleteTicket() throws Exception {
        long id = createTicket("Old title", "LOW");

        mockMvc.perform(get("/api/tickets/{id}", id).header("Authorization", token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title").value("Old title"));

        mockMvc.perform(put("/api/tickets/{id}", id)
                        .header("Authorization", token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(ticketJson("New title", "MEDIUM")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title").value("New title"))
                .andExpect(jsonPath("$.priority").value("MEDIUM"));

        String adminToken = "Bearer " + jwtService.generateToken(userRepository.findByEmail("admin@helpdesk.com").orElseThrow());
        mockMvc.perform(delete("/api/tickets/{id}", id).header("Authorization", adminToken))
                .andExpect(status().isNoContent());

        mockMvc.perform(get("/api/tickets/{id}", id).header("Authorization", token))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("Ticket not found: " + id));
    }

    @Test
    void listFiltersByPriorityAndPaginates() throws Exception {
        createTicket("A", "HIGH");
        createTicket("B", "LOW");
        createTicket("C", "HIGH");

        mockMvc.perform(get("/api/tickets")
                        .param("priority", "HIGH")
                        .param("status", "OPEN")
                        .param("size", "1")
                        .header("Authorization", token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(1))
                .andExpect(jsonPath("$.totalElements").value(2))
                .andExpect(jsonPath("$.totalPages").value(2))
                .andExpect(jsonPath("$.content[*].priority", everyItem(is("HIGH"))));
    }

    @Test
    void listWithInvalidFilterReturns400() throws Exception {
        mockMvc.perform(get("/api/tickets").param("status", "DONE").header("Authorization", token))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Invalid value 'DONE' for parameter 'status'"));
    }

    @Test
    void listWithInvalidSortReturns400() throws Exception {
        mockMvc.perform(get("/api/tickets").param("sort", "nonexistent").header("Authorization", token))
                .andExpect(status().isBadRequest());
    }

    @Test
    void ticketsRequireAuthentication() throws Exception {
        mockMvc.perform(get("/api/tickets")).andExpect(status().isUnauthorized());
    }

    private long createTicket(String title, String priority) throws Exception {
        String body = mockMvc.perform(post("/api/tickets")
                        .header("Authorization", token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(ticketJson(title, priority)))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        return ((Number) JsonPath.read(body, "$.id")).longValue();
    }

    private static String ticketJson(String title, String priority) {
        return """
                {"title": "%s", "description": "Some description", "priority": "%s"}
                """.formatted(title, priority);
    }
}
