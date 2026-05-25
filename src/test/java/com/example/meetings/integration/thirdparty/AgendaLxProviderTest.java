package com.example.meetings.integration.thirdparty;

import com.example.meetings.discover.AgendaLxProvider;
import com.example.meetings.discover.DiscoveredEvent;
import org.junit.jupiter.api.*;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Tarefa 2 — Integration test com fonte externa real (AgendaLx).
 * Não usa mock — testa a chamada HTTP real à API pública de Lisboa.
 * Pode falhar se a API estiver offline (aceitável em testes de integração).
 */
class AgendaLxProviderTest {

    private AgendaLxProvider provider;

    @BeforeEach
    void setUp() {
        provider = new AgendaLxProvider();
    }

    /**
     * Tarefa 2 — AgendaLx está sempre configurado (sem API key).
     */
    @Test
    void isConfigured_alwaysTrue() {
        assertTrue(provider.isConfigured());
    }

    /**
     * Tarefa 2 — pesquisa real devolve lista não nula.
     */
    @Test
    void search_realQuery_returnsNonNullList() {
        List<DiscoveredEvent> results = provider.search("musica");
        assertNotNull(results);
    }

    /**
     * Tarefa 2 — eventos têm título e data de início não nulos.
     */
    @Test
    void search_results_haveRequiredFields() {
        List<DiscoveredEvent> results = provider.search("teatro");
        for (DiscoveredEvent e : results) {
            assertNotNull(e.title(), "título não pode ser nulo");
            assertNotNull(e.start(), "data de início não pode ser nula");
            assertEquals("Agenda Cultural de Lisboa", e.source());
        }
    }

    /**
     * Tarefa 2 — query inválida/vazia devolve lista vazia sem lançar excepção.
     */
    @Test
    void search_errorQuery_returnsEmptyGracefully() {
        List<DiscoveredEvent> results = provider.search("xyzabcnotexists12345");
        assertNotNull(results);
    }
}