package com.community.communitywas.post.controller;

import com.community.communitywas.common.response.ApiResponse;
import com.community.communitywas.common.response.PageResponse;
import com.community.communitywas.post.dto.MyPostListItemResponse;
import com.community.communitywas.post.dto.PostCreateRequest;
import com.community.communitywas.post.dto.PostCreateResponse;
import com.community.communitywas.post.dto.PostDetailResponse;
import com.community.communitywas.post.dto.PostListItemResponse;
import com.community.communitywas.post.service.PostService;
import com.community.communitywas.security.SecurityUtils;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RestController;

/**
 * API 명세서 v3.0 3.2 게시판 엔드포인트.
 */
@RestController
@RequiredArgsConstructor
public class PostController {

    private final PostService postService;

    @GetMapping("/api/posts")
    public ResponseEntity<ApiResponse<PageResponse<PostListItemResponse>>> list(
            @PageableDefault(size = 20, sort = "createdAt", direction = Sort.Direction.DESC) Pageable pageable) {
        return ResponseEntity.ok(ApiResponse.of(postService.listPosts(pageable)));
    }

    @GetMapping("/api/posts/{postId}")
    public ResponseEntity<ApiResponse<PostDetailResponse>> detail(@PathVariable Long postId) {
        return ResponseEntity.ok(ApiResponse.of(postService.getPost(postId)));
    }

    @PostMapping("/api/posts")
    public ResponseEntity<ApiResponse<PostCreateResponse>> create(
            @Valid @RequestBody PostCreateRequest request,
            @RequestHeader("Idempotency-Key") String idempotencyKey) {

        PostCreateResponse response = postService.createPost(SecurityUtils.currentUserId(), request, idempotencyKey);
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.of(response));
    }

    @GetMapping("/api/users/me/posts")
    public ResponseEntity<ApiResponse<PageResponse<MyPostListItemResponse>>> myPosts(
            @PageableDefault(size = 20, sort = "createdAt", direction = Sort.Direction.DESC) Pageable pageable) {
        PageResponse<MyPostListItemResponse> response = postService.myPosts(SecurityUtils.currentUserId(), pageable);
        return ResponseEntity.ok(ApiResponse.of(response));
    }
}
