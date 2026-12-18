package org.sopt.makers.domain.playground.sopmodam;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.assertj.core.api.ThrowableAssert.ThrowingCallable;
import org.sopt.makers.domain.playground.sopmodam.exception.SopmodamException;
import org.sopt.makers.domain.playground.sopmodam.exception.SopmodamFailure;

public final class SopmodamAssertions {

  private SopmodamAssertions() {}

  public static void assertFailure(ThrowingCallable callable, SopmodamFailure failure) {
    assertThatThrownBy(callable)
        .isInstanceOfSatisfying(
            SopmodamException.class, e -> assertThat(e.getError()).isEqualTo(failure));
  }
}
