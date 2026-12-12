package org.sopt.makers.domain.playground.sopmodam.exception;

import org.sopt.makers.core.exception.BaseException;

public class SopmodamException extends BaseException {

  public SopmodamException(SopmodamFailure failure) {
    super(failure);
  }
}
