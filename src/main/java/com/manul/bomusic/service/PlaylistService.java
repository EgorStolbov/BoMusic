package com.manul.bomusic.service;

import com.manul.bomusic.entity.*;
import com.manul.bomusic.repository.*;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

@Service
@RequiredArgsConstructor
public class PlaylistService {

    private static final String FAVORITES_NAME = "Мне нравится";
    private static final String DISLIKES_NAME = "Не нравится";

    private final PlaylistRepository playlistRepository;
    private final TrackRepository trackRepository;
    private final PlaylistTrackRepository playlistTrackRepository;
    private final UserRepository userRepository;

    @Transactional(readOnly = true)
    public List<Playlist> getUserPlaylists(Long userId) {
        return playlistRepository.findByUserId(userId).stream()
                .filter(pl -> !FAVORITES_NAME.equals(pl.getName()) && !DISLIKES_NAME.equals(pl.getName()))
                .toList();
    }

    @Transactional(readOnly = true)
    public Optional<Playlist> getPlaylistById(Long playlistId) {
        return playlistRepository.findById(playlistId);
    }

    @Transactional
    public Playlist createPlaylist(Long userId, String name, String description) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new RuntimeException("User not found"));

        Playlist playlist = Playlist.builder()
                .name(name)
                .description(description)
                .user(user)
                .build();

        return playlistRepository.save(playlist);
    }

    @Transactional
    public Playlist updatePlaylist(Long playlistId, String name, String description) {
        Playlist playlist = playlistRepository.findById(playlistId)
                .orElseThrow(() -> new RuntimeException("Playlist not found"));

        if (name != null) {
            playlist.setName(name);
        }
        if (description != null) {
            playlist.setDescription(description);
        }

        return playlistRepository.save(playlist);
    }

    @Transactional
    public void deletePlaylist(Long playlistId) {
        if (!playlistRepository.existsById(playlistId)) {
            throw new RuntimeException("Playlist not found");
        }
        playlistRepository.deleteById(playlistId);
    }

    @Transactional
    public void addTrackToPlaylist(Long playlistId, Long trackId) {
        Playlist playlist = playlistRepository.findById(playlistId)
                .orElseThrow(() -> new RuntimeException("Playlist not found"));

        Track track = trackRepository.findById(trackId)
                .orElseThrow(() -> new RuntimeException("Track not found"));

        if (playlistTrackRepository.findByPlaylistIdAndTrackId(playlistId, trackId).isPresent()) {
            throw new RuntimeException("Track already in playlist");
        }

        int maxPosition = playlistTrackRepository.findByPlaylistIdOrderByPositionAsc(playlistId)
                .stream()
                .mapToInt(PlaylistTrack::getPosition)
                .max()
                .orElse(-1) + 1;

        PlaylistTrack playlistTrack = PlaylistTrack.builder()
                .playlist(playlist)
                .track(track)
                .position(maxPosition)
                .build();

        playlistTrackRepository.save(playlistTrack);
    }

    @Transactional
    public void removeTrackFromPlaylist(Long playlistId, Long trackId) {
        playlistTrackRepository.deleteByPlaylistIdAndTrackId(playlistId, trackId);
    }

    @Transactional
    public void reorderTrackInPlaylist(Long playlistId, Long trackId, int newPosition) {
        PlaylistTrack playlistTrack = playlistTrackRepository
                .findByPlaylistIdAndTrackId(playlistId, trackId)
                .orElseThrow(() -> new RuntimeException("Track not found in playlist"));

        List<PlaylistTrack> allTracks = playlistTrackRepository.findByPlaylistIdOrderByPositionAsc(playlistId);

        int oldPosition = playlistTrack.getPosition();
        playlistTrack.setPosition(newPosition);

        for (PlaylistTrack pt : allTracks) {
            if (pt.getId().equals(playlistTrack.getId())) {
                continue;
            }

            if (oldPosition < newPosition) {
                if (pt.getPosition() > oldPosition && pt.getPosition() <= newPosition) {
                    pt.setPosition(pt.getPosition() - 1);
                }
            } else {
                if (pt.getPosition() >= newPosition && pt.getPosition() < oldPosition) {
                    pt.setPosition(pt.getPosition() + 1);
                }
            }
        }

        playlistTrackRepository.saveAll(allTracks);
    }

    @Transactional
    public Playlist getOrCreateFavoritesPlaylist(Long userId) {
        return playlistRepository.findByUserIdAndName(userId, FAVORITES_NAME)
                .orElseGet(() -> {
                    User user = userRepository.findById(userId)
                            .orElseThrow(() -> new RuntimeException("User not found"));
                    Playlist favorites = Playlist.builder()
                            .name(FAVORITES_NAME)
                            .description("Любимые треки")
                            .user(user)
                            .build();
                    return playlistRepository.save(favorites);
                });
    }

    @Transactional(readOnly = true)
    public Optional<Playlist> getFavoritesPlaylist(Long userId) {
        return playlistRepository.findByUserIdAndName(userId, FAVORITES_NAME);
    }

    @Transactional
    public void toggleFavorite(Long userId, Long trackId) {
        Playlist favorites = getOrCreateFavoritesPlaylist(userId);
        Optional<PlaylistTrack> existing = playlistTrackRepository.findByPlaylistIdAndTrackId(favorites.getId(), trackId);

        if (existing.isPresent()) {
            playlistTrackRepository.delete(existing.get());
        } else {
            Track track = trackRepository.findById(trackId)
                    .orElseThrow(() -> new RuntimeException("Track not found"));

            int maxPosition = playlistTrackRepository.findByPlaylistIdOrderByPositionAsc(favorites.getId())
                    .stream()
                    .mapToInt(PlaylistTrack::getPosition)
                    .max()
                    .orElse(-1) + 1;

            PlaylistTrack playlistTrack = PlaylistTrack.builder()
                    .playlist(favorites)
                    .track(track)
                    .position(maxPosition)
                    .build();

            playlistTrackRepository.save(playlistTrack);
        }
    }

    @Transactional(readOnly = true)
    public boolean isFavorite(Long userId, Long trackId) {
        return playlistRepository.findByUserIdAndName(userId, FAVORITES_NAME)
                .flatMap(pl -> playlistTrackRepository.findByPlaylistIdAndTrackId(pl.getId(), trackId))
                .isPresent();
    }

    @Transactional
    public void toggleDislike(Long userId, Long trackId) {
        Playlist dislikes = getOrCreateDislikesPlaylist(userId);
        Optional<PlaylistTrack> existing = playlistTrackRepository.findByPlaylistIdAndTrackId(dislikes.getId(), trackId);

        if (existing.isPresent()) {
            playlistTrackRepository.delete(existing.get());
        } else {
            Track track = trackRepository.findById(trackId)
                    .orElseThrow(() -> new RuntimeException("Track not found"));

            int maxPosition = playlistTrackRepository.findByPlaylistIdOrderByPositionAsc(dislikes.getId())
                    .stream()
                    .mapToInt(PlaylistTrack::getPosition)
                    .max()
                    .orElse(-1) + 1;

            PlaylistTrack playlistTrack = PlaylistTrack.builder()
                    .playlist(dislikes)
                    .track(track)
                    .position(maxPosition)
                    .build();

            playlistTrackRepository.save(playlistTrack);
        }
    }

    @Transactional(readOnly = true)
    public boolean isDisliked(Long userId, Long trackId) {
        return playlistRepository.findByUserIdAndName(userId, DISLIKES_NAME)
                .flatMap(pl -> playlistTrackRepository.findByPlaylistIdAndTrackId(pl.getId(), trackId))
                .isPresent();
    }

    @Transactional
    public Playlist getOrCreateDislikesPlaylist(Long userId) {
        return playlistRepository.findByUserIdAndName(userId, DISLIKES_NAME)
                .orElseGet(() -> {
                    User user = userRepository.findById(userId)
                            .orElseThrow(() -> new RuntimeException("User not found"));
                    Playlist dislikes = Playlist.builder()
                            .name(DISLIKES_NAME)
                            .description("Исключённые треки")
                            .user(user)
                            .build();
                    return playlistRepository.save(dislikes);
                });
    }

    @Transactional(readOnly = true)
    public long countLikesForTrack(Long trackId) {
        return playlistRepository.countFavoritesByTrackId(trackId);
    }

    @Transactional(readOnly = true)
    public long countDislikesForTrack(Long trackId) {
        return playlistRepository.countDislikesByTrackId(trackId);
    }
}
