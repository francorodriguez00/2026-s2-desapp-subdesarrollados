package com.furbo.repository;

import com.furbo.config.TestcontainersConfig;
import com.furbo.model.PlayerMatchReview;
import com.furbo.model.ReviewStatus;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.context.annotation.Import;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Import(TestcontainersConfig.class)
class PlayerMatchReviewRepositoryTest {

    @Autowired
    private PlayerMatchReviewRepository reviewRepository;

    @Test
    void saveAndFindReviews() {
        PlayerMatchReview review = PlayerMatchReview.builder()
                .source("WHOSCORED")
                .externalId("123")
                .candidatePlayerId(1L)
                .status(ReviewStatus.PENDING)
                .build();

        reviewRepository.save(review);

        var pending = reviewRepository.findPendingBySourceAndExternalId("WHOSCORED", "123");
        assertThat(pending).hasSize(1);
    }
}
