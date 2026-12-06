package com.tecnocampus.LS2.protube_back.services;

import com.tecnocampus.LS2.protube_back.dto.VideoDetailResponse;
import com.tecnocampus.LS2.protube_back.dto.VideoUpdateRequest;
import com.tecnocampus.LS2.protube_back.entity.User;
import com.tecnocampus.LS2.protube_back.entity.Video;
import com.tecnocampus.LS2.protube_back.repository.UserRepository;
import com.tecnocampus.LS2.protube_back.repository.VideoRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

// PG-42: the owner of a video changes its title, description, category and tags
@ExtendWith(MockitoExtension.class)
class VideoServiceUpdateTest {

    @Mock
    private VideoRepository videoRepository;

    @Mock
    private UserRepository userRepository;

    private VideoService videoService;

    private Video annaVideo;

    @BeforeEach
    void setUp() {
        videoService = new VideoService(videoRepository, userRepository);
        annaVideo = new Video();
        annaVideo.setTitle("My cat");
        annaVideo.setDescription("My cat playing");
        annaVideo.setAuthorName("anna");
        annaVideo.setVideoFileName("abc.mp4");
        annaVideo.setTags(new ArrayList<>(List.of("cat")));
    }

    // ----- The owner saves the changes -----

    @Test
    void shouldSaveTheNewInfoOfTheVideo() {
        prepareTheVideoAndTheLoggedUser("anna");
        returnTheSameVideoWhenSaving();
        VideoUpdateRequest changes = new VideoUpdateRequest("My funny cat", "My cat jumping", "Animals",
                List.of("cat", "funny"));

        videoService.updateVideo(7L, changes, "anna@example.com");

        Video saved = getSavedVideo();
        assertEquals("My funny cat", saved.getTitle());
        assertEquals("My cat jumping", saved.getDescription());
        assertEquals("Animals", saved.getCategory());
        assertEquals(List.of("cat", "funny"), saved.getTags());
    }

    @Test
    void shouldReturnTheNewDetailsOfTheVideo() {
        prepareTheVideoAndTheLoggedUser("anna");
        returnTheSameVideoWhenSaving();
        VideoUpdateRequest changes = new VideoUpdateRequest("My funny cat", "My cat jumping", "Animals",
                List.of("cat", "funny"));

        VideoDetailResponse details = videoService.updateVideo(7L, changes, "anna@example.com");

        assertEquals("My funny cat", details.getTitle());
        assertEquals("Animals", details.getCategory());
        assertEquals(List.of("cat", "funny"), details.getTags());
        assertEquals("anna", details.getAuthor());
        assertEquals("/media/abc.mp4", details.getVideoUrl());
    }

    @Test
    void shouldRemoveTheSpacesAroundTheTagsAndTheEmptyTags() {
        prepareTheVideoAndTheLoggedUser("anna");
        returnTheSameVideoWhenSaving();
        VideoUpdateRequest changes = new VideoUpdateRequest("My cat", "My cat playing", "Animals",
                List.of("  cat  ", "", "   ", "funny"));

        videoService.updateVideo(7L, changes, "anna@example.com");

        assertEquals(List.of("cat", "funny"), getSavedVideo().getTags());
    }

    @Test
    void shouldAcceptAnEmptyCategory() {
        prepareTheVideoAndTheLoggedUser("anna");
        returnTheSameVideoWhenSaving();
        VideoUpdateRequest changes = new VideoUpdateRequest("My cat", "My cat playing", "", List.of());

        VideoDetailResponse details = videoService.updateVideo(7L, changes, "anna@example.com");

        assertEquals("", details.getCategory());
    }

    // ----- Unknown video or not the owner -----

    @Test
    void shouldFailWhenTheVideoDoesNotExist() {
        when(videoRepository.findById(99L)).thenReturn(Optional.empty());
        VideoUpdateRequest changes = new VideoUpdateRequest("Title", "Description", "", List.of());

        assertThrows(VideoNotFoundException.class,
                () -> videoService.updateVideo(99L, changes, "anna@example.com"));
    }

    @Test
    void shouldNotLetAnotherUserEditTheVideo() {
        prepareTheVideoAndTheLoggedUser("bob");
        VideoUpdateRequest changes = new VideoUpdateRequest("Hacked", "Hacked", "", List.of());

        NotVideoOwnerException error = assertThrows(NotVideoOwnerException.class,
                () -> videoService.updateVideo(7L, changes, "bob@example.com"));

        assertEquals("You can only edit your own videos", error.getMessage());
        verify(videoRepository, never()).save(any(Video.class));
    }

    // ----- Wrong data: clear error and nothing saved -----

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"   "})
    void shouldRejectAnEmptyTitle(String emptyTitle) {
        assertUpdateFails(new VideoUpdateRequest(emptyTitle, "My cat playing", "", List.of()), "Title is required");
    }

    @Test
    void shouldRejectATitleLongerThan255Characters() {
        assertUpdateFails(new VideoUpdateRequest("a".repeat(256), "My cat playing", "", List.of()),
                "Title is too long");
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"   "})
    void shouldRejectAnEmptyDescription(String emptyDescription) {
        assertUpdateFails(new VideoUpdateRequest("My cat", emptyDescription, "", List.of()),
                "Description is required");
    }

    @Test
    void shouldRejectADescriptionLongerThan5000Characters() {
        assertUpdateFails(new VideoUpdateRequest("My cat", "a".repeat(5001), "", List.of()),
                "Description is too long");
    }

    @Test
    void shouldRejectACategoryLongerThan255Characters() {
        assertUpdateFails(new VideoUpdateRequest("My cat", "My cat playing", "a".repeat(256), List.of()),
                "Category is too long");
    }

    @Test
    void shouldRejectATagLongerThan255Characters() {
        assertUpdateFails(new VideoUpdateRequest("My cat", "My cat playing", "", List.of("cat", "a".repeat(256))),
                "A tag is too long");
    }

    // ----- Helpers -----

    // The video 7 belongs to anna; the logged user is the one with this username
    private void prepareTheVideoAndTheLoggedUser(String loggedUsername) {
        User logged = new User();
        logged.setUsername(loggedUsername);
        logged.setEmail(loggedUsername + "@example.com");
        when(videoRepository.findById(7L)).thenReturn(Optional.of(annaVideo));
        when(userRepository.findByEmail(loggedUsername + "@example.com")).thenReturn(Optional.of(logged));
    }

    private void returnTheSameVideoWhenSaving() {
        when(videoRepository.save(any(Video.class))).thenAnswer(invocation -> invocation.getArgument(0));
    }

    private Video getSavedVideo() {
        ArgumentCaptor<Video> captor = ArgumentCaptor.forClass(Video.class);
        verify(videoRepository).save(captor.capture());
        return captor.getValue();
    }

    private void assertUpdateFails(VideoUpdateRequest changes, String expectedMessage) {
        prepareTheVideoAndTheLoggedUser("anna");

        InvalidVideoUpdateException error = assertThrows(InvalidVideoUpdateException.class,
                () -> videoService.updateVideo(7L, changes, "anna@example.com"));

        assertEquals(expectedMessage, error.getMessage());
        verify(videoRepository, never()).save(any(Video.class));
    }
}
