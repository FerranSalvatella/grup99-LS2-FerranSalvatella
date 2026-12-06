package com.tecnocampus.LS2.protube_back.dto;

// Answer of POST and DELETE /api/comments/{id}/like: the new number of likes and if the logged user likes it
public class LikeResponse {

    private final long likeCount;
    private final boolean likedByMe;

    public LikeResponse(long likeCount, boolean likedByMe) {
        this.likeCount = likeCount;
        this.likedByMe = likedByMe;
    }

    public long getLikeCount() {
        return likeCount;
    }

    public boolean isLikedByMe() {
        return likedByMe;
    }
}
