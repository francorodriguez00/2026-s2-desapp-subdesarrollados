package com.furbo.repository;

import com.furbo.config.TestcontainersConfig;
import com.furbo.model.PlayerQuote;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.context.annotation.Import;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Import(TestcontainersConfig.class)
public class PlayerQuoteRepositoryTest {

    @Autowired
    private PlayerQuoteRepository playerQuoteRepository;

    @Test
    void findByPlayerIdAndCalculatedAtBetweenOrderByCalculatedAtAscIdAsc_WorksCorrectly() {
        LocalDateTime t1 = LocalDateTime.of(2026, 1, 1, 10, 0);
        LocalDateTime t2 = LocalDateTime.of(2026, 1, 2, 10, 0);
        LocalDateTime t3 = LocalDateTime.of(2026, 1, 3, 10, 0);

        PlayerQuote q1 = PlayerQuote.builder().playerId(1L).price(BigDecimal.TEN).calculatedAt(t1).build();
        PlayerQuote q2 = PlayerQuote.builder().playerId(1L).price(BigDecimal.valueOf(20)).calculatedAt(t2).build();
        PlayerQuote q3 = PlayerQuote.builder().playerId(1L).price(BigDecimal.valueOf(30)).calculatedAt(t3).build();

        playerQuoteRepository.saveAll(List.of(q1, q2, q3));

        // Without limits (or full range)
        List<PlayerQuote> all = playerQuoteRepository.findByPlayerIdAndCalculatedAtBetweenOrderByCalculatedAtAscIdAsc(
            1L, LocalDateTime.of(1900, 1, 1, 0, 0), LocalDateTime.of(9999, 12, 31, 23, 59, 59)
        );
        assertThat(all).hasSize(3);

        // With from
        List<PlayerQuote> withFrom = playerQuoteRepository.findByPlayerIdAndCalculatedAtBetweenOrderByCalculatedAtAscIdAsc(
            1L, t2, LocalDateTime.of(9999, 12, 31, 23, 59, 59)
        );
        assertThat(withFrom).hasSize(2);

        // With to
        List<PlayerQuote> withTo = playerQuoteRepository.findByPlayerIdAndCalculatedAtBetweenOrderByCalculatedAtAscIdAsc(
            1L, LocalDateTime.of(1900, 1, 1, 0, 0), t2
        );
        assertThat(withTo).hasSize(2);

        // With both
        List<PlayerQuote> withBoth = playerQuoteRepository.findByPlayerIdAndCalculatedAtBetweenOrderByCalculatedAtAscIdAsc(
            1L, t1, t3
        );
        assertThat(withBoth).hasSize(3);
    }
}
