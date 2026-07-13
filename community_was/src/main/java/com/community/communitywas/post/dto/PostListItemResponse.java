package com.community.communitywas.post.dto;

import com.community.communitywas.post.entity.Post;

import java.time.LocalDateTime;

public record PostListItemResponse(Long postId, String title, String nickname, LocalDateTime createdAt) {

    public static PostListItemResponse from(Post post) {
        return new PostListItemResponse(post.getId(), post.getTitle(), post.getUser().getNickname(), post.getCreatedAt());
    }
}
