package com.furbo.repository;

import com.furbo.config.TestcontainersConfig;
import com.furbo.model.Player;
import com.furbo.model.PlayerSourceId;
import com.furbo.service.matching.LinkResult;
import com.furbo.service.matching.MatchOutcome;
import com.furbo.service.matching.PlayerMatchingPersister;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.context.annotation.Import;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Import({TestcontainersConfig.class, PlayerMatchingPersister.class})
class PlayerMatchingPersisterTest {

    @Autowired private PlayerMatchingPersister persister;
    @Autowired private PlayerRepository playerRepository;

    @Test
    void testLinkingAndReviews() {
        Player p1 = playerRepository.saveAndFlush(Player.builder().name("Lionel Messi").externalId(1L).build());

        LinkResult res1 = persister.link("ext-1", p1.getId(), "EXACT", 1.0, true);
        assertThat(res1).isEqualTo(LinkResult.CREATED);

        LinkResult res2 = persister.link("ext-1", p1.getId(), "EXACT", 1.0, true);
        assertThat(res2).isEqualTo(LinkResult.ALREADY_LINKED);

        Player p2 = playerRepository.saveAndFlush(Player.builder().name("Cristiano Ronaldo").externalId(2L).build());
        LinkResult res3 = persister.link("ext-2", p1.getId(), "EXACT", 1.0, true);
        assertThat(res3).isEqualTo(LinkResult.CONFLICT);

        Optional<PlayerSourceId> existing = persister.findExistingByPlayerId(p1.getId());
        assertThat(existing).isPresent();

        persister.saveReviews("WHOSCORED", "ext-2", List.of(new MatchOutcome.Review.Candidate(p2.getId(), 0.8, "Test reason")));
        persister.deleteReviews("WHOSCORED", "ext-2");
        persister.deletePendingReviews("WHOSCORED", "ext-2");
    }
}
