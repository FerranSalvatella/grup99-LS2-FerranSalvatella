package com.tecnocampus.LS2.protube_back.controller;

import com.tecnocampus.LS2.protube_back.dto.VideoDetailResponse;
import com.tecnocampus.LS2.protube_back.dto.VideoResponse;
import com.tecnocampus.LS2.protube_back.dto.VideoUpdateRequest;
import com.tecnocampus.LS2.protube_back.services.VideoService;
import com.tecnocampus.LS2.protube_back.services.VideoUploadService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

@RestController
@RequestMapping("/api/videos")
public class VideosController {

    private final VideoService videoService;

    private final VideoUploadService videoUploadService;

    public VideosController(VideoService videoService, VideoUploadService videoUploadService) {
        this.videoService = videoService;
        this.videoUploadService = videoUploadService;
    }

    @GetMapping
    public ResponseEntity<List<VideoResponse>> getVideos(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "12") int size,
            @RequestParam(required = false) String search) {
        if (search == null) {
            return ResponseEntity.ok(videoService.getVideos(page, size));
        }
        return ResponseEntity.ok(videoService.searchVideos(search, page, size));
    }

    @GetMapping("/{id}")
    public ResponseEntity<VideoDetailResponse> getVideoById(@PathVariable Long id) {
        return ResponseEntity.ok(videoService.getVideoById(id));
    }

    @PostMapping
    public ResponseEntity<VideoDetailResponse> uploadVideo(
            @RequestParam MultipartFile file,
            @RequestParam(required = false) String title,
            @RequestParam(required = false) String description,
            Authentication authentication) {
        String uploaderEmail = authentication.getName();
        VideoDetailResponse video = videoUploadService.upload(file, title, description, uploaderEmail);
        return ResponseEntity.status(HttpStatus.CREATED).body(video);
    }

    @PutMapping("/{id}")
    public ResponseEntity<VideoDetailResponse> updateVideo(
            @PathVariable Long id,
            @RequestBody VideoUpdateRequest changes,
            Authentication authentication) {
        return ResponseEntity.ok(videoService.updateVideo(id, changes, authentication.getName()));
    }
}
