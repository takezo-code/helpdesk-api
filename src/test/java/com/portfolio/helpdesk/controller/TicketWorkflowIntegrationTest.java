package com.portfolio.helpdesk.controller;

import com.jayway.jsonpath.JsonPath;
import com.portfolio.helpdesk.TestcontainersConfiguration;
import com.portfolio.helpdesk.domain.User;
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
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.transaction.annotation.Transactional;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Full ticket life cycle through the HTTP API, with a real database.
 */
@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
@Transactional
class TicketWorkflowIntegrationTest {

    @Autowired
    private MockMvc mockMvc;
    @Autowired
    private JwtService jwtService;
    @Autowired
    private UserRepository userRepository;

    private String customerToken;
    private String technicianToken;
    private User technician;
    private User customer;

    @BeforeEach
    void setUp() {
        customer = userRepository.findByEmail("customer@helpdesk.com").orElseThrow();
        technician = userRepository.findByEmail("technician@helpdesk.com").orElseThrow();
        customerToken = "Bearer " + jwtService.generateToken(customer);
        technicianToken = "Bearer " + jwtService.generateToken(technician);
    }

    @Test
    void fullLifeCycleWithReopenHistoryAndServiceTime() throws Exception {
        long id = createTicket();

        mockMvc.perform(patch("/api/tickets/{id}/technician", id)
                        .header("Authorization", technicianToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"technicianId\": %d}".formatted(technician.getId())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.technician.name").value("Technician Demo"));

        changeStatus(id, "IN_PROGRESS").andExpect(status().isOk());
        changeStatus(id, "RESOLVED").andExpect(status().isOk());
        changeStatus(id, "IN_PROGRESS").andExpect(status().isOk()); // reopened
        changeStatus(id, "RESOLVED").andExpect(status().isOk());
        changeStatus(id, "CLOSED")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CLOSED"))
                .andExpect(jsonPath("$.closedAt").isNotEmpty())
                .andExpect(jsonPath("$.totalServiceMinutes").value(0));

        mockMvc.perform(get("/api/tickets/{id}/history", id).header("Authorization", customerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(5))
                .andExpect(jsonPath("$[0].fromStatus").value("OPEN"))
                .andExpect(jsonPath("$[0].toStatus").value("IN_PROGRESS"))
                .andExpect(jsonPath("$[0].changedBy.name").value("Technician Demo"))
                .andExpect(jsonPath("$[4].toStatus").value("CLOSED"));
    }

    @Test
    void invalidTransitionReturns422() throws Exception {
        long id = createTicket();

        changeStatus(id, "CLOSED")
                .andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.status").value(422))
                .andExpect(jsonPath("$.message").value("Invalid status transition: OPEN -> CLOSED"));
    }

    @Test
    void closedTicketRejectsCommentsAndEdits() throws Exception {
        long id = createTicket();
        changeStatus(id, "IN_PROGRESS");
        changeStatus(id, "RESOLVED");
        changeStatus(id, "CLOSED");

        mockMvc.perform(post("/api/tickets/{id}/comments", id)
                        .header("Authorization", customerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"text\": \"Still broken\"}"))
                .andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.message").value("Ticket " + id + " is closed and cannot be changed"));

        mockMvc.perform(put("/api/tickets/{id}", id)
                        .header("Authorization", customerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\": \"T\", \"description\": \"D\", \"priority\": \"LOW\"}"))
                .andExpect(status().isUnprocessableContent());
    }

    @Test
    void assigningCustomerAsTechnicianReturns422() throws Exception {
        long id = createTicket();

        mockMvc.perform(patch("/api/tickets/{id}/technician", id)
                        .header("Authorization", technicianToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"technicianId\": %d}".formatted(customer.getId())))
                .andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.message").value("User " + customer.getId() + " is not a technician"));
    }

    @Test
    void addAndListComments() throws Exception {
        long id = createTicket();

        mockMvc.perform(post("/api/tickets/{id}/comments", id)
                        .header("Authorization", customerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"text\": \"Any news?\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.author.name").value("Customer Demo"));

        mockMvc.perform(post("/api/tickets/{id}/comments", id)
                        .header("Authorization", technicianToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"text\": \"Working on it\"}"))
                .andExpect(status().isCreated());

        mockMvc.perform(get("/api/tickets/{id}/comments", id).header("Authorization", customerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].text").value("Any news?"))
                .andExpect(jsonPath("$[1].author.name").value("Technician Demo"));
    }

    private long createTicket() throws Exception {
        String body = mockMvc.perform(post("/api/tickets")
                        .header("Authorization", customerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\": \"VPN down\", \"description\": \"Cannot connect\", \"priority\": \"HIGH\"}"))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        return ((Number) JsonPath.read(body, "$.id")).longValue();
    }

    private ResultActions changeStatus(long id, String status) throws Exception {
        return mockMvc.perform(patch("/api/tickets/{id}/status", id)
                .header("Authorization", technicianToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"status\": \"%s\"}".formatted(status)));
    }
}
