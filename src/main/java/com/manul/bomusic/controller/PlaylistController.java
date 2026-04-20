package com.manul.bomusic.controller;

import com.manul.bomusic.dto.PlaylistRequest;
import com.manul.bomusic.dto.PlaylistResponse;
import com.manul.bomusic.dto.TrackResponse;
import com.manul.bomusic.entity.Playlist;
import com.manul.bomusic.entity.Track;
import com.manul.bomusic.entity.User;
import com.manul.bomusic.repository.UserRepository;
import com.manul.bomusic.service.PlaylistService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/playlists")
@RequiredArgsConstructor
public class PlaylistController {

    private final PlaylistService playlistService;
    private final UserRepository userRepository;

    @GetMapping
    public ResponseEntity<List<PlaylistResponse>> getUserPlaylists(Authentication authentication) {
        User user = getCurrentUser(authentication);
        List<Playlist> playlists = playlistService.getUserPlaylists(user.getId());
        return ResponseEntity.ok(playlists.stream().map(this::mapToResponse).toList());
    }

    @GetMapping("/{id}")
    public ResponseEntity<PlaylistResponse> getPlaylistById(@PathVariable Long id) {
        Playlist playlist = playlistService.getPlaylistById(id)
                .orElseThrow(() -> new RuntimeException("Playlist not found"));
        return ResponseEntity.ok(mapToResponse(playlist));
    }

    @PostMapping
    public ResponseEntity<PlaylistResponse> createPlaylist(
            Authentication authentication,
            @Valid @RequestBody PlaylistRequest request) {
        User user = getCurrentUser(authentication);
        Playlist playlist = playlistService.createPlaylist(user.getId(), request.getName(), request.getDescription());
        return ResponseEntity.ok(mapToResponse(playlist));
    }

    @PutMapping("/{id}")
    public ResponseEntity<PlaylistResponse> updatePlaylist(
            @PathVariable Long id,
            @Valid @RequestBody PlaylistRequest request) {
        Playlist playlist = playlistService.updatePlaylist(id, request.getName(), request.getDescription());
        return ResponseEntity.ok(mapToResponse(playlist));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<?> deletePlaylist(@PathVariable Long id) {
        playlistService.deletePlaylist(id);
        return ResponseEntity.ok("Playlist deleted");
    }

    @PostMapping("/{playlistId}/tracks/{trackId}")
    public ResponseEntity<?> addTrackToPlaylist(
            @PathVariable Long playlistId,
            @PathVariable Long trackId) {
        playlistService.addTrackToPlaylist(playlistId, trackId);
        return ResponseEntity.ok("Track added to playlist");
    }

    @DeleteMapping("/{playlistId}/tracks/{trackId}")
    public ResponseEntity<?> removeTrackFromPlaylist(
            @PathVariable Long playlistId,
            @PathVariable Long trackId) {
        playlistService.removeTrackFromPlaylist(playlistId, trackId);
        return ResponseEntity.ok("Track removed from playlist");
    }

    @PutMapping("/{playlistId}/tracks/{trackId}/reorder")
    public ResponseEntity<?> reorderTrackInPlaylist(
            @PathVariable Long playlistId,
            @PathVariable Long trackId,
            @RequestParam int newPosition) {
        playlistService.reorderTrackInPlaylist(playlistId, trackId, newPosition);
        return ResponseEntity.ok("Track reordered");
    }

    @PostMapping("/favorites/{trackId}")
    public ResponseEntity<?> toggleFavorite(Authentication authentication, @PathVariable Long trackId) {
        User user = getCurrentUser(authentication);
        playlistService.toggleFavorite(user.getId(), trackId);
        boolean isFavorite = playlistService.isFavorite(user.getId(), trackId);
        return ResponseEntity.ok(Map.of("favorite", isFavorite));
    }

    @GetMapping("/favorites/check/{trackId}")
    public ResponseEntity<?> checkFavorite(Authentication authentication, @PathVariable Long trackId) {
        User user = getCurrentUser(authentication);
        boolean isFavorite = playlistService.isFavorite(user.getId(), trackId);
        return ResponseEntity.ok(Map.of("favorite", isFavorite));
    }

    @GetMapping("/favorites")
    public ResponseEntity<?> getFavorites(Authentication authentication) {
        User user = getCurrentUser(authentication);
        var fav = playlistService.getFavoritesPlaylist(user.getId());
        if (fav.isPresent()) {
            return ResponseEntity.ok(mapToResponse(fav.get()));
        }
        return ResponseEntity.ok(null);
    }

    @PostMapping("/dislike/{trackId}")
    public ResponseEntity<?> toggleDislike(Authentication authentication, @PathVariable Long trackId) {
        User user = getCurrentUser(authentication);
        playlistService.toggleDislike(user.getId(), trackId);
        boolean isDisliked = playlistService.isDisliked(user.getId(), trackId);
        return ResponseEntity.ok(Map.of("disliked", isDisliked));
    }

    @GetMapping("/dislike/check/{trackId}")
    public ResponseEntity<?> checkDislike(Authentication authentication, @PathVariable Long trackId) {
        User user = getCurrentUser(authentication);
        boolean isDisliked = playlistService.isDisliked(user.getId(), trackId);
        return ResponseEntity.ok(Map.of("disliked", isDisliked));
    }

    private PlaylistResponse mapToResponse(Playlist playlist) {
        List<TrackResponse> trackResponses = playlist.getTracks().stream()
                .map(this::mapTrackToResponse)
                .toList();

        return PlaylistResponse.builder()
                .id(playlist.getId())
                .name(playlist.getName())
                .description(playlist.getDescription())
                .coverImageUrl(playlist.getCoverImageUrl())
                .ownerUsername(playlist.getUser().getUsername())
                .tracks(trackResponses)
                .createdAt(playlist.getCreatedAt())
                .build();
    }

    private TrackResponse mapTrackToResponse(Track track) {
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
