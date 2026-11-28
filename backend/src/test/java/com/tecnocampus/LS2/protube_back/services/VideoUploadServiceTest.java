package com.tecnocampus.LS2.protube_back.services;

import com.tecnocampus.LS2.protube_back.dto.VideoDetailResponse;
import com.tecnocampus.LS2.protube_back.entity.User;
import com.tecnocampus.LS2.protube_back.entity.Video;
import com.tecnocampus.LS2.protube_back.repository.UserRepository;
import com.tecnocampus.LS2.protube_back.repository.VideoRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Optional;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

// The upload saves the file in the store folder (here a temporary folder) and the video in the database.
@ExtendWith(MockitoExtension.class)
class VideoUploadServiceTest {

    private static final byte[] VIDEO_BYTES = {1, 2, 3, 4};
    private static final long ONE_MEGABYTE = 1024L * 1024L;

    @Mock
    private VideoRepository videoRepository;

    @Mock
    private UserRepository userRepository;

    @TempDir
    Path storeFolder;

    private VideoUploadService videoUploadService;

    @BeforeEach
    void setUp() {
        videoUploadService = new VideoUploadService(videoRepository, userRepository, storeFolder.toString());
    }

    // ----- Good file, title and description: the video is saved -----

    @Test
    void shouldSaveTheFileInTheStoreFolderAsAnMp4() throws IOException {
        prepareAnnaAndTheRepository();

        videoUploadService.upload(goodFile(), "My cat", "My cat playing", "anna@example.com");

        List<Path> files = filesInTheStoreFolder();
        assertEquals(1, files.size());
        assertTrue(files.get(0).getFileName().toString().endsWith(".mp4"));
        assertArrayEquals(VIDEO_BYTES, Files.readAllBytes(files.get(0)));
    }

    @Test
    void shouldSaveTheVideoInTheDatabaseWithItsData() throws IOException {
        prepareAnnaAndTheRepository();

        videoUploadService.upload(goodFile(), "My cat", "My cat playing", "anna@example.com");

        Video saved = getSavedVideo();
        assertEquals("My cat", saved.getTitle());
        assertEquals("My cat playing", saved.getDescription());
        assertEquals("anna", saved.getAuthorName());
        assertEquals(filesInTheStoreFolder().get(0).getFileName().toString(), saved.getVideoFileName());
        assertNull(saved.getThumbnailFileName());
        assertEquals(0, saved.getViewCount());
        assertNotNull(saved.getCreatedAt());
    }

    @Test
    void shouldReturnTheDetailsOfTheNewVideo() throws IOException {
        prepareAnnaAndTheRepository();

        VideoDetailResponse response =
                videoUploadService.upload(goodFile(), "My cat", "My cat playing", "anna@example.com");

        String fileName = filesInTheStoreFolder().get(0).getFileName().toString();
        assertEquals("My cat", response.getTitle());
        assertEquals("My cat playing", response.getDescription());
        assertEquals("anna", response.getAuthor());
        assertEquals("/media/" + fileName, response.getVideoUrl());
        assertNull(response.getThumbnailUrl());
    }

    @Test
    void shouldGiveADifferentFileNameToEachUpload() throws IOException {
        prepareAnnaAndTheRepository();

        videoUploadService.upload(goodFile(), "First", "First video", "anna@example.com");
        videoUploadService.upload(goodFile(), "Second", "Second video", "anna@example.com");

        assertEquals(2, filesInTheStoreFolder().size());
    }

    // ----- Wrong data: clear error and nothing saved -----

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"   "})
    void shouldRejectAnEmptyTitle(String emptyTitle) throws IOException {
        assertUploadFails(goodFile(), emptyTitle, "My cat playing", "Title is required");
    }

    @Test
    void shouldRejectATitleLongerThan255Characters() throws IOException {
        assertUploadFails(goodFile(), "a".repeat(256), "My cat playing", "Title is too long");
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"   "})
    void shouldRejectAnEmptyDescription(String emptyDescription) throws IOException {
        assertUploadFails(goodFile(), "My cat", emptyDescription, "Description is required");
    }

    @Test
    void shouldRejectADescriptionLongerThan5000Characters() throws IOException {
        assertUploadFails(goodFile(), "My cat", "a".repeat(5001), "Description is too long");
    }

    @Test
    void shouldRejectAnEmptyFile() throws IOException {
        MultipartFile emptyFile = new MockMultipartFile("file", "cat.mp4", "video/mp4", new byte[0]);

        assertUploadFails(emptyFile, "My cat", "My cat playing", "The video file is empty");
    }

    @Test
    void shouldRejectAFileThatIsNotAnMp4Video() throws IOException {
        MultipartFile textFile = new MockMultipartFile("file", "notes.txt", "text/plain", VIDEO_BYTES);

        assertUploadFails(textFile, "My cat", "My cat playing", "The file must be an MP4 video");
    }

    @Test
    void shouldRejectAFileBiggerThan100Megabytes() throws IOException {
        // A fake file that says it has 101 MB (without using 101 MB of memory)
        MultipartFile bigFile = new MockMultipartFile("file", "cat.mp4", "video/mp4", VIDEO_BYTES) {
            @Override
            public long getSize() {
                return 101 * ONE_MEGABYTE;
            }
        };

        assertUploadFails(bigFile, "My cat", "My cat playing", "The video file is too big (max 100 MB)");
    }

    // ----- Helpers -----

    private MultipartFile goodFile() {
        return new MockMultipartFile("file", "cat.mp4", "video/mp4", VIDEO_BYTES);
    }

    private void prepareAnnaAndTheRepository() {
        User anna = new User();
        anna.setUsername("anna");
        anna.setEmail("anna@example.com");
        when(userRepository.findByEmail("anna@example.com")).thenReturn(Optional.of(anna));
        when(videoRepository.save(any(Video.class))).thenAnswer(invocation -> invocation.getArgument(0));
    }

    private Video getSavedVideo() {
        ArgumentCaptor<Video> captor = ArgumentCaptor.forClass(Video.class);
        verify(videoRepository).save(captor.capture());
        return captor.getValue();
    }

    private List<Path> filesInTheStoreFolder() throws IOException {
        try (Stream<Path> files = Files.list(storeFolder)) {
            return files.toList();
        }
    }

    // Checks the error message, that no file was written and that nothing was saved in the database
    private void assertUploadFails(MultipartFile file, String title, String description, String expectedMessage)
            throws IOException {
        InvalidVideoUploadException error = assertThrows(InvalidVideoUploadException.class,
                () -> videoUploadService.upload(file, title, description, "anna@example.com"));

        assertEquals(expectedMessage, error.getMessage());
        assertTrue(filesInTheStoreFolder().isEmpty());
        verify(videoRepository, never()).save(any(Video.class));
    }
}
