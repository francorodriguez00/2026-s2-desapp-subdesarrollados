package com.furbo.repository;

import com.furbo.config.TestcontainersConfig;
import com.furbo.model.Player;
import com.furbo.repository.specs.PlayerSpecs;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.context.annotation.Import;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Import(TestcontainersConfig.class)
class PlayerSpecsTest {

    @Autowired private PlayerRepository playerRepository;

    @Test
    void testFilters() {
        playerRepository.deleteAll();
        Player p1 = Player.builder().name("Lionel Messi").team("Barcelona").position("FW").league("PL").externalId(111L).build();
        Player p2 = Player.builder().name("Cristiano Ronaldo").team("Real Madrid").position("FW").league("PD").externalId(222L).build();

        playerRepository.saveAllAndFlush(List.of(p1, p2));

        assertThat(playerRepository.findAll(PlayerSpecs.withFilters("PL", null, null, null))).hasSize(1);
        assertThat(playerRepository.findAll(PlayerSpecs.withFilters(null, "Barcelona", null, null))).hasSize(1);
        assertThat(playerRepository.findAll(PlayerSpecs.withFilters(null, null, "FW", null))).hasSize(2);
        assertThat(playerRepository.findAll(PlayerSpecs.withFilters(null, null, null, "messi"))).hasSize(1);
        assertThat(playerRepository.findAll(PlayerSpecs.withFilters("PL", "BARCELONA", "FW", "MESSI"))).hasSize(1);
        assertThat(playerRepository.findAll(PlayerSpecs.withFilters(null, null, null, null))).hasSize(2);

        Player p3 = Player.builder().name("100%_val\\ue").team("Team").position("MF").league("SA").externalId(333L).build();
        playerRepository.saveAndFlush(p3);
        assertThat(playerRepository.findAll(PlayerSpecs.withFilters(null, null, null, "100%_val\\ue"))).hasSize(1);
    }
}
