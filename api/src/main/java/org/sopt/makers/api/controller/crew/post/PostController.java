package org.sopt.makers.api.controller.crew.post;

import static org.sopt.makers.api.controller.crew.post.PostSuccessCode.CREATE_POST;
import static org.sopt.makers.api.controller.crew.post.PostSuccessCode.GET_MUMU_HOME;
import static org.sopt.makers.api.controller.crew.post.PostSuccessCode.GET_MUMU_TEXT;
import static org.sopt.makers.api.controller.crew.post.PostSuccessCode.GET_POST;
import static org.sopt.makers.api.controller.crew.post.PostSuccessCode.GET_POSTS;
import static org.sopt.makers.api.controller.crew.post.PostSuccessCode.GET_POST_COUNT;
import static org.sopt.makers.api.controller.crew.post.PostSuccessCode.INCREASE_POST_VIEW_COUNT;
import static org.sopt.makers.api.controller.crew.post.PostSuccessCode.MENTION_POST_USERS;
import static org.sopt.makers.api.controller.crew.post.PostSuccessCode.REPORT_POST;
import static org.sopt.makers.api.controller.crew.post.PostSuccessCode.TOGGLE_POST_LIKE;
import static org.sopt.makers.api.controller.crew.post.PostSuccessCode.UPDATE_POST;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.sopt.makers.api.common.factory.ResponseFactory;
import org.sopt.makers.api.common.resolver.CurrentUserId;
import org.sopt.makers.api.controller.crew.post.dto.CreatePostRequest;
import org.sopt.makers.api.controller.crew.post.dto.CreatePostResponse;
import org.sopt.makers.api.controller.crew.post.dto.GetPostsRequest;
import org.sopt.makers.api.controller.crew.post.dto.MentionPostRequest;
import org.sopt.makers.api.controller.crew.post.dto.MumuHomeResponse;
import org.sopt.makers.api.controller.crew.post.dto.MumuTextResponse;
import org.sopt.makers.api.controller.crew.post.dto.PostCountResponse;
import org.sopt.makers.api.controller.crew.post.dto.PostDetailResponse;
import org.sopt.makers.api.controller.crew.post.dto.PostPageResponse;
import org.sopt.makers.api.controller.crew.post.dto.PostViewCountResponse;
import org.sopt.makers.api.controller.crew.post.dto.ReportPostResponse;
import org.sopt.makers.api.controller.crew.post.dto.TogglePostLikeResponse;
import org.sopt.makers.api.controller.crew.post.dto.UpdatePostRequest;
import org.sopt.makers.api.controller.crew.post.dto.UpdatePostResponse;
import org.sopt.makers.core.response.BaseResponse;
import org.sopt.makers.domain.playground.post.Post;
import org.sopt.makers.domain.playground.post.report.PostReport;
import org.sopt.makers.domain.playground.post.service.PostService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/post/v2")
@RequiredArgsConstructor
public class PostController implements PostApi {

  private final PostService postService;

  @Override
  @PostMapping
  @ResponseStatus(HttpStatus.CREATED)
  public ResponseEntity<BaseResponse<CreatePostResponse>> createPost(
      @Valid @RequestBody CreatePostRequest request, @CurrentUserId Long userId) {
    Post post = postService.createMeetingPost(request.toCommand(), userId);
    return ResponseFactory.typedSuccess(CREATE_POST, new CreatePostResponse(post.id()));
  }

  @Override
  @GetMapping
  public ResponseEntity<BaseResponse<PostPageResponse>> getPosts(
      @Valid @ModelAttribute GetPostsRequest request, @CurrentUserId Long userId) {
    return ResponseFactory.typedSuccess(
        GET_POSTS,
        PostPageResponse.from(
            postService.findMeetingPosts(
                request.meetingId(), userId, request.pageOrDefault(), request.takeOrDefault())));
  }

  @Override
  @GetMapping("/{postId}")
  public ResponseEntity<BaseResponse<PostDetailResponse>> getPost(
      @PathVariable Long postId, @CurrentUserId Long userId) {
    return ResponseFactory.typedSuccess(
        GET_POST, PostDetailResponse.from(postService.getMeetingPost(postId, userId)));
  }

  @Override
  @GetMapping("/count")
  public ResponseEntity<BaseResponse<PostCountResponse>> getPostCount(
      @RequestParam Long meetingId) {
    return ResponseFactory.typedSuccess(
        GET_POST_COUNT, new PostCountResponse(postService.countMeetingPosts(meetingId)));
  }

  @Override
  @PutMapping("/{postId}")
  public ResponseEntity<BaseResponse<UpdatePostResponse>> updatePost(
      @PathVariable Long postId,
      @Valid @RequestBody UpdatePostRequest request,
      @CurrentUserId Long userId) {
    return ResponseFactory.typedSuccess(
        UPDATE_POST,
        UpdatePostResponse.from(
            postService.updatePost(postId, request.toCommand(), userId).post()));
  }

  @Override
  @PostMapping("/{postId}/report")
  @ResponseStatus(HttpStatus.CREATED)
  public ResponseEntity<BaseResponse<ReportPostResponse>> reportPost(
      @PathVariable Long postId, @CurrentUserId Long userId) {
    PostReport report = postService.reportPost(postId, userId);
    return ResponseFactory.typedSuccess(REPORT_POST, new ReportPostResponse(report.id()));
  }

  @Override
  @PostMapping("/{postId}/like")
  @ResponseStatus(HttpStatus.CREATED)
  public ResponseEntity<BaseResponse<TogglePostLikeResponse>> togglePostLike(
      @PathVariable Long postId, @CurrentUserId Long userId) {
    return ResponseFactory.typedSuccess(
        TOGGLE_POST_LIKE, new TogglePostLikeResponse(postService.togglePostLike(postId, userId)));
  }

  @Override
  @PostMapping("/{postId}/views")
  public ResponseEntity<BaseResponse<PostViewCountResponse>> increaseViewCount(
      @PathVariable Long postId, @CurrentUserId Long userId) {
    return ResponseFactory.typedSuccess(
        INCREASE_POST_VIEW_COUNT,
        new PostViewCountResponse(postService.increaseViewCount(postId, userId)));
  }

  @Override
  @GetMapping("/mumu/home")
  public ResponseEntity<BaseResponse<MumuHomeResponse>> getMumuHome(@CurrentUserId Long userId) {
    return ResponseFactory.typedSuccess(
        GET_MUMU_HOME, MumuHomeResponse.from(postService.getMumuHome(userId)));
  }

  @Override
  @GetMapping("/mumuText")
  public ResponseEntity<BaseResponse<MumuTextResponse>> getMumuText() {
    return ResponseFactory.typedSuccess(
        GET_MUMU_TEXT, new MumuTextResponse(postService.getCurrentMumuText()));
  }

  @Override
  @PostMapping("/mention")
  public ResponseEntity<BaseResponse<Void>> mentionUsers(
      @Valid @RequestBody MentionPostRequest request, @CurrentUserId Long userId) {
    postService.mentionUsers(request.postId(), request.orgIds(), request.content(), userId);
    return ResponseFactory.typedSuccess(MENTION_POST_USERS);
  }

  @Override
  @DeleteMapping("/{postId}")
  public ResponseEntity<BaseResponse<Void>> deletePost(
      @PathVariable Long postId, @CurrentUserId Long userId) {
    postService.deleteMeetingPost(postId, userId);
    return ResponseFactory.typedSuccess(PostSuccessCode.DELETE_POST);
  }
}
