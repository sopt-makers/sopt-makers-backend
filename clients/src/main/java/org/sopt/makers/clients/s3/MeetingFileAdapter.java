package org.sopt.makers.clients.s3;

import java.nio.charset.StandardCharsets;
import java.time.*;
import java.time.format.DateTimeFormatter;
import java.util.*;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import lombok.RequiredArgsConstructor;
import org.sopt.makers.clients.s3.exception.*;
import org.sopt.makers.domain.crew.meeting.port.MeetingFilePort;
import org.sopt.makers.domain.crew.meeting.service.MeetingService;
import org.springframework.stereotype.Component;
import software.amazon.awssdk.auth.credentials.*;
import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.presigner.S3Presigner;
import tools.jackson.databind.ObjectMapper;

@Component
@RequiredArgsConstructor
public class MeetingFileAdapter implements MeetingFilePort {
  private final S3Client client;
  private final AwsCredentialsProvider credentialsProvider;
  private final S3Presigner signer;
  private final S3Property property;
  private final ObjectMapper mapper;
  private final Clock clock;
  private static final Duration TTL = Duration.ofMinutes(10);

  @Override
  public String uploadApplicants(List<MeetingService.ApplyDetail> applicants) {
    String key = property.baseDir() + "private/meeting-applicants/" + UUID.randomUUID() + ".csv";
    try {
      client.putObject(
          b ->
              b.bucket(property.bucket())
                  .key(key)
                  .contentType("text/csv; charset=UTF-8")
                  .contentDisposition("attachment; filename=applicants.csv"),
          RequestBody.fromBytes(csv(applicants)));
      return signer
          .presignGetObject(
              b ->
                  b.signatureDuration(TTL)
                      .getObjectRequest(g -> g.bucket(property.bucket()).key(key)))
          .url()
          .toString();
    } catch (RuntimeException e) {
      throw new S3Exception(S3Failure.FILE_UPLOAD_FAILED);
    }
  }

  static byte[] csv(List<MeetingService.ApplyDetail> rows) {
    StringBuilder csv = new StringBuilder("\uFEFF");
    CrewCsv.row(csv, "이름", "최근 활동 파트", "최근 활동 기수", "전화번호", "신청 날짜 및 시간", "신청 상태");
    var formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
    for (var row : rows) {
      var u = row.user();
      var a = u.findLatestActivity();
      var apply = row.apply();
      CrewCsv.row(
          csv,
          CrewCsv.text(u.name(), false),
          a.map(v -> v.part()).map(p -> p.getName()).orElse(""),
          a.map(v -> String.valueOf(v.generation())).orElse(""),
          CrewCsv.text(u.phone(), true),
          apply.appliedDate().format(formatter),
          apply.status().getDescription());
    }
    return csv.toString().getBytes(StandardCharsets.UTF_8);
  }

  @Override
  public UploadForm uploadForm(String extension, String contentType) {
    return signForm(extension, contentType, credentialsProvider.resolveCredentials());
  }

  UploadForm signForm(String extension, String contentType, AwsCredentials credentials) {
    var now = clock.instant().atZone(ZoneOffset.UTC);
    String date = now.format(DateTimeFormatter.ofPattern("yyyyMMdd"));
    String region = property.region();
    String scope = date + "/" + region + "/s3/aws4_request";
    String key =
        property.baseDir()
            + "meeting/"
            + now.format(DateTimeFormatter.ofPattern("yyyy/MM/dd"))
            + "/"
            + UUID.randomUUID()
            + "."
            + extension;
    var fields = new LinkedHashMap<String, String>();
    fields.put("Content-Type", contentType);
    fields.put("key", key);
    fields.put("bucket", property.bucket());
    fields.put("X-Amz-Algorithm", "AWS4-HMAC-SHA256");
    fields.put("X-Amz-Credential", credentials.accessKeyId() + "/" + scope);
    fields.put("X-Amz-Date", now.format(DateTimeFormatter.ofPattern("yyyyMMdd'T'HHmmss'Z'")));
    if (credentials instanceof AwsSessionCredentials session)
      fields.put("X-Amz-Security-Token", session.sessionToken());
    List<Object> conditions = new ArrayList<>();
    fields.forEach(
        (k, v) ->
            conditions.add(Map.of(k.equals("Content-Type") ? k : k.toLowerCase(Locale.ROOT), v)));
    conditions.add(List.of("content-length-range", 1, 10485760));
    try {
      var policy =
          Map.of("expiration", now.plus(TTL).toInstant().toString(), "conditions", conditions);
      String encoded = Base64.getEncoder().encodeToString(mapper.writeValueAsBytes(policy));
      byte[] signingKey = ("AWS4" + credentials.secretAccessKey()).getBytes(StandardCharsets.UTF_8);
      for (String part : scope.split("/")) signingKey = hmac(signingKey, part);
      fields.put("Policy", encoded);
      fields.put("X-Amz-Signature", HexFormat.of().formatHex(hmac(signingKey, encoded)));
      return new UploadForm("https://s3." + region + ".amazonaws.com/" + property.bucket(), fields);
    } catch (java.security.GeneralSecurityException | tools.jackson.core.JacksonException e) {
      throw new S3Exception(S3Failure.FILE_UPLOAD_FAILED);
    }
  }

  private static byte[] hmac(byte[] key, String input)
      throws java.security.GeneralSecurityException {
    Mac mac = Mac.getInstance("HmacSHA256");
    mac.init(new SecretKeySpec(key, "HmacSHA256"));
    return mac.doFinal(input.getBytes(StandardCharsets.UTF_8));
  }
}
