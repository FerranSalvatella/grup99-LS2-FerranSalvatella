package com.tecnocampus.LS2.protube_back.services;

import com.tecnocampus.LS2.protube_back.dto.VideoDetailResponse;
import com.tecnocampus.LS2.protube_back.dto.VideoResponse;
import com.tecnocampus.LS2.protube_back.dto.VideoUpdateRequest;
import com.tecnocampus.LS2.protube_back.entity.User;
import com.tecnocampus.LS2.protube_back.entity.Video;
import com.tecnocampus.LS2.protube_back.repository.UserRepository;
import com.tecnocampus.LS2.protube_back.repository.VideoRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

@Service
public class VideoService {

    private static final int MAX_PAGE_SIZE = 100;
    private static final int MAX_TEXT_LENGTH = 255;
    private static final int MAX_DESCRIPTION_LENGTH = 5000;

    private final VideoRepository videoRepository;

    private final UserRepository userRepository;

    public VideoService(VideoRepository videoRepository, UserRepository userRepository) {
        this.videoRepository = videoRepository;
        this.userRepository = userRepository;
    }

    public List<VideoResponse> getVideos(int page, int size) {
        validatePage(page, size);

        Pageable pageRequest = PageRequest.of(page, size, Sort.by("id"));
        Page<Video> videoPage = videoRepository.findAll(pageRequest);
        return convertToResponses(videoPage);
    }

    public List<VideoResponse> searchVideos(String text, int page, int size) {
        if (text == null || text.isBlank()) {
            return getVideos(page, size);
        }

        validatePage(page, size);

        String cleanText = text.trim();
        Pageable pageRequest = PageRequest.of(page, size, Sort.by("id"));
        Page<Video> videoPage = videoRepository.searchByText(cleanText, pageRequest);
        return convertToResponses(videoPage);
    }

    public VideoDetailResponse getVideoById(Long id) {
        Optional<Video> foundVideo = videoRepository.findById(id);
        if (foundVideo.isEmpty()) {
            throw new VideoNotFoundException(id);
        }

        Video video = foundVideo.get();
        video.setViewCount(video.getViewCount() + 1);
        videoRepository.save(video);

        return convertToDetailResponse(video);
    }

    public VideoDetailResponse updateVideo(Long id, VideoUpdateRequest changes, String loggedEmail) {
        Optional<Video> foundVideo = videoRepository.findById(id);
        if (foundVideo.isEmpty()) {
            throw new VideoNotFoundException(id);
        }
        Video video = foundVideo.get();

        Optional<User> foundUser = userRepository.findByEmail(loggedEmail);
        if (foundUser.isEmpty()) {
            throw new NotVideoOwnerException();
        }
        if (!foundUser.get().getUsername().equals(video.getAuthorName())) {
            throw new NotVideoOwnerException();
        }

        validateUpdate(changes);

        List<String> cleanTags = new ArrayList<>();
        if (changes.getTags() != null) {
            for (String tag : changes.getTags()) {
                if (tag != null && !tag.isBlank()) {
                    cleanTags.add(tag.trim());
                }
            }
        }

        video.setTitle(changes.getTitle());
        video.setDescription(changes.getDescription());
        video.setCategory(changes.getCategory());
        video.setTags(cleanTags);
        Video savedVideo = videoRepository.save(video);

        return convertToDetailResponse(savedVideo);
    }

    private void validateUpdate(VideoUpdateRequest changes) {
        if (changes.getTitle() == null || changes.getTitle().isBlank()) {
            throw new InvalidVideoUpdateException("Title is required");
        }
        if (changes.getTitle().length() > MAX_TEXT_LENGTH) {
            throw new InvalidVideoUpdateException("Title is too long");
        }
        if (changes.getDescription() == null || changes.getDescription().isBlank()) {
            throw new InvalidVideoUpdateException("Description is required");
        }
        if (changes.getDescription().length() > MAX_DESCRIPTION_LENGTH) {
            throw new InvalidVideoUpdateException("Description is too long");
        }
        if (changes.getCategory() != null && changes.getCategory().length() > MAX_TEXT_LENGTH) {
            throw new InvalidVideoUpdateException("Category is too long");
        }
        if (changes.getTags() != null) {
            for (String tag : changes.getTags()) {
                if (tag != null && tag.length() > MAX_TEXT_LENGTH) {
                    throw new InvalidVideoUpdateException("A tag is too long");
                }
            }
        }
    }

    private VideoDetailResponse convertToDetailResponse(Video video) {
        String videoUrl = "/media/" + video.getVideoFileName();
        String thumbnailUrl = buildThumbnailUrl(video);

        return new VideoDetailResponse(
                video.getId(),
                video.getTitle(),
                video.getDescription(),
                video.getAuthorName(),
                video.getTags(),
                videoUrl,
                thumbnailUrl,
                video.getDuration(),
                video.getCategory());
    }

    private List<VideoResponse> convertToResponses(Page<Video> videoPage) {
        List<VideoResponse> videos = new ArrayList<>();

        for (Video video : videoPage.getContent()) {
            String thumbnailUrl = buildThumbnailUrl(video);
            VideoResponse response = new VideoResponse(
                    video.getId(), video.getTitle(), thumbnailUrl, video.getDuration());
            videos.add(response);
        }

        return videos;
    }

    // Uploaded videos have no thumbnail yet, so their thumbnail url is null
    private String buildThumbnailUrl(Video video) {
        if (video.getThumbnailFileName() == null) {
            return null;
        }
        return "/media/" + video.getThumbnailFileName();
    }

    private void validatePage(int page, int size) {
        if (page < 0) {
            throw new InvalidPaginationException("Page cannot be negative");
        }
        if (size <= 0) {
            throw new InvalidPaginationException("Size must be greater than zero");
        }
        if (size > MAX_PAGE_SIZE) {
            throw new InvalidPaginationException("Size cannot be greater than " + MAX_PAGE_SIZE);
        }
    }
}
