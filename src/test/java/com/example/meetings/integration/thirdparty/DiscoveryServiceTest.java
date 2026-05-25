package com.example.meetings.integration.thirdparty;

import com.example.meetings.discover.*;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

/**
 * Tarefa 2 — Integration test do DiscoveryService com providers mockados.
 * Testa a lógica de deduplicação e ordenação por data.
 */
class DiscoveryServiceTest {

    /**
     * Tarefa 2 — resultados de múltiplos providers são fundidos e ordenados por data.
     */
    @Test
    void search_mergesAndSortsByDate() {
        EventProvider p1 = mock(EventProvider.class);
        EventProvider p2 = mock(EventProvider.class);
        when(p1.isConfigured()).thenReturn(true);
        when(p2.isConfigured()).thenReturn(true);

        Instant later  = Instant.parse("2026-07-01T10:00:00Z");
        Instant earlier = Instant.parse("2026-06-01T10:00:00Z");

        when(p1.search("jazz")).thenReturn(List.of(
                new DiscoveredEvent("P1", "1", "Late Jazz", null, later, null, "http://a.com", null)));
        when(p2.search("jazz")).thenReturn(List.of(
                new DiscoveredEvent("P2", "2", "Early Jazz", null, earlier, null, "http://b.com", null)));

        DiscoveryService service = new DiscoveryService(List.of(p1, p2));
        List<DiscoveredEvent> results = service.search("jazz");

        assertEquals(2, results.size());
        assertTrue(results.get(0).start().isBefore(results.get(1).start()));
    }

    /**
     * Tarefa 2 — eventos com o mesmo URL são deduplicados.
     */
    @Test
    void search_duplicateUrls_deduped() {
        EventProvider p1 = mock(EventProvider.class);
        EventProvider p2 = mock(EventProvider.class);
        when(p1.isConfigured()).thenReturn(true);
        when(p2.isConfigured()).thenReturn(true);

        Instant t = Instant.parse("2026-06-01T10:00:00Z");
        DiscoveredEvent dup = new DiscoveredEvent("P1", "1", "Same", null, t, null, "http://same.com", null);

        when(p1.search("rock")).thenReturn(List.of(dup));
        when(p2.search("rock")).thenReturn(List.of(dup));

        DiscoveryService service = new DiscoveryService(List.of(p1, p2));
        assertEquals(1, service.search("rock").size());
    }

    /**
     * Tarefa 2 — provider não configurado é ignorado.
     */
    @Test
    void search_unconfiguredProvider_ignored() {
        EventProvider p = mock(EventProvider.class);
        when(p.isConfigured()).thenReturn(false);

        DiscoveryService service = new DiscoveryService(List.of(p));
        List<DiscoveredEvent> results = service.search("anything");

        assertTrue(results.isEmpty());
        verify(p, never()).search(any());
    }
}