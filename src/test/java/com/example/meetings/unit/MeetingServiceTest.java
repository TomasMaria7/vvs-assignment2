package com.example.meetings.unit;

import com.example.meetings.model.*;
import com.example.meetings.repository.*;
import com.example.meetings.service.MeetingService;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.*;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Instant;
import java.util.*;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

/**
 * Tarefa 1 — Unit tests da Business Logic.
 * MeetingService depende de MeetingRepository, MeetingParticipantRepository e UserRepository.
 * Todos são mockados para isolar a lógica de negócio.
 */
@ExtendWith(MockitoExtension.class)
class MeetingServiceTest {

    @Mock MeetingRepository meetingRepository;
    @Mock MeetingParticipantRepository participantRepository;
    @Mock UserRepository userRepository;

    @InjectMocks MeetingService meetingService;

    private User organizer;
    private User invitee;
    private Instant start;
    private Instant end;

    @BeforeEach
    void setUp() {
        organizer = new User("alice", "alice@test.com", "hash");
        invitee   = new User("bob",   "bob@test.com",   "hash");
        start = Instant.parse("2026-06-01T10:00:00Z");
        end   = Instant.parse("2026-06-01T11:00:00Z");
    }

    /**
     * Tarefa 1 — Unit test: propor reunião com dados válidos guarda e devolve a reunião.
     */
    @Test
    void propose_validMeeting_savesCalled() {
        when(userRepository.findByUsername("bob"))
                .thenReturn(Optional.of(invitee));
        Meeting saved = new Meeting("Standup", null, start, end, organizer);
        when(meetingRepository.save(any())).thenReturn(saved);

        Meeting result = meetingService.propose(
                organizer, "Standup", null, start, end, List.of("bob"));

        assertNotNull(result);
        assertEquals("Standup", result.getTitle());
        verify(meetingRepository, times(1)).save(any(Meeting.class));
    }

    /**
     * Tarefa 1 — Unit test: end antes de start lança IllegalArgumentException.
     */
    @Test
    void propose_endBeforeStart_throwsException() {
        assertThrows(IllegalArgumentException.class, () ->
                meetingService.propose(organizer, "Bad", null, end, start, List.of()));
    }

    /**
     * Tarefa 1 — Unit test: convidar username desconhecido lança IllegalArgumentException.
     */
    @Test
    void propose_unknownInvitee_throwsException() {
        when(userRepository.findByUsername("unknown"))
                .thenReturn(Optional.empty());

        assertThrows(IllegalArgumentException.class, () ->
                meetingService.propose(organizer, "Meeting", null, start, end, List.of("unknown")));
    }

    /**
     * Tarefa 1 — Unit test: organizador auto-aceita (não aparece como PENDING).
     */
    @Test
    void propose_organizerAutoAccepts() {
        when(meetingRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        Meeting result = meetingService.propose(
                organizer, "Solo", null, start, end, List.of());

        boolean organizerAccepted = result.getParticipants().stream()
                .anyMatch(p -> p.getUser().equals(organizer)
                        && p.getStatus() == InviteStatus.ACCEPTED);
        assertTrue(organizerAccepted);
    }

    /**
     * Tarefa 1 — Unit test: duplicados na lista de convidados são ignorados.
     */
    @Test
    void propose_duplicateInvitees_ignoredSilently() {
        when(userRepository.findByUsername("bob")).thenReturn(Optional.of(invitee));
        when(meetingRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        Meeting result = meetingService.propose(
                organizer, "Dup", null, start, end, List.of("bob", "bob"));

        long bobCount = result.getParticipants().stream()
                .filter(p -> p.getUser().equals(invitee)).count();
        assertEquals(1, bobCount);
    }

    /**
     * Tarefa 1 — Unit test: respond com ACCEPTED actualiza o estado.
     */
    @Test
    void respond_accepted_updatesStatus() {
        MeetingParticipant participant = new MeetingParticipant(
                new Meeting("M", null, start, end, organizer), invitee, InviteStatus.PENDING);
        when(participantRepository.findByMeetingIdAndUserId(1L, invitee.getId()))
                .thenReturn(Optional.of(participant));

        meetingService.respond(1L, invitee, InviteStatus.ACCEPTED);

        assertEquals(InviteStatus.ACCEPTED, participant.getStatus());
    }

    /**
     * Tarefa 1 — Unit test: respond com status inválido lança excepção.
     */
    @Test
    void respond_pendingStatus_throwsException() {
        assertThrows(IllegalArgumentException.class, () ->
                meetingService.respond(1L, invitee, InviteStatus.PENDING));
    }

    /**
     * Tarefa 1 — Unit test: copyFromDiscovered sem end define duração de 2 horas.
     */
    @Test
    void copyFromDiscovered_noEnd_defaultsTwoHours() {
        var event = new com.example.meetings.discover.DiscoveredEvent(
                "Test", "1", "Concert", null, start, null, null, null);
        when(meetingRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        Meeting result = meetingService.copyFromDiscovered(organizer, event);

        assertEquals(start.plusSeconds(7200), result.getEndTime());
    }
}