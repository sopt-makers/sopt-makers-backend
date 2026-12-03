package org.sopt.makers.domain.official.project;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import org.sopt.makers.domain.official.project.type.ProjectCategory;
import org.sopt.makers.domain.official.project.type.ProjectLinkType;
import org.sopt.makers.domain.official.project.type.ProjectMemberRole;
import org.sopt.makers.domain.official.project.type.ProjectPlatformType;
import org.sopt.makers.domain.official.project.type.ProjectServiceType;

public record ProjectDetail(
    Long id,
    String name,
    Integer generation,
    ProjectCategory category,
    List<ProjectServiceType> serviceType,
    String summary,
    String detail,
    String logoImage,
    String thumbnailImage,
    String projectImage,
    List<String> projectImages,
    boolean isFounding,
    boolean isAvailable,
    LocalDate startAt,
    LocalDate endAt,
    LocalDateTime uploadedAt,
    LocalDateTime updatedAt,
    List<ProjectLink> links,
    List<ProjectMember> members) {

  public List<ProjectPlatformType> platformTypes() {
    if (serviceType == null || !serviceType.contains(ProjectServiceType.APP)) {
      return List.of();
    }

    List<ProjectPlatformType> platforms = new ArrayList<>(2);
    if (hasPlatform(ProjectMemberRole.ANDROID, ProjectLinkType.GOOGLE_PLAYSTORE)) {
      platforms.add(ProjectPlatformType.ANDROID);
    }
    if (hasPlatform(ProjectMemberRole.IOS, ProjectLinkType.APP_STORE)) {
      platforms.add(ProjectPlatformType.IOS);
    }
    return List.copyOf(platforms);
  }

  private boolean hasPlatform(ProjectMemberRole role, ProjectLinkType linkType) {
    return (members != null && members.stream().anyMatch(member -> member.role() == role))
        || (links != null
            && links.stream()
                .anyMatch(
                    link ->
                        link.linkType() == linkType
                            && link.linkUrl() != null
                            && !link.linkUrl().isBlank()));
  }

  public record ProjectLink(ProjectLinkType linkType, String linkUrl) {}

  public record ProjectMember(String name, ProjectMemberRole role, String description) {}
}
