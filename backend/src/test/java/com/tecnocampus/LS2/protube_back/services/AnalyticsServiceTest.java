package com.tecnocampus.LS2.protube_back.services;

import com.tecnocampus.LS2.protube_back.dto.VideoStatsResponse;
import com.tecnocampus.LS2.protube_back.entity.User;
import com.tecnocampus.LS2.protube_back.entity.Video;
import com.tecnocampus.LS2.protube_back.repository.CommentLikeRepository;
import com.tecnocampus.LS2.protube_back.repository.CommentRepository;
import com.tecnocampus.LS2.protube_back.repository.UserRepository;
import com.tecnocampus.LS2.protube_back.repository.VideoRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

// PG-45: the stats (views, comments and likes) of the videos of the logged user
@ExtendWith(MockitoExtension.class)
class AnalyticsServiceTest {

    @Mock
    private VideoRepository videoRepository;

    @Mock
    private UserRepository userRepository;

    @Mock
    private CommentRepository commentRepository;

    @Mock
    private CommentLikeRepository commentLikeRepository;

    private AnalyticsService analyticsService;

    @BeforeEach
    void setUp() {
        analyticsService = new AnalyticsService(videoRepository, userRepository, commentRepository, commentLikeRepository);
        User lucia = new User();
        lucia.setUsername("lucia");
        lucia.setEmail("lucia@example.com");
        when(userRepository.findByEmail("lucia@example.com")).thenReturn(Optional.of(lucia));
    }

    @Test
    void shouldGiveTheViewsCommentsAndLikesOfMyVideo() {
        Video video = createVideo(3L, "My cat", 120);
        when(videoRepository.findByAuthorNameOrderByCreatedAtDescIdDesc("lucia")).thenReturn(List.of(video));
        when(commentRepository.countByVideoId(3L)).thenReturn(4L);
        when(commentLikeRepository.countByCommentVideoId(3L)).thenReturn(7L);

        List<VideoStatsResponse> stats = analyticsService.getMyAnalytics("lucia@example.com");

        assertEquals(1, stats.size());
        assertEquals(3L, stats.get(0).getVideoId());
        assertEquals("My cat", stats.get(0).getTitle());
        assertEquals(120, stats.get(0).getViews());
        assertEquals(4, stats.get(0).getComments());
        assertEquals(7, stats.get(0).getLikes());
    }

    @Test
    void shouldGiveTheStatsOfEachVideoInTheOrderOfTheRepository() {
        Video newVideo = createVideo(8L, "My dog", 5);
        Video oldVideo = createVideo(3L, "My cat", 120);
        when(videoRepository.findByAuthorNameOrderByCreatedAtDescIdDesc("lucia")).thenReturn(List.of(newVideo, oldVideo));
        when(commentRepository.countByVideoId(8L)).thenReturn(0L);
        when(commentRepository.countByVideoId(3L)).thenReturn(4L);
        when(commentLikeRepository.countByCommentVideoId(8L)).thenReturn(0L);
        when(commentLikeRepository.countByCommentVideoId(3L)).thenReturn(7L);

        List<VideoStatsResponse> stats = analyticsService.getMyAnalytics("lucia@example.com");

        assertEquals(List.of("My dog", "My cat"), stats.stream().map(VideoStatsResponse::getTitle).toList());
        assertEquals(5, stats.get(0).getViews());
        assertEquals(0, stats.get(0).getComments());
        assertEquals(120, stats.get(1).getViews());
        assertEquals(4, stats.get(1).getComments());
        assertEquals(7, stats.get(1).getLikes());
    }

    @Test
    void shouldGiveAnEmptyListWhenIHaveNoVideos() {
        when(videoRepository.findByAuthorNameOrderByCreatedAtDescIdDesc("lucia")).thenReturn(List.of());

        List<VideoStatsResponse> stats = analyticsService.getMyAnalytics("lucia@example.com");

        assertTrue(stats.isEmpty());
        verify(commentRepository, never()).countByVideoId(anyLong());
    }

    // Video has no setId (the database gives the id), so the test puts it by hand
    private Video createVideo(Long id, String title, long viewCount) {
        Video video = new Video();
        ReflectionTestUtils.setField(video, "id", id);
        video.setTitle(title);
        video.setAuthorName("lucia");
        video.setViewCount(viewCount);
        return video;
    }
}
