package com.portfolio.helpdesk.controller;

import com.jayway.jsonpath.JsonPath;
import com.portfolio.helpdesk.TestcontainersConfiguration;
import com.portfolio.helpdesk.domain.Role;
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
import org.springframework.transaction.annotation.Transactional;

import static org.hamcrest.Matchers.containsInAnyOrder;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Who can do what, per role, through the real HTTP layer (security filters included).
 *
 * Scenario created before each test:
 * - "Customer Demo" (seed) and a second customer, "Other Customer"
 * - "Technician Demo" (seed) and a second technician, "Other Technician"
 * - ticket A: Customer Demo, not assigned
 * - ticket B: Other Customer, assigned to Other Technician
 */
@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
@Transactional
class TicketAuthorizationIntegrationTest {

    @Autowired
    private MockMvc mockMvc;
    @Autowired
    private JwtService jwtService;
    @Autowired
    private UserRepository userRepository;

    private String customerToken;
    private String otherCustomerToken;
    private String technicianToken;
    private String otherTechnicianToken;
    private String adminToken;
    private User technician;
    private long ticketA;
    private long ticketB;

    @BeforeEach
    void setUp() throws Exception {
        User customer = userRepository.findByEmail("customer@helpdesk.com").orElseThrow();
        technician = userRepository.findByEmail("technician@helpdesk.com").orElseThrow();
        User admin = userRepository.findByEmail("admin@helpdesk.com").orElseThrow();
        User otherCustomer = userRepository.save(new User("Other Customer", "other.customer@mail.com", "x", Role.CUSTOMER));
        User otherTechnician = userRepository.save(new User("Other Technician", "other.tech@mail.com", "x", Role.TECHNICIAN));

        customerToken = bearer(customer);
        otherCustomerToken = bearer(otherCustomer);
        technicianToken = bearer(technician);
        otherTechnicianToken = bearer(otherTechnician);
        adminToken = bearer(admin);

        ticketA = createTicket(customerToken, "Ticket A");
        ticketB = createTicket(otherCustomerToken, "Ticket B");
        assign(ticketB, otherTechnician.getId(), adminToken);
    }

    // ---------- 403: role not allowed ----------

    @Test
    void customerCannotChangeStatus() throws Exception {
        mockMvc.perform(patch("/api/tickets/{id}/status", ticketA)
                        .header("Authorization", customerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\": \"IN_PROGRESS\"}"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.status").value(403))
                .andExpect(jsonPath("$.message").value("Access denied"));
    }

    @Test
    void customerCannotAssignTechnician() throws Exception {
        mockMvc.perform(patch("/api/tickets/{id}/technician", ticketA)
                        .header("Authorization", customerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"technicianId\": %d}".formatted(technician.getId())))
                .andExpect(status().isForbidden());
    }

    @Test
    void onlyAdminDeletesTickets() throws Exception {
        mockMvc.perform(delete("/api/tickets/{id}", ticketA).header("Authorization", customerToken))
                .andExpect(status().isForbidden());
        mockMvc.perform(delete("/api/tickets/{id}", ticketA).header("Authorization", technicianToken))
                .andExpect(status().isForbidden());
        mockMvc.perform(delete("/api/tickets/{id}", ticketA).header("Authorization", adminToken))
                .andExpect(status().isNoContent());
    }

    @Test
    void technicianAndAdminCannotOpenTickets() throws Exception {
        for (String token : new String[]{technicianToken, adminToken}) {
            mockMvc.perform(post("/api/tickets")
                            .header("Authorization", token)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(ticketJson("Not allowed")))
                    .andExpect(status().isForbidden());
        }
    }

    // ---------- allowed actions ----------

    @Test
    void technicianAndAdminCanChangeStatus() throws Exception {
        mockMvc.perform(patch("/api/tickets/{id}/status", ticketA)
                        .header("Authorization", technicianToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\": \"IN_PROGRESS\"}"))
                .andExpect(status().isOk());

        mockMvc.perform(patch("/api/tickets/{id}/status", ticketB)
                        .header("Authorization", adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\": \"IN_PROGRESS\"}"))
                .andExpect(status().isOk());
    }

    // ---------- visibility (404 for tickets the user cannot see) ----------

    @Test
    void customerListsOnlyOwnTickets() throws Exception {
        mockMvc.perform(get("/api/tickets").header("Authorization", customerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.content[0].title").value("Ticket A"));
    }

    @Test
    void customerCannotSeeTicketOfAnotherCustomer() throws Exception {
        mockMvc.perform(get("/api/tickets/{id}", ticketB).header("Authorization", customerToken))
                .andExpect(status().isNotFound());
        mockMvc.perform(get("/api/tickets/{id}/comments", ticketB).header("Authorization", customerToken))
                .andExpect(status().isNotFound());
        mockMvc.perform(get("/api/tickets/{id}/history", ticketB).header("Authorization", customerToken))
                .andExpect(status().isNotFound());
    }

    @Test
    void technicianListsUnassignedAndOwnTicketsOnly() throws Exception {
        // ticket A is unassigned -> visible; ticket B belongs to another technician -> hidden
        mockMvc.perform(get("/api/tickets").header("Authorization", technicianToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.content[0].title").value("Ticket A"));

        mockMvc.perform(get("/api/tickets").header("Authorization", otherTechnicianToken))
                .andExpect(jsonPath("$.content[*].title", containsInAnyOrder("Ticket A", "Ticket B")));
    }

    @Test
    void technicianCannotHandleTicketOfAnotherTechnician() throws Exception {
        mockMvc.perform(patch("/api/tickets/{id}/status", ticketB)
                        .header("Authorization", technicianToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\": \"IN_PROGRESS\"}"))
                .andExpect(status().isNotFound());
    }

    @Test
    void assignedTicketDisappearsForOtherTechnicians() throws Exception {
        assign(ticketA, technician.getId(), adminToken);

        mockMvc.perform(get("/api/tickets/{id}", ticketA).header("Authorization", otherTechnicianToken))
                .andExpect(status().isNotFound());
        mockMvc.perform(get("/api/tickets/{id}", ticketA).header("Authorization", technicianToken))
                .andExpect(status().isOk());
    }

    @Test
    void adminListsAllTickets() throws Exception {
        mockMvc.perform(get("/api/tickets").header("Authorization", adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[*].title", containsInAnyOrder("Ticket A", "Ticket B")));
    }

    // ---------- helpers ----------

    private String bearer(User user) {
        return "Bearer " + jwtService.generateToken(user);
    }

    private long createTicket(String token, String title) throws Exception {
        String body = mockMvc.perform(post("/api/tickets")
                        .header("Authorization", token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(ticketJson(title)))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        return ((Number) JsonPath.read(body, "$.id")).longValue();
    }

    private void assign(long ticketId, long technicianId, String token) throws Exception {
        mockMvc.perform(patch("/api/tickets/{id}/technician", ticketId)
                        .header("Authorization", token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"technicianId\": %d}".formatted(technicianId)))
                .andExpect(status().isOk());
    }

    private static String ticketJson(String title) {
        return "{\"title\": \"%s\", \"description\": \"Description\", \"priority\": \"MEDIUM\"}".formatted(title);
    }
}
