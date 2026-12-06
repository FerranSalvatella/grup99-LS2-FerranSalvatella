package com.tecnocampus.LS2.protube_back.services;

import com.tecnocampus.LS2.protube_back.dto.CommentResponse;
import com.tecnocampus.LS2.protube_back.dto.LikeResponse;
import com.tecnocampus.LS2.protube_back.entity.Comment;
import com.tecnocampus.LS2.protube_back.entity.CommentLike;
import com.tecnocampus.LS2.protube_back.entity.User;
import com.tecnocampus.LS2.protube_back.entity.Video;
import com.tecnocampus.LS2.protube_back.repository.CommentLikeRepository;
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
    private final CommentLikeRepository commentLikeRepository;

    public CommentService(CommentRepository commentRepository,
                          VideoRepository videoRepository,
                          UserRepository userRepository,
                          CommentLikeRepository commentLikeRepository) {
        this.commentRepository = commentRepository;
        this.videoRepository = videoRepository;
        this.userRepository = userRepository;
        this.commentLikeRepository = commentLikeRepository;
    }

    public List<CommentResponse> getComments(Long videoId) {
        return getComments(videoId, null);
    }

    // loggedEmail is null when the user is a visitor
    public List<CommentResponse> getComments(Long videoId, String loggedEmail) {
        findVideo(videoId);

        User loggedUser = null;
        if (loggedEmail != null) {
            loggedUser = findAuthor(loggedEmail);
        }

        List<Comment> comments = commentRepository.findByVideoIdAndParentIsNullOrderByCreatedAtDescIdDesc(videoId);
        List<CommentResponse> responses = new ArrayList<>();

        for (Comment comment : comments) {
            List<Comment> replies = commentRepository.findByParentIdOrderByCreatedAtAscIdAsc(comment.getId());
            List<CommentResponse> replyResponses = new ArrayList<>();
            for (Comment reply : replies) {
                replyResponses.add(convertToResponseWithLikes(reply, new ArrayList<>(), loggedUser));
            }

            responses.add(convertToResponseWithLikes(comment, replyResponses, loggedUser));
        }

        return responses;
    }

    public LikeResponse likeComment(Long commentId, String userEmail) {
        Comment comment = findComment(commentId);
        User user = findAuthor(userEmail);

        Optional<CommentLike> foundLike = commentLikeRepository.findByCommentAndUser(comment, user);
        if (foundLike.isEmpty()) {
            commentLikeRepository.save(new CommentLike(user, comment));
        }

        return new LikeResponse(commentLikeRepository.countByComment(comment), true);
    }

    public LikeResponse unlikeComment(Long commentId, String userEmail) {
        Comment comment = findComment(commentId);
        User user = findAuthor(userEmail);

        Optional<CommentLike> foundLike = commentLikeRepository.findByCommentAndUser(comment, user);
        if (foundLike.isPresent()) {
            commentLikeRepository.delete(foundLike.get());
        }

        return new LikeResponse(commentLikeRepository.countByComment(comment), false);
    }

    public CommentResponse addComment(Long videoId, String text, String authorEmail) {
        String cleanText = validateText(text);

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

    public CommentResponse addReply(Long commentId, String text, String authorEmail) {
        String cleanText = validateText(text);

        Comment comment = findComment(commentId);

        // Only one level of replies: an answer to a reply goes under the first comment
        Comment firstComment = comment;
        if (comment.getParent() != null) {
            firstComment = comment.getParent();
        }

        User author = findAuthor(authorEmail);

        Comment reply = new Comment();
        reply.setText(cleanText);
        reply.setAuthor(author);
        reply.setVideo(firstComment.getVideo());
        reply.setParent(firstComment);
        reply.setCreatedAt(LocalDateTime.now());
        Comment savedReply = commentRepository.save(reply);

        return convertToResponse(savedReply);
    }

    private String validateText(String text) {
        if (text == null || text.isBlank()) {
            throw new InvalidCommentException("The comment cannot be empty");
        }

        String cleanText = text.trim();
        if (cleanText.length() > Comment.MAX_TEXT_LENGTH) {
            throw new InvalidCommentException(
                    "The comment is too long (max " + Comment.MAX_TEXT_LENGTH + " characters)");
        }
        return cleanText;
    }

    private Comment findComment(Long commentId) {
        Optional<Comment> foundComment = commentRepository.findById(commentId);
        if (foundComment.isEmpty()) {
            throw new CommentNotFoundException(commentId);
        }
        return foundComment.get();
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

    // loggedUser is null for a visitor, so likedByMe is false
    private CommentResponse convertToResponseWithLikes(Comment comment, List<CommentResponse> replies,
                                                       User loggedUser) {
        long likeCount = commentLikeRepository.countByComment(comment);
        boolean likedByMe = false;
        if (loggedUser != null) {
            likedByMe = commentLikeRepository.findByCommentAndUser(comment, loggedUser).isPresent();
        }

        return new CommentResponse(
                comment.getId(),
                comment.getText(),
                comment.getAuthor().getUsername(),
                comment.getCreatedAt(),
                replies,
                likeCount,
                likedByMe);
    }

    private CommentResponse convertToResponse(Comment comment) {
        String authorName = comment.getAuthor().getUsername();
        return new CommentResponse(comment.getId(), comment.getText(), authorName, comment.getCreatedAt());
    }
}
