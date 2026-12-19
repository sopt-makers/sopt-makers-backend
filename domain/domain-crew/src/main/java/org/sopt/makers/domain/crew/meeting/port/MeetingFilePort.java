package org.sopt.makers.domain.crew.meeting.port;

import java.util.List;
import java.util.Map;
import org.sopt.makers.domain.crew.meeting.service.MeetingService;

public interface MeetingFilePort {
  String uploadApplicants(List<MeetingService.ApplyDetail> applicants);

  UploadForm uploadForm(String extension, String contentType);

  record UploadForm(String url, Map<String, String> fields) {}
}
