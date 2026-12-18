package com.lords.server.media.controller;

import com.lords.server.media.dto.response.MediaResponse;
import com.lords.server.media.service.MediaService;
import com.lords.server.security.CurrentUser;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;


@RestController
@RequestMapping("/api/v1/media")
@Tag(name = "Media")
public class MediaController {
    private final MediaService mediaService;

    public MediaController(MediaService mediaService) {
        this.mediaService = mediaService;
    }

    @PostMapping(path = "/{id}", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @Operation(summary = "Upload a file to a home")
    @ApiResponse(responseCode = "201", description = "File uploaded", useReturnTypeSchema = true)
    public ResponseEntity<MediaResponse> upload(
            @Parameter(description = "Home ID") @PathVariable("id") Long homeId,
            @RequestParam("file") MultipartFile file, @CurrentUser Long userId) {
        MediaResponse response = mediaService.uploadMedia(file, homeId, userId);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Delete a file")
    @ApiResponse(responseCode = "204", description = "File deleted")
    public ResponseEntity<Void> delete(
            @Parameter(description = "Media ID") @PathVariable("id") Long mediaId, @CurrentUser Long userId) {
        mediaService.deleteMedia(mediaId, userId);
        return ResponseEntity.status(HttpStatus.NO_CONTENT).build();
    }

    @GetMapping("/{id}")
    @Operation(summary = "List files in a home")
    public ResponseEntity<Page<MediaResponse>> getAllMedia(
            @Parameter(description = "Home ID") @PathVariable("id") Long homeId, @CurrentUser Long userId,
            @ParameterObject @PageableDefault(size = 20, sort = "id", direction = Sort.Direction.DESC) Pageable pageable) {
        Page<MediaResponse> response = mediaService.getAllMedia(homeId, userId, pageable);
        return ResponseEntity.status(HttpStatus.OK).body(response);
    }

    @GetMapping("/{homeId}/images")
    @Operation(summary = "List images in a home")
    public ResponseEntity<Page<MediaResponse>> getAllImages(
            @PathVariable Long homeId, @CurrentUser Long userId,
            @ParameterObject @PageableDefault(size = 20, sort = "id", direction = Sort.Direction.DESC) Pageable pageable) {
        Page<MediaResponse> response = mediaService.getAllImages(homeId, userId, pageable);
        return ResponseEntity.status(HttpStatus.OK).body(response);
    }

    @GetMapping("/{homeId}/docs")
    @Operation(summary = "List documents in a home")
    public ResponseEntity<Page<MediaResponse>> getAllDocuments(
            @PathVariable Long homeId, @CurrentUser Long userId,
            @ParameterObject @PageableDefault(size = 20, sort = "id", direction = Sort.Direction.DESC) Pageable pageable) {
        Page<MediaResponse> response = mediaService.getAllDocuments(homeId, userId, pageable);
        return ResponseEntity.status(HttpStatus.OK).body(response);
    }

}
