package org.sopt.makers.domain.crew.meeting.service;

import java.util.*;
import lombok.RequiredArgsConstructor;
import org.sopt.makers.domain.crew.meeting.exception.*;
import org.sopt.makers.domain.crew.meeting.port.MeetingFilePort;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class MeetingFileService {
  private final MeetingFilePort files;
  private final MeetingService meetings;

  public String csv(Long id, Long userId, String order) {
    return files.uploadApplicants(meetings.csvApplicants(id, userId, order));
  }

  public MeetingFilePort.UploadForm uploadForm(String type) {
    String ext = type.split(";", 2)[0].strip().toLowerCase(Locale.ROOT);
    if (ext.startsWith("image/")) ext = ext.substring(6);
    if (!Set.of("jpg", "jpeg", "png", "gif", "webp").contains(ext))
      throw new MeetingException(MeetingFailure.INVALID_MEETING_VALUE);
    return files.uploadForm(ext, "image/" + (ext.equals("jpg") ? "jpeg" : ext));
  }
}
