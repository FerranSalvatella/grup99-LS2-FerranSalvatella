package com.tecnocampus.LS2.protube_back.dto;

// The stats of one video of the logged user (GET /api/users/me/analytics)
public class VideoStatsResponse {

    private final Long videoId;
    private final String title;
    private final long views;
    private final long comments;
    private final long likes;

    public VideoStatsResponse(Long videoId, String title, long views, long comments, long likes) {
        this.videoId = videoId;
        this.title = title;
        this.views = views;
        this.comments = comments;
        this.likes = likes;
    }

    public Long getVideoId() {
        return videoId;
    }

    public String getTitle() {
        return title;
    }

    public long getViews() {
        return views;
    }

    public long getComments() {
        return comments;
    }

    public long getLikes() {
        return likes;
    }
}
