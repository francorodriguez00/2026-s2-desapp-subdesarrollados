package com.furbo.unit.service.matching;

import com.furbo.model.PlayerSourceId;
import com.furbo.service.matching.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class PlayerLinkResolverTest {

    @Mock
    private PlayerMatchingPersister persister;

    @Mock
    private PlayerMatcherService matcherService;

    private PlayerLinkResolver resolver;

    @BeforeEach
    void setUp() {
        resolver = new PlayerLinkResolver(persister, matcherService);
    }

    @Test
    void resolve_alreadyLinked_returnsAlreadyLinkedOutcome() {
        PlayerSourceId sourceId = new PlayerSourceId();
        sourceId.setPlayerId(1L);
        when(persister.findExisting("WHOSCORED", "123")).thenReturn(Optional.of(sourceId));

        MatchContext ctx = new MatchContext(null, null, null, null, null, null);
        WhoScoredPlayerRef ref = new WhoScoredPlayerRef("123", "Messi", "Lionel", "Messi", List.of("Barcelona"), List.of(1), "FW");

        LinkOutcome outcome = resolver.resolve("123", ref, null, ctx);

        assertEquals(LinkOutcome.Type.ALREADY_LINKED, outcome.getOutcome());
        assertEquals(1L, outcome.getPlayerId());
    }
}
