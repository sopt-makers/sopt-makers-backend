package org.sopt.makers.clients.s3;

import static org.assertj.core.api.Assertions.assertThat;

import java.nio.charset.StandardCharsets;
import java.time.*;
import java.util.*;
import org.junit.jupiter.api.Test;
import org.sopt.makers.domain.crew.meeting.*;
import org.sopt.makers.domain.crew.meeting.service.MeetingService;
import software.amazon.awssdk.auth.credentials.AwsSessionCredentials;
import tools.jackson.databind.ObjectMapper;

class MeetingFileAdapterTest {
  @Test
  void 업로드_정책은_세션토큰과_파일키와_만료를_포함한다() {
    var mapper = new ObjectMapper();
    var adapter =
        new MeetingFileAdapter(
            null,
            null,
            null,
            new S3Property("sample", "ap-northeast-2", "test/"),
            mapper,
            Clock.fixed(Instant.parse("2026-08-01T15:00:00Z"), ZoneOffset.UTC));
    var form =
        adapter.signForm(
            "png", "image/png", AwsSessionCredentials.create("test", "secret", "token"));
    var fields = form.fields();
    var policy =
        new String(Base64.getDecoder().decode(fields.get("Policy")), StandardCharsets.UTF_8);
    assertThat(policy)
        .contains(
            "2026-08-01T15:10:00Z",
            "token",
            fields.get("key"),
            "image/png",
            "content-length-range");
    assertThat(fields.get("X-Amz-Signature")).matches("[a-f0-9]{64}");
  }

  @Test
  void 신청자_csv는_수식_주입을_막고_전화번호를_보존한다() {
    var user = new MeetingUser(1L, "=수식", null, "01012345678", List.of());
    var apply = MeetingApply.createApply(2L, 1L, "비공개", LocalDateTime.of(2026, 8, 2, 10, 15));
    var csv =
        new String(
            MeetingFileAdapter.csv(List.of(new MeetingService.ApplyDetail(apply, user))),
            StandardCharsets.UTF_8);
    assertThat(csv)
        .startsWith("\uFEFF")
        .contains("\t=수식", "\t01012345678", "2026-08-02 10:15:00", "대기")
        .doesNotContain("비공개");
  }
}
