package com.example.meetings.integration.db;

import com.example.meetings.model.*;
import com.example.meetings.repository.*;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;

import java.time.Instant;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Tarefa 4 — Integration tests com base de dados H2 real (não produção).
 * @DataJpaTest carrega só a camada JPA com H2 em memória.
 */
@DataJpaTest
class MeetingRepositoryTest {

    @Autowired MeetingRepository meetingRepository;
    @Autowired UserRepository userRepository;
    @Autowired MeetingParticipantRepository participantRepository;

    private User alice;
    private User bob;
    private Instant start;
    private Instant end;

    @BeforeEach
    void setUp() {
        alice = userRepository.save(new User("alice", "a@test.com", "hash"));
        bob   = userRepository.save(new User("bob",   "b@test.com", "hash"));
        start = Instant.parse("2026-06-01T10:00:00Z");
        end   = Instant.parse("2026-06-01T11:00:00Z");
    }

    /**
     * Tarefa 4 — reunião guardada aparece no calendário do organizador.
     */
    @Test
    void findCalendarMeetings_includesOrganizerMeeting() {
        Meeting m = meetingRepository.save(new Meeting("Sync", null, start, end, alice));
        m.addParticipant(participantRepository.save(
                new MeetingParticipant(m, alice, InviteStatus.ACCEPTED)));

        List<Meeting> calendar = meetingRepository.findCalendarMeetings(alice);
        assertTrue(calendar.stream().anyMatch(x -> x.getTitle().equals("Sync")));
    }

    /**
     * Tarefa 4 — convite declinado não aparece no calendário do convidado.
     */
    @Test
    void findCalendarMeetings_excludesDeclinedInvite() {
        Meeting m = meetingRepository.save(new Meeting("Private", null, start, end, alice));
        m.addParticipant(participantRepository.save(
                new MeetingParticipant(m, bob, InviteStatus.DECLINED)));

        List<Meeting> calendar = meetingRepository.findCalendarMeetings(bob);
        assertTrue(calendar.stream().noneMatch(x -> x.getTitle().equals("Private")));
    }

    /**
     * Tarefa 4 — findOverlapping detecta sobreposição de horário.
     */
    @Test
    void findOverlapping_detectsConflict() {
        Meeting m = meetingRepository.save(new Meeting("Conflict", null, start, end, alice));
        m.addParticipant(participantRepository.save(
                new MeetingParticipant(m, alice, InviteStatus.ACCEPTED)));

        Instant overlapStart = start.minusSeconds(1800);
        Instant overlapEnd   = end.minusSeconds(1800);
        List<Meeting> overlapping = meetingRepository.findOverlapping(alice, overlapStart, overlapEnd);

        assertFalse(overlapping.isEmpty());
    }

    /**
     * Tarefa 4 — reunião não confirmada (PENDING) aparece como tentative.
     */
    @Test
    void meeting_withPendingParticipant_isNotConfirmed() {
        Meeting m = meetingRepository.save(new Meeting("Tentative", null, start, end, alice));
        m.addParticipant(participantRepository.save(
                new MeetingParticipant(m, alice, InviteStatus.ACCEPTED)));
        m.addParticipant(participantRepository.save(
                new MeetingParticipant(m, bob, InviteStatus.PENDING)));

        assertFalse(m.isConfirmed());
    }
}