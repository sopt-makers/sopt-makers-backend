package org.sopt.makers.domain.admin.officialnotice.port;

import java.util.OptionalLong;

/** 공지 이미지 저장소(S3). 파일 이름과 허용 형식은 도메인이 정한다. */
public interface OfficialNoticeImageStoragePort {

  /** 브라우저가 직접 PUT할 업로드 URL을 만든다. Content-Type을 서명에 넣는다. */
  UploadUrl createUploadUrl(String fileName, String contentType);

  /** 업로드한 이미지 주소의 공통 앞부분. 끝에 파일 이름이 붙는다. */
  String imageUrlPrefix();

  /** 업로드된 이미지의 바이트 수. 파일이 없으면 empty. */
  OptionalLong findSize(String imageUrl);

  record UploadUrl(String uploadUrl, String imageUrl) {}
}
