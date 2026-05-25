package com.example.meetings.integration.api;

import com.example.meetings.model.User;
import com.example.meetings.repository.MeetingParticipantRepository;
import com.example.meetings.repository.MeetingRepository;
import com.example.meetings.repository.UserRepository;
import com.example.meetings.service.UserService;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * Tarefa 3 — Integration tests ao nível da REST API com MockMvc.
 * Usa base de dados H2 em memória (perfil "test").
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class MeetingApiTest {

    @Autowired MockMvc mockMvc;
    @Autowired UserService userService;
    @Autowired UserRepository userRepository;
    @Autowired
    MeetingRepository meetingRepository;
    @Autowired
    MeetingParticipantRepository participantRepository;

    @BeforeEach
    void setUp() {
        participantRepository.deleteAll();
        meetingRepository.deleteAll();
        userRepository.deleteAll();
        userService.register("alice", "alice@test.com", "pass");
    }

    /**
     * Tarefa 3 — GET /calendar sem autenticação redirige para login.
     */
    @Test
    void calendar_unauthenticated_redirectsToLogin() throws Exception {
        mockMvc.perform(get("/calendar"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrlPattern("**/login"));
    }

    /**
     * Tarefa 3 — GET /calendar autenticado devolve 200.
     */
    @Test
    void calendar_authenticated_returns200() throws Exception {
        mockMvc.perform(get("/calendar").with(user("alice").roles("USER")))
                .andExpect(status().isOk())
                .andExpect(view().name("calendar"));
    }

    /**
     * Tarefa 3 — POST /meetings/new com dados válidos redirige para /calendar.
     */
    @Test
    void proposeMeeting_validData_redirects() throws Exception {
        mockMvc.perform(post("/meetings/new")
                        .with(user("alice").roles("USER"))
                        .with(csrf())
                        .param("title", "Team Sync")
                        .param("start", "2026-06-01T10:00")
                        .param("end",   "2026-06-01T11:00")
                        .param("invitees", ""))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/calendar"));
    }

    /**
     * Tarefa 3 — POST /meetings/new com end antes de start devolve form com erro.
     */
    @Test
    void proposeMeeting_endBeforeStart_returnsError() throws Exception {
        mockMvc.perform(post("/meetings/new")
                        .with(user("alice").roles("USER"))
                        .with(csrf())
                        .param("title", "Bad Meeting")
                        .param("start", "2026-06-01T11:00")
                        .param("end",   "2026-06-01T10:00")
                        .param("invitees", ""))
                .andExpect(status().isOk())
                .andExpect(model().attributeExists("error"));
    }

    /**
     * Tarefa 3 — GET /ical/{token}.ics devolve conteúdo text/calendar.
     */
    @Test
    void icalFeed_validToken_returnsCalendar() throws Exception {
        User user = userRepository.findByUsername("alice").orElseThrow();
        mockMvc.perform(get("/ical/" + user.getIcalToken() + ".ics"))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith("text/calendar"));
    }

    /**
     * Tarefa 3 — GET /ical/{token}.ics com token inválido devolve 404.
     */
    @Test
    void icalFeed_invalidToken_returns404() throws Exception {
        mockMvc.perform(get("/ical/token-invalido.ics"))
                .andExpect(status().isNotFound());
    }
}