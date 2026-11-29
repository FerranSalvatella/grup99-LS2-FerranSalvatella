package com.tecnocampus.LS2.protube_back.repository;

import com.tecnocampus.LS2.protube_back.entity.Video;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.test.context.ActiveProfiles;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

@DataJpaTest
@ActiveProfiles("test")
class VideoRepositoryTest {

    @Autowired
    private VideoRepository videoRepository;

    @Test
    void shouldSaveVideoAndGiveItAnId() {
        Video video = createVideo("My first video");

        Video savedVideo = videoRepository.save(video);

        assertNotNull(savedVideo.getId());
    }

    @Test
    void shouldFindSavedVideoById() {
        Video savedVideo = videoRepository.save(createVideo("Cooking pasta"));

        Optional<Video> foundVideo = videoRepository.findById(savedVideo.getId());

        assertTrue(foundVideo.isPresent());
        assertEquals("Cooking pasta", foundVideo.get().getTitle());
        assertEquals(List.of("food", "italian"), foundVideo.get().getTags());
    }

    @Test
    void shouldReturnEmptyWhenVideoDoesNotExist() {
        long videoIdThatDoesNotExist = 999L;

        Optional<Video> foundVideo = videoRepository.findById(videoIdThatDoesNotExist);

        assertTrue(foundVideo.isEmpty());
    }

    // ----- Search (PG-35): title, description or tags contain the text, any upper or lower case -----

    @Test
    void shouldFindVideosByTitleWithoutCaringAboutUpperOrLowerCase() {
        saveVideosToSearch();

        List<String> titles = searchTitles("PIANO");

        assertEquals(List.of("Relaxing piano music"), titles);
    }

    @Test
    void shouldFindVideosByDescription() {
        saveVideosToSearch();

        List<String> titles = searchTitles("tomato sauce");

        assertEquals(List.of("Cooking pasta"), titles);
    }

    @Test
    void shouldFindVideosByTag() {
        saveVideosToSearch();

        List<String> titles = searchTitles("programming");

        assertEquals(List.of("Learning Java"), titles);
    }

    @Test
    void shouldFindEveryVideoThatMatchesInOrderOfId() {
        saveVideosToSearch();

        // "in" is in "Learning", in "Relaxing" and in "Cooking" (and in tags and descriptions)
        List<String> titles = searchTitles("in");

        assertEquals(List.of("Relaxing piano music", "Cooking pasta", "Learning Java"), titles);
    }

    @Test
    void shouldReturnEachVideoOnlyOnceEvenIfSeveralTagsMatch() {
        saveVideosToSearch();

        // "relax" is in the title and in two tags of the piano video ("relax" and "relaxing music"): it must appear once
        List<String> titles = searchTitles("relax");

        assertEquals(List.of("Relaxing piano music"), titles);
    }

    @Test
    void shouldReturnAnEmptyPageWhenNothingMatches() {
        saveVideosToSearch();

        List<String> titles = searchTitles("football");

        assertTrue(titles.isEmpty());
    }

    @Test
    void shouldReturnTheRequestedPageOfTheResults() {
        saveVideosToSearch();
        Pageable secondPageOfOne = PageRequest.of(1, 1, Sort.by("id"));

        Page<Video> page = videoRepository.searchByText("in", secondPageOfOne);

        assertEquals(List.of("Cooking pasta"), page.getContent().stream().map(Video::getTitle).toList());
        assertEquals(3, page.getTotalElements());
    }

    private void saveVideosToSearch() {
        videoRepository.save(createVideoToSearch("Relaxing piano music", "One minute of calm.",
                List.of("piano", "relax", "relaxing music")));
        videoRepository.save(createVideoToSearch("Cooking pasta", "Pasta with tomato sauce.",
                List.of("food", "italian")));
        videoRepository.save(createVideoToSearch("Learning Java", "A short Java lesson.",
                List.of("java", "programming")));
    }

    private List<String> searchTitles(String text) {
        Page<Video> page = videoRepository.searchByText(text, PageRequest.of(0, 12, Sort.by("id")));
        return page.getContent().stream().map(Video::getTitle).toList();
    }

    // ----- Analytics (PG-45): the videos of one author, newest first -----

    @Test
    void shouldFindTheVideosOfAnAuthorNewestFirst() {
        LocalDateTime now = LocalDateTime.of(2026, 11, 29, 12, 0);
        videoRepository.save(createVideoOf("Old video", "lucia", now.minusDays(2)));
        videoRepository.save(createVideoOf("Video of marc", "marc", now.minusDays(1)));
        videoRepository.save(createVideoOf("New video", "lucia", now));

        List<Video> videos = videoRepository.findByAuthorNameOrderByCreatedAtDescIdDesc("lucia");

        assertEquals(List.of("New video", "Old video"), videos.stream().map(Video::getTitle).toList());
    }

    @Test
    void shouldFindNoVideosOfAnAuthorWithoutVideos() {
        videoRepository.save(createVideoOf("Video of marc", "marc", LocalDateTime.now()));

        assertTrue(videoRepository.findByAuthorNameOrderByCreatedAtDescIdDesc("lucia").isEmpty());
    }

    private Video createVideoOf(String title, String authorName, LocalDateTime createdAt) {
        Video video = createVideo(title);
        video.setAuthorName(authorName);
        video.setCreatedAt(createdAt);
        return video;
    }

    private Video createVideoToSearch(String title, String description, List<String> tags) {
        Video video = createVideo(title);
        video.setDescription(description);
        video.setTags(tags);
        return video;
    }

    private Video createVideo(String title) {
        Video video = new Video();
        video.setTitle(title);
        video.setDescription("A short description");
        video.setCategory("Food");
        video.setTags(List.of("food", "italian"));
        video.setVideoFileName("1.mp4");
        video.setThumbnailFileName("1.webp");
        video.setWidth(1280);
        video.setHeight(720);
        video.setDuration(30.5);
        video.setViewCount(0);
        video.setCreatedAt(LocalDateTime.now());
        return video;
    }
}
