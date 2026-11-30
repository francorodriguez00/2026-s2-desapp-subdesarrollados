package com.furbo.repository;

import com.furbo.config.TestcontainersConfig;
import com.furbo.model.StrategyConfig;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.context.annotation.Import;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Import(TestcontainersConfig.class)
class StrategyConfigRepositoryTest {

    @Autowired
    private StrategyConfigRepository strategyConfigRepository;

    @Test
    void saveAndFindByActiveTrue() {
        StrategyConfig config = new StrategyConfig();
        config.setStrategyCode("TEST");
        config.setVersion(1);
        config.setActive(true);

        strategyConfigRepository.save(config);

        var active = strategyConfigRepository.findByActiveTrue();
        assertThat(active).isPresent();
        assertThat(active.get().getStrategyCode()).isEqualTo("TEST");
    }
}
