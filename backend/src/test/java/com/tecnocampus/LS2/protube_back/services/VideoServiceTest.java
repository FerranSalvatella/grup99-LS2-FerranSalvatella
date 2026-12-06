package com.tecnocampus.LS2.protube_back.services;

import com.tecnocampus.LS2.protube_back.dto.VideoDetailResponse;
import com.tecnocampus.LS2.protube_back.dto.VideoResponse;
import com.tecnocampus.LS2.protube_back.entity.Video;
import com.tecnocampus.LS2.protube_back.repository.UserRepository;
import com.tecnocampus.LS2.protube_back.repository.VideoRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.when;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

@ExtendWith(MockitoExtension.class)
class VideoServiceTest {

    @Mock
    private VideoRepository videoRepository;

    // Needed since PG-42: VideoService checks who owns a video
    @Mock
    private UserRepository userRepository;

    @InjectMocks
    private VideoService videoService;

    @Test
    void shouldTurnEachVideoIntoAVideoResponse() {
        Video video = new Video();
        video.setTitle("Relaxing piano music");
        video.setThumbnailFileName("1.webp");
        video.setDuration(65.0);
        Pageable firstPage = PageRequest.of(0, 12, Sort.by("id"));
        when(videoRepository.findAll(firstPage)).thenReturn(new PageImpl<>(List.of(video)));

        List<VideoResponse> videos = videoService.getVideos(0, 12);

        assertEquals(1, videos.size());
        assertEquals("Relaxing piano music", videos.get(0).getTitle());
        assertEquals("/media/1.webp", videos.get(0).getThumbnailUrl());
        assertEquals(65.0, videos.get(0).getDuration());
    }

    @Test
    void shouldAskTheRepositoryForTheRequestedPage() {
        Pageable thirdPageOfFive = PageRequest.of(2, 5, Sort.by("id"));
        when(videoRepository.findAll(thirdPageOfFive)).thenReturn(new PageImpl<>(List.of()));

        List<VideoResponse> videos = videoService.getVideos(2, 5);

        assertTrue(videos.isEmpty());
    }

    @Test
    void shouldReturnAllTheDetailsOfOneVideo() {
        Video video = new Video();
        video.setTitle("Relaxing piano music");
        video.setDescription("One minute of piano.");
        video.setAuthorName("Music Channel");
        video.setTags(List.of("piano", "relax"));
        video.setVideoFileName("1.mp4");
        video.setThumbnailFileName("1.webp");
        video.setDuration(65.0);
        when(videoRepository.findById(5L)).thenReturn(Optional.of(video));

        VideoDetailResponse details = videoService.getVideoById(5L);

        assertEquals("Relaxing piano music", details.getTitle());
        assertEquals("One minute of piano.", details.getDescription());
        assertEquals("Music Channel", details.getAuthor());
        assertEquals(List.of("piano", "relax"), details.getTags());
        assertEquals("/media/1.mp4", details.getVideoUrl());
        assertEquals("/media/1.webp", details.getThumbnailUrl());
        assertEquals(65.0, details.getDuration());
    }

    @Test
    void shouldThrowVideoNotFoundWhenTheIdDoesNotExist() {
        when(videoRepository.findById(99L)).thenReturn(Optional.empty());

        assertThrows(VideoNotFoundException.class, () -> videoService.getVideoById(99L));
    }

    // ----- Views (PG-45): every time a video is opened, its view count goes up -----

    @Test
    void shouldAddOneViewWhenAVideoIsOpened() {
        Video video = new Video();
        video.setTitle("Relaxing piano music");
        video.setViewCount(10);
        when(videoRepository.findById(5L)).thenReturn(Optional.of(video));

        videoService.getVideoById(5L);

        ArgumentCaptor<Video> captor = ArgumentCaptor.forClass(Video.class);
        verify(videoRepository).save(captor.capture());
        assertEquals(11, captor.getValue().getViewCount());
    }

    @Test
    void shouldNotCountAViewOfAnUnknownVideo() {
        when(videoRepository.findById(99L)).thenReturn(Optional.empty());

        assertThrows(VideoNotFoundException.class, () -> videoService.getVideoById(99L));
        verify(videoRepository, never()).save(any(Video.class));
    }

    @Test
    void shouldRejectANegativePage() {
        assertThrows(InvalidPaginationException.class, () -> videoService.getVideos(-1, 12));
    }

    @Test
    void shouldRejectAPageSizeOfZero() {
        assertThrows(InvalidPaginationException.class, () -> videoService.getVideos(0, 0));
    }

    @Test
    void shouldRejectAPageSizeBiggerThanTheMaximum() {
        assertThrows(InvalidPaginationException.class, () -> videoService.getVideos(0, 101));
    }

    // ----- Uploaded videos have no thumbnail (PG-33): the URL is null, the frontend shows a default image -----

    @Test
    void shouldGiveNoThumbnailUrlInTheListWhenTheVideoHasNoThumbnail() {
        Video uploaded = new Video();
        uploaded.setTitle("My cat");
        Pageable firstPage = PageRequest.of(0, 12, Sort.by("id"));
        when(videoRepository.findAll(firstPage)).thenReturn(new PageImpl<>(List.of(uploaded)));

        List<VideoResponse> videos = videoService.getVideos(0, 12);

        assertNull(videos.get(0).getThumbnailUrl());
    }

    @Test
    void shouldGiveNoThumbnailUrlInTheDetailWhenTheVideoHasNoThumbnail() {
        Video uploaded = new Video();
        uploaded.setTitle("My cat");
        uploaded.setVideoFileName("abc.mp4");
        when(videoRepository.findById(5L)).thenReturn(Optional.of(uploaded));

        VideoDetailResponse details = videoService.getVideoById(5L);

        assertNull(details.getThumbnailUrl());
        assertEquals("/media/abc.mp4", details.getVideoUrl());
    }

    // ----- Search (PG-35) -----

    @Test
    void shouldSearchTheTextInTheRepository() {
        Video piano = new Video();
        piano.setTitle("Relaxing piano music");
        piano.setThumbnailFileName("1.webp");
        Pageable firstPage = PageRequest.of(0, 12, Sort.by("id"));
        when(videoRepository.searchByText("piano", firstPage)).thenReturn(new PageImpl<>(List.of(piano)));

        List<VideoResponse> videos = videoService.searchVideos("piano", 0, 12);

        assertEquals(1, videos.size());
        assertEquals("Relaxing piano music", videos.get(0).getTitle());
        assertEquals("/media/1.webp", videos.get(0).getThumbnailUrl());
    }

    @Test
    void shouldRemoveTheSpacesAroundTheSearchText() {
        Pageable firstPage = PageRequest.of(0, 12, Sort.by("id"));
        when(videoRepository.searchByText("piano", firstPage)).thenReturn(new PageImpl<>(List.of()));

        List<VideoResponse> videos = videoService.searchVideos("  piano  ", 0, 12);

        assertTrue(videos.isEmpty());
    }

    @Test
    void shouldReturnAnEmptyListWhenNothingMatches() {
        Pageable firstPage = PageRequest.of(0, 12, Sort.by("id"));
        when(videoRepository.searchByText("football", firstPage)).thenReturn(new PageImpl<>(List.of()));

        List<VideoResponse> videos = videoService.searchVideos("football", 0, 12);

        assertTrue(videos.isEmpty());
    }

    @Test
    void shouldReturnAllVideosWhenTheSearchIsEmpty() {
        Video piano = new Video();
        piano.setTitle("Relaxing piano music");
        Pageable firstPage = PageRequest.of(0, 12, Sort.by("id"));
        when(videoRepository.findAll(firstPage)).thenReturn(new PageImpl<>(List.of(piano)));

        List<VideoResponse> videos = videoService.searchVideos("   ", 0, 12);

        assertEquals(1, videos.size());
        verify(videoRepository, never()).searchByText(any(), any());
    }

    @Test
    void shouldCheckThePageAlsoWhenSearching() {
        assertThrows(InvalidPaginationException.class, () -> videoService.searchVideos("piano", -1, 12));
    }

    // ----- Category in the details (PG-42) -----

    @Test
    void shouldGiveTheCategoryInTheDetails() {
        Video video = new Video();
        video.setTitle("Relaxing piano music");
        video.setCategory("Music");
        video.setVideoFileName("1.mp4");
        when(videoRepository.findById(1L)).thenReturn(Optional.of(video));

        VideoDetailResponse details = videoService.getVideoById(1L);

        assertEquals("Music", details.getCategory());
    }
}
