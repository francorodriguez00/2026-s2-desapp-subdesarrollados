package com.furbo.repository;

import com.furbo.config.TestcontainersConfig;
import com.furbo.model.Trade;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.context.annotation.Import;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Import(TestcontainersConfig.class)
class TradeRepositoryTest {

    @Autowired
    private TradeRepository tradeRepository;

    @Test
    void sumVolumeTotal_andQueriesWork() {
        Trade t1 = new Trade();
        t1.setBuyerOrderId(1L);
        t1.setSellerOrderId(2L);
        t1.setPlayerId(1L);
        t1.setPrice(BigDecimal.valueOf(10));
        t1.setQuantity(2);
        t1.setCommissionBuyer(BigDecimal.ZERO);
        t1.setCommissionSeller(BigDecimal.ZERO);
        t1.setCreatedAt(LocalDateTime.now());

        Trade t2 = new Trade();
        t2.setBuyerOrderId(3L);
        t2.setSellerOrderId(4L);
        t2.setPlayerId(2L);
        t2.setPrice(BigDecimal.valueOf(20));
        t2.setQuantity(1);
        t2.setCommissionBuyer(BigDecimal.ZERO);
        t2.setCommissionSeller(BigDecimal.ZERO);
        t2.setCreatedAt(LocalDateTime.now());

        tradeRepository.save(t1);
        tradeRepository.save(t2);

        BigDecimal volume = tradeRepository.sumVolumeTotal();
        assertThat(volume).isEqualByComparingTo(BigDecimal.valueOf(40));
    }
}
