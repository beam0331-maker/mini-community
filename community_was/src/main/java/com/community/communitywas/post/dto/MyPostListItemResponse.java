package com.community.communitywas.post.dto;

import com.community.communitywas.post.entity.Post;

import java.time.LocalDateTime;

public record MyPostListItemResponse(Long postId, String title, LocalDateTime createdAt) {

    public static MyPostListItemResponse from(Post post) {
        return new MyPostListItemResponse(post.getId(), post.getTitle(), post.getCreatedAt());
    }
}
