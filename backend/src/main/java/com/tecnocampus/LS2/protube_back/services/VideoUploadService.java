package com.tecnocampus.LS2.protube_back.services;

import com.tecnocampus.LS2.protube_back.dto.VideoDetailResponse;
import com.tecnocampus.LS2.protube_back.entity.User;
import com.tecnocampus.LS2.protube_back.entity.Video;
import com.tecnocampus.LS2.protube_back.repository.UserRepository;
import com.tecnocampus.LS2.protube_back.repository.VideoRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDateTime;
import java.util.UUID;

@Service
public class VideoUploadService {

    private static final int MAX_TITLE_LENGTH = 255;
    private static final int MAX_DESCRIPTION_LENGTH = 5000;
    private static final long MAX_FILE_SIZE_IN_BYTES = 100L * 1024 * 1024;
    private static final String ALLOWED_CONTENT_TYPE = "video/mp4";

    private final VideoRepository videoRepository;
    private final UserRepository userRepository;
    private final String storeDir;

    public VideoUploadService(VideoRepository videoRepository,
                              UserRepository userRepository,
                              @Value("${pro_tube.store.dir}") String storeDir) {
        this.videoRepository = videoRepository;
        this.userRepository = userRepository;
        this.storeDir = storeDir;
    }

    public VideoDetailResponse upload(MultipartFile file, String title, String description, String uploaderEmail) {
        // Everything is checked before writing anything in the store folder
        validateUpload(file, title, description);

        User uploader = findUploader(uploaderEmail);
        String videoFileName = saveFileInStore(file);

        Video video = new Video();
        video.setTitle(title);
        video.setDescription(description);
        video.setAuthorName(uploader.getUsername());
        video.setVideoFileName(videoFileName);
        video.setViewCount(0);
        video.setCreatedAt(LocalDateTime.now());
        Video savedVideo = videoRepository.save(video);

        return new VideoDetailResponse(
                savedVideo.getId(),
                savedVideo.getTitle(),
                savedVideo.getDescription(),
                savedVideo.getAuthorName(),
                savedVideo.getTags(),
                "/media/" + savedVideo.getVideoFileName(),
                null,
                savedVideo.getDuration());
    }

    private void validateUpload(MultipartFile file, String title, String description) {
        if (title == null || title.isBlank()) {
            throw new InvalidVideoUploadException("Title is required");
        }
        if (title.length() > MAX_TITLE_LENGTH) {
            throw new InvalidVideoUploadException("Title is too long");
        }
        if (description == null || description.isBlank()) {
            throw new InvalidVideoUploadException("Description is required");
        }
        if (description.length() > MAX_DESCRIPTION_LENGTH) {
            throw new InvalidVideoUploadException("Description is too long");
        }
        if (file.isEmpty()) {
            throw new InvalidVideoUploadException("The video file is empty");
        }
        if (!ALLOWED_CONTENT_TYPE.equals(file.getContentType())) {
            throw new InvalidVideoUploadException("The file must be an MP4 video");
        }
        if (file.getSize() > MAX_FILE_SIZE_IN_BYTES) {
            throw new InvalidVideoUploadException("The video file is too big (max 100 MB)");
        }
    }

    private User findUploader(String uploaderEmail) {
        return userRepository.findByEmail(uploaderEmail)
                .orElseThrow(() -> new IllegalStateException("The logged user does not exist"));
    }

    // The file gets a new unique name, so two uploads can never overwrite each other
    private String saveFileInStore(MultipartFile file) {
        String videoFileName = UUID.randomUUID() + ".mp4";
        Path targetPath = Paths.get(storeDir, videoFileName);

        try (InputStream input = file.getInputStream()) {
            Files.copy(input, targetPath);
        } catch (IOException error) {
            throw new UncheckedIOException(error);
        }

        return videoFileName;
    }
}
