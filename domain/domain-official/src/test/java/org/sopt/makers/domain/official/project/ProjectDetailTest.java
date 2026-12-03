package org.sopt.makers.domain.official.project;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.sopt.makers.domain.official.project.ProjectDetail.ProjectLink;
import org.sopt.makers.domain.official.project.ProjectDetail.ProjectMember;
import org.sopt.makers.domain.official.project.type.ProjectLinkType;
import org.sopt.makers.domain.official.project.type.ProjectMemberRole;
import org.sopt.makers.domain.official.project.type.ProjectPlatformType;
import org.sopt.makers.domain.official.project.type.ProjectServiceType;

class ProjectDetailTest {

  @Test
  @DisplayName("앱 프로젝트는 팀원 역할에 해당하는 플랫폼을 반환한다")
  void determinesPlatformsFromMemberRoles() {
    var app = List.of(ProjectServiceType.APP);
    var android = new ProjectMember("팀원", ProjectMemberRole.ANDROID, null);
    var ios = new ProjectMember("팀원", ProjectMemberRole.IOS, null);

    assertThat(detail(app, List.of(android), List.of()).platformTypes())
        .containsExactly(ProjectPlatformType.ANDROID);
    assertThat(detail(app, List.of(ios), List.of()).platformTypes())
        .containsExactly(ProjectPlatformType.IOS);
  }

  @Test
  @DisplayName("앱 프로젝트는 스토어 링크에 해당하는 플랫폼을 반환한다")
  void determinesPlatformsFromStoreLinks() {
    var app = List.of(ProjectServiceType.APP);
    var playStore = new ProjectLink(ProjectLinkType.GOOGLE_PLAYSTORE, "https://play.google.com");
    var appStore = new ProjectLink(ProjectLinkType.APP_STORE, "https://apps.apple.com");

    assertThat(detail(app, List.of(), List.of(playStore)).platformTypes())
        .containsExactly(ProjectPlatformType.ANDROID);
    assertThat(detail(app, List.of(), List.of(appStore)).platformTypes())
        .containsExactly(ProjectPlatformType.IOS);
  }

  @Test
  @DisplayName("역할과 링크가 겹쳐도 플랫폼은 Android, iOS 순서로 한 번씩 반환한다")
  void returnsDistinctPlatformsInOrder() {
    var services = List.of(ProjectServiceType.WEB, ProjectServiceType.APP);
    var members = List.of(new ProjectMember("팀원", ProjectMemberRole.IOS, null));
    var links =
        List.of(
            new ProjectLink(ProjectLinkType.APP_STORE, "https://apps.apple.com"),
            new ProjectLink(ProjectLinkType.GOOGLE_PLAYSTORE, "https://play.google.com"));

    var result = detail(services, members, links).platformTypes();

    assertThat(result).containsExactly(ProjectPlatformType.ANDROID, ProjectPlatformType.IOS);
  }

  @Test
  @DisplayName("앱 프로젝트에 플랫폼을 식별할 역할이나 유효한 스토어 링크가 없으면 빈 목록을 반환한다")
  void returnsNoPlatformsWithoutEvidence() {
    var app = List.of(ProjectServiceType.APP);
    var links =
        List.of(
            new ProjectLink(ProjectLinkType.APP_STORE, " "),
            new ProjectLink(ProjectLinkType.GOOGLE_PLAYSTORE, null));

    assertThat(detail(app, List.of(), List.of()).platformTypes()).isEmpty();
    assertThat(detail(app, List.of(), links).platformTypes()).isEmpty();
  }

  @Test
  @DisplayName("웹 전용 프로젝트는 앱 역할과 스토어 링크가 있어도 플랫폼을 반환하지 않는다")
  void returnsNoPlatformsForWebProject() {
    var member = new ProjectMember("팀원", ProjectMemberRole.ANDROID, null);
    var link = new ProjectLink(ProjectLinkType.APP_STORE, "https://apps.apple.com");
    var webProject = detail(List.of(ProjectServiceType.WEB), List.of(member), List.of(link));

    assertThat(webProject.platformTypes()).isEmpty();
  }

  private static ProjectDetail detail(
      List<ProjectServiceType> services, List<ProjectMember> members, List<ProjectLink> links) {
    return new ProjectDetail(
        1L, "프로젝트", 39, null, services, null, null, null, null, null, List.of(), false, false, null,
        null, null, null, links, members);
  }
}
