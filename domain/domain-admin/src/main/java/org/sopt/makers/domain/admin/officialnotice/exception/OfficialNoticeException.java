package org.sopt.makers.domain.admin.officialnotice.exception;

import org.sopt.makers.core.exception.BaseException;

public class OfficialNoticeException extends BaseException {

  public OfficialNoticeException(OfficialNoticeFailure failure) {
    super(failure);
  }
}
