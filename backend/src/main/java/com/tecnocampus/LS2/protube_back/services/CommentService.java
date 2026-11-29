package com.tecnocampus.LS2.protube_back.services;

import com.tecnocampus.LS2.protube_back.dto.CommentResponse;
import com.tecnocampus.LS2.protube_back.entity.Comment;
import com.tecnocampus.LS2.protube_back.entity.User;
import com.tecnocampus.LS2.protube_back.entity.Video;
import com.tecnocampus.LS2.protube_back.repository.CommentRepository;
import com.tecnocampus.LS2.protube_back.repository.UserRepository;
import com.tecnocampus.LS2.protube_back.repository.VideoRepository;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

@Service
public class CommentService {

    private final CommentRepository commentRepository;
    private final VideoRepository videoRepository;
    private final UserRepository userRepository;

    public CommentService(CommentRepository commentRepository,
                          VideoRepository videoRepository,
                          UserRepository userRepository) {
        this.commentRepository = commentRepository;
        this.videoRepository = videoRepository;
        this.userRepository = userRepository;
    }

    public List<CommentResponse> getComments(Long videoId) {
        findVideo(videoId);

        // The repository already gives the comments from the newest to the oldest
        List<Comment> comments = commentRepository.findByVideoIdOrderByCreatedAtDescIdDesc(videoId);
        List<CommentResponse> responses = new ArrayList<>();

        for (Comment comment : comments) {
            responses.add(convertToResponse(comment));
        }

        return responses;
    }

    public CommentResponse addComment(Long videoId, String text, String authorEmail) {
        if (text == null || text.isBlank()) {
            throw new InvalidCommentException("The comment cannot be empty");
        }

        String cleanText = text.trim();
        if (cleanText.length() > Comment.MAX_TEXT_LENGTH) {
            throw new InvalidCommentException(
                    "The comment is too long (max " + Comment.MAX_TEXT_LENGTH + " characters)");
        }

        Video video = findVideo(videoId);
        User author = findAuthor(authorEmail);

        Comment comment = new Comment();
        comment.setText(cleanText);
        comment.setAuthor(author);
        comment.setVideo(video);
        comment.setCreatedAt(LocalDateTime.now());
        Comment savedComment = commentRepository.save(comment);

        return convertToResponse(savedComment);
    }

    private Video findVideo(Long videoId) {
        Optional<Video> foundVideo = videoRepository.findById(videoId);
        if (foundVideo.isEmpty()) {
            throw new VideoNotFoundException(videoId);
        }
        return foundVideo.get();
    }

    private User findAuthor(String authorEmail) {
        Optional<User> foundAuthor = userRepository.findByEmail(authorEmail);
        if (foundAuthor.isEmpty()) {
            throw new IllegalStateException("The logged user does not exist");
        }
        return foundAuthor.get();
    }

    private CommentResponse convertToResponse(Comment comment) {
        String authorName = comment.getAuthor().getUsername();
        return new CommentResponse(comment.getId(), comment.getText(), authorName, comment.getCreatedAt());
    }
}
