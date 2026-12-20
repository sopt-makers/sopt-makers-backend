package org.sopt.makers.storage.db.playground.sopmodam.adapter;

import static java.util.concurrent.TimeUnit.MILLISECONDS;
import static java.util.concurrent.TimeUnit.SECONDS;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.LocalDateTime;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeoutException;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.sopt.makers.domain.playground.sopmodam.SopmodamRound;
import org.sopt.makers.storage.db.playground.sopmodam.repository.SopmodamRoundJpaRepository;
import org.sopt.makers.storage.support.SopmodamJpaTestConfig;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.ContextConfiguration;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;

@DataJpaTest
@ContextConfiguration(classes = SopmodamJpaTestConfig.class)
@Import(SopmodamRoundRepositoryAdapter.class)
@Transactional(propagation = Propagation.NOT_SUPPORTED)
class SopmodamRoundLockTest {

  private static final LocalDateTime VOTE_END_AT = LocalDateTime.of(2026, 10, 15, 0, 0);

  @Autowired private SopmodamRoundRepositoryAdapter rounds;
  @Autowired private SopmodamRoundJpaRepository roundJpaRepository;
  @Autowired private PlatformTransactionManager transactionManager;

  @AfterEach
  void cleanUp() {
    roundJpaRepository.deleteAll();
  }

  @Test
  @DisplayName("회차를 잠근 트랜잭션이 끝나기 전에는 다른 트랜잭션이 같은 회차를 잠그지 못한다")
  void findByIdForUpdate() throws Exception {
    Long roundId =
        rounds
            .save(
                SopmodamRound.create(
                    37,
                    "회차",
                    VOTE_END_AT.minusDays(5),
                    VOTE_END_AT,
                    VOTE_END_AT.plusDays(20),
                    null))
            .id();
    TransactionTemplate transaction = new TransactionTemplate(transactionManager);
    CountDownLatch locked = new CountDownLatch(1);
    CountDownLatch release = new CountDownLatch(1);
    ExecutorService executor = Executors.newFixedThreadPool(2);

    try {
      Future<?> first =
          executor.submit(
              () ->
                  transaction.executeWithoutResult(
                      status -> {
                        rounds.findByIdForUpdate(roundId);
                        locked.countDown();
                        awaitQuietly(release);
                      }));
      assertThat(locked.await(5, SECONDS)).isTrue();

      Future<?> second =
          executor.submit(
              () -> transaction.executeWithoutResult(status -> rounds.findByIdForUpdate(roundId)));
      assertThatThrownBy(() -> second.get(300, MILLISECONDS)).isInstanceOf(TimeoutException.class);

      release.countDown();
      first.get(5, SECONDS);
      second.get(5, SECONDS);
    } finally {
      release.countDown();
      executor.shutdownNow();
    }
  }

  private static void awaitQuietly(CountDownLatch latch) {
    try {
      latch.await(5, SECONDS);
    } catch (InterruptedException exception) {
      Thread.currentThread().interrupt();
    }
  }
}
