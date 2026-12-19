package org.sopt.makers.api.controller.app.notification.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import java.util.List;
import org.sopt.makers.domain.app.notification.service.OfficialNoticeMemberService.Members;

public record OfficialNoticeMembersResponse(
    @Schema(description = "읽은 멤버 수", example = "2") int readCount,
    @Schema(description = "안 읽은 멤버 수", example = "1") int unreadCount,
    @Schema(description = "읽은 멤버 목록. 없으면 빈 배열") List<Member> readMembers,
    @Schema(description = "안 읽은 멤버 목록. 없으면 빈 배열") List<Member> unreadMembers) {

  public static OfficialNoticeMembersResponse from(Members members) {
    List<Member> readMembers = members.readMembers().stream().map(Member::of).toList();
    List<Member> unreadMembers = members.unreadMembers().stream().map(Member::of).toList();
    return new OfficialNoticeMembersResponse(
        readMembers.size(), unreadMembers.size(), readMembers, unreadMembers);
  }

  public record Member(
      @Schema(description = "유저 아이디", example = "1") Long userId,
      @Schema(description = "이름. 유저 정보를 찾지 못하면 null", example = "김솝트", nullable = true) String name,
      @Schema(description = "프로필 이미지. 없으면 null", nullable = true) String profileImage,
      @Schema(description = "가장 최신 SOPT 활동의 파트. 없으면 null", example = "서버", nullable = true)
          String part) {

    private static Member of(
        org.sopt.makers.domain.app.notification.service.OfficialNoticeMemberService.Member member) {
      return new Member(member.userId(), member.name(), member.profileImage(), member.part());
    }
  }
}
