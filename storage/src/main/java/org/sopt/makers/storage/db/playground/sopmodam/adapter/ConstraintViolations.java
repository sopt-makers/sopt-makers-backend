package org.sopt.makers.storage.db.playground.sopmodam.adapter;

import org.hibernate.exception.ConstraintViolationException;

final class ConstraintViolations {

  private ConstraintViolations() {}

  static boolean isViolated(Throwable exception, String constraintName) {
    for (Throwable cause = exception; cause != null; cause = cause.getCause()) {
      if (cause instanceof ConstraintViolationException violation) {
        // H2 는 스키마·인덱스 접미사를 붙여 돌려주므로 포함 여부로 비교한다
        String violated = violation.getConstraintName();
        return violated != null && violated.toLowerCase().contains(constraintName.toLowerCase());
      }
    }
    return false;
  }
}
