package com.tecnocampus.LS2.protube_back.services;

import com.tecnocampus.LS2.protube_back.dto.VideoStatsResponse;
import com.tecnocampus.LS2.protube_back.entity.User;
import com.tecnocampus.LS2.protube_back.entity.Video;
import com.tecnocampus.LS2.protube_back.repository.CommentLikeRepository;
import com.tecnocampus.LS2.protube_back.repository.CommentRepository;
import com.tecnocampus.LS2.protube_back.repository.UserRepository;
import com.tecnocampus.LS2.protube_back.repository.VideoRepository;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

@Service
public class AnalyticsService {

    private final VideoRepository videoRepository;
    private final UserRepository userRepository;
    private final CommentRepository commentRepository;
    private final CommentLikeRepository commentLikeRepository;

    public AnalyticsService(VideoRepository videoRepository,
                            UserRepository userRepository,
                            CommentRepository commentRepository,
                            CommentLikeRepository commentLikeRepository) {
        this.videoRepository = videoRepository;
        this.userRepository = userRepository;
        this.commentRepository = commentRepository;
        this.commentLikeRepository = commentLikeRepository;
    }

    public List<VideoStatsResponse> getMyAnalytics(String userEmail) {
        Optional<User> foundUser = userRepository.findByEmail(userEmail);
        if (foundUser.isEmpty()) {
            throw new IllegalStateException("The logged user does not exist");
        }
        User user = foundUser.get();

        // The repository already gives the newest video first
        List<Video> videos = videoRepository.findByAuthorNameOrderByCreatedAtDescIdDesc(user.getUsername());
        List<VideoStatsResponse> stats = new ArrayList<>();

        for (Video video : videos) {
            long comments = commentRepository.countByVideoId(video.getId());
            long likes = commentLikeRepository.countByCommentVideoId(video.getId());
            stats.add(new VideoStatsResponse(video.getId(), video.getTitle(), video.getViewCount(), comments, likes));
        }

        return stats;
    }
}
