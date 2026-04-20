package com.manul.bomusic.controller;

import com.manul.bomusic.dto.TrackRequest;
import com.manul.bomusic.dto.TrackResponse;
import com.manul.bomusic.entity.Album;
import com.manul.bomusic.entity.Track;
import com.manul.bomusic.entity.User;
import com.manul.bomusic.repository.AlbumRepository;
import com.manul.bomusic.repository.UserRepository;
import com.manul.bomusic.service.PlaylistService;
import com.manul.bomusic.service.RecommendationService;
import com.manul.bomusic.service.TrackService;
import com.manul.bomusic.service.TrackStatisticsService;
import lombok.RequiredArgsConstructor;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.Map;
import java.util.Set;

@RestController
@RequestMapping("/api/tracks")
@RequiredArgsConstructor
public class TrackController {

    private final TrackService trackService;
    private final RecommendationService recommendationService;
    private final TrackStatisticsService trackStatisticsService;
    private final PlaylistService playlistService;
    private final UserRepository userRepository;
    private final AlbumRepository albumRepository;

    @GetMapping("/public")
    public ResponseEntity<List<TrackResponse>> getAllAvailableTracks(Authentication authentication) {
        List<Track> tracks;
        if (authentication != null) {
            User user = getCurrentUser(authentication);
            List<String> favoriteArtists = trackService.getFavoriteArtists(user.getId(), playlistService);
            List<Track> favArtistTracks = trackService.getTracksByFavoriteArtists(favoriteArtists);
            List<Track> otherTracks = trackService.getTracksExcludingArtists(favoriteArtists);
            
            // Объединяем: сначала треки избранных исполнителей, потом остальные
            tracks = new java.util.ArrayList<>();
            tracks.addAll(favArtistTracks);
            tracks.addAll(otherTracks);
        } else {
            tracks = trackService.getAllAvailableTracksOrderByPlayCount();
        }
        return ResponseEntity.ok(tracks.stream().map(this::mapToResponse).toList());
    }

    @GetMapping("/paginated")
    public ResponseEntity<Map<String, Object>> getPaginatedTracks(
            Authentication authentication,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "30") int size) {
        Long userId = null;
        if (authentication != null) {
            try {
                User user = getCurrentUser(authentication);
                userId = user.getId();
            } catch (Exception e) {
                // User not found in DB, treat as anonymous
            }
        }
        Map<String, Object> result = trackService.getPaginatedTracks(userId, playlistService, page, size);
        @SuppressWarnings("unchecked")
        List<Track> content = (List<Track>) result.get("content");
        Map<String, Object> response = Map.of(
                "tracks", content.stream().map(this::mapToResponse).toList(),
                "totalElements", result.get("totalElements"),
                "hasNext", result.get("hasNext")
        );
        return ResponseEntity.ok(response);
    }

    @GetMapping("/sorted")
    public ResponseEntity<List<TrackResponse>> getAllAvailableTracksSorted() {
        List<Track> tracks = trackService.getAllAvailableTracksOrderByPlayCount();
        return ResponseEntity.ok(tracks.stream().map(this::mapToResponse).toList());
    }

    @GetMapping("/recommendations")
    public ResponseEntity<List<TrackResponse>> getRecommendations(Authentication authentication) {
        if (authentication == null) {
            return ResponseEntity.ok(List.of());
        }
        try {
            User user = getCurrentUser(authentication);
            List<Track> recommendations = recommendationService.getRecommendations(user.getId());
            return ResponseEntity.ok(recommendations.stream().map(this::mapToResponse).toList());
        } catch (Exception e) {
            return ResponseEntity.ok(List.of());
        }
    }

    @PostMapping("/recommendations")
    public ResponseEntity<List<TrackResponse>> getRecommendationsMore(
            Authentication authentication,
            @RequestBody Map<String, List<Long>> body) {
        if (authentication == null) {
            return ResponseEntity.ok(List.of());
        }
        try {
            User user = getCurrentUser(authentication);
            List<Long> excludeIds = body.getOrDefault("excludeTrackIds", List.of());
            Set<Long> excluded = new java.util.HashSet<>(excludeIds);
            List<Track> recommendations = recommendationService.getRecommendationsWithExclusions(user.getId(), excluded);
            return ResponseEntity.ok(recommendations.stream().map(this::mapToResponse).toList());
        } catch (Exception e) {
            return ResponseEntity.ok(List.of());
        }
    }

    @GetMapping("/search")
    public ResponseEntity<List<TrackResponse>> searchTracks(
            @RequestParam String query,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        List<Track> tracks = trackService.searchTracks(query, page, size);
        return ResponseEntity.ok(tracks.stream().map(this::mapToResponse).toList());
    }

    @GetMapping("/{id}")
    public ResponseEntity<TrackResponse> getTrackById(@PathVariable Long id) {
        Track track = trackService.getTrackById(id)
                .orElseThrow(() -> new RuntimeException("Track not found"));
        return ResponseEntity.ok(mapToResponse(track));
    }

    @GetMapping("/{id}/stream")
    public ResponseEntity<Resource> streamTrack(@PathVariable Long id) {
        Track track = trackService.getTrackById(id)
                .orElseThrow(() -> new RuntimeException("Track not found"));

        Resource resource = new FileSystemResource(track.getFilePath());
        
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType("audio/mpeg"))
                .header(HttpHeaders.CONTENT_DISPOSITION, "inline; filename=\"" + track.getFilePath() + "\"")
                .header(HttpHeaders.ACCEPT_RANGES, "bytes")
                .body(resource);
    }

    @PostMapping(value = "/upload", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<TrackResponse> uploadTrack(
            Authentication authentication,
            @RequestParam("file") MultipartFile file,
            @RequestParam("title") String title,
            @RequestParam(value = "artist", required = false) String artist,
            @RequestParam(value = "album", required = false) String album) throws Exception {
        User user = getCurrentUser(authentication);
        Track track = trackService.uploadTrack(user.getId(), file, title, artist, album);
        return ResponseEntity.ok(mapToResponse(track));
    }

    @PutMapping("/{id}")
    public ResponseEntity<TrackResponse> updateTrack(
            @PathVariable Long id,
            @RequestBody TrackRequest request) {
        Track track = trackService.updateTrack(id, request.getTitle(), request.getArtist(), request.getAlbum(), null);
        return ResponseEntity.ok(mapToResponse(track));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<?> deleteTrack(@PathVariable Long id) {
        trackService.deleteTrack(id);
        return ResponseEntity.ok("Track deleted");
    }

    @PostMapping(value = "/{id}/cover", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<TrackResponse> uploadCover(
            @PathVariable Long id,
            @RequestParam("file") MultipartFile file) throws Exception {
        Track track = trackService.uploadCover(id, file);
        return ResponseEntity.ok(mapToResponse(track));
    }

    @GetMapping(value = "/{id}/cover", produces = MediaType.IMAGE_JPEG_VALUE)
    public ResponseEntity<Resource> getCover(@PathVariable Long id) {
        Track track = trackService.getTrackById(id)
                .orElseThrow(() -> new RuntimeException("Track not found"));

        if (track.getAlbum() == null || track.getAlbum().getCoverImageUrl() == null) {
            return ResponseEntity.notFound().build();
        }

        Resource resource = new FileSystemResource(track.getAlbum().getCoverImageUrl());
        return ResponseEntity.ok()
                .contentType(MediaType.IMAGE_JPEG)
                .body(resource);
    }

    @GetMapping(value = "/album/{albumId}/cover", produces = MediaType.IMAGE_JPEG_VALUE)
    public ResponseEntity<Resource> getAlbumCover(@PathVariable Long albumId) {
        Album album = albumRepository.findById(albumId)
                .orElseThrow(() -> new RuntimeException("Album not found"));

        if (album.getCoverImageUrl() == null) {
            return ResponseEntity.notFound().build();
        }

        Resource resource = new FileSystemResource(album.getCoverImageUrl());
        return ResponseEntity.ok()
                .contentType(MediaType.IMAGE_JPEG)
                .body(resource);
    }

    @PostMapping("/{id}/play")
    public ResponseEntity<?> registerPlay(Authentication authentication, @PathVariable Long id) {
        try {
            User user = getCurrentUser(authentication);
            trackStatisticsService.registerPlay(id, user.getId());
            return ResponseEntity.ok("Play registered");
        } catch (Exception e) {
            // Для анонимных пользователей или если пользователь не найден
            trackStatisticsService.registerPlay(id, null);
            return ResponseEntity.ok("Play registered anonymously");
        }
    }

    @GetMapping("/favorite-artists")
    public ResponseEntity<List<String>> getFavoriteArtists(Authentication authentication) {
        User user = getCurrentUser(authentication);
        List<String> artists = trackService.getFavoriteArtists(user.getId(), playlistService);
        return ResponseEntity.ok(artists);
    }

    private TrackResponse mapToResponse(Track track) {
        String albumCoverUrl = track.getAlbum() != null && track.getAlbum().getCoverImageUrl() != null
                ? "/api/tracks/" + track.getId() + "/cover"
                : null;

        long likesCount = playlistService.countLikesForTrack(track.getId());
        long dislikesCount = playlistService.countDislikesForTrack(track.getId());

        return TrackResponse.builder()
                .id(track.getId())
                .title(track.getTitle())
                .artist(track.getArtist())
                .album(track.getAlbum() != null ? track.getAlbum().getTitle() : null)
                .albumCoverUrl(albumCoverUrl)
                .durationSeconds(track.getDurationSeconds())
                .available(track.getAvailable())
                .createdAt(track.getCreatedAt())
                .playCount(track.getPlayCount())
                .likesCount(likesCount)
                .dislikesCount(dislikesCount)
                .build();
    }

    private User getCurrentUser(Authentication authentication) {
        return userRepository.findByUsername(authentication.getName())
                .orElseThrow(() -> new RuntimeException("User not found"));
    }
}
