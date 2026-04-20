package com.manul.bomusic.service;

import com.manul.bomusic.entity.Album;
import com.manul.bomusic.entity.PlaylistTrack;
import com.manul.bomusic.entity.Track;
import com.manul.bomusic.entity.User;
import com.manul.bomusic.repository.AlbumRepository;
import com.manul.bomusic.repository.PlaylistTrackRepository;
import com.manul.bomusic.repository.TrackRepository;
import com.manul.bomusic.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class TrackService {

    private final TrackRepository trackRepository;
    private final AlbumRepository albumRepository;
    private final UserRepository userRepository;
    private final PlaylistTrackRepository playlistTrackRepository;

    private static final String UPLOAD_DIR = System.getProperty("user.dir") + "/uploads/tracks/";
    private static final String COVERS_DIR = System.getProperty("user.dir") + "/uploads/covers/";

    @Transactional(readOnly = true)
    public List<Track> getAllAvailableTracks() {
        return trackRepository.findByAvailableTrueRandom();
    }

    @Transactional(readOnly = true)
    public List<Track> getAllAvailableTracksOrderByPlayCount() {
        return trackRepository.findByAvailableTrueOrderByPlayCountDesc();
    }

    @Transactional(readOnly = true)
    public List<Track> getTracksByFavoriteArtists(List<String> favoriteArtists) {
        if (favoriteArtists == null || favoriteArtists.isEmpty()) {
            return List.of();
        }
        List<String> lowerArtists = favoriteArtists.stream()
                .map(String::toLowerCase)
                .toList();
        return trackRepository.findByAvailableTrueAndArtistInIgnoreCaseOrderByPlayCountDesc(lowerArtists);
    }

    @Transactional(readOnly = true)
    public List<Track> getTracksExcludingArtists(List<String> excludedArtists) {
        if (excludedArtists == null || excludedArtists.isEmpty()) {
            return trackRepository.findByAvailableTrueOrderByPlayCountDesc();
        }
        List<String> lowerArtists = excludedArtists.stream()
                .map(String::toLowerCase)
                .toList();
        return trackRepository.findByAvailableTrueAndArtistNotInIgnoreCaseOrderByPlayCountDesc(lowerArtists);
    }

    @Transactional(readOnly = true)
    public List<String> getFavoriteArtists(Long userId, com.manul.bomusic.service.PlaylistService playlistService) {
        var favPlaylistOpt = playlistService.getFavoritesPlaylist(userId);
        if (favPlaylistOpt.isEmpty()) {
            return List.of();
        }
        Long playlistId = favPlaylistOpt.get().getId();
        List<PlaylistTrack> favTracks = playlistTrackRepository.findByPlaylistIdOrderByPositionAsc(playlistId);
        return favTracks.stream()
                .map(pt -> pt.getTrack().getArtist())
                .filter(artist -> artist != null && !artist.isBlank())
                .distinct()
                .toList();
    }

    @Transactional(readOnly = true)
    public Map<String, Object> getPaginatedTracks(Long userId, com.manul.bomusic.service.PlaylistService playlistService, int page, int size) {
        List<String> favoriteArtists = List.of();
        if (userId != null) {
            favoriteArtists = getFavoriteArtists(userId, playlistService);
        }

        List<Track> allTracks;
        long totalElements;

        if (favoriteArtists.isEmpty()) {
            // Нет избранных — просто пагинация по всем трекам, отсортированным по playCount
            allTracks = trackRepository.findByAvailableTrueOrderByPlayCountDesc();
        } else {
            // Есть избранные — сначала треки избранных исполнителей (по playCount),
            // потом остальные (тоже по playCount)
            List<String> lowerArtists = favoriteArtists.stream().map(String::toLowerCase).toList();
            List<Track> favTracks = trackRepository.findByAvailableTrueAndArtistInIgnoreCaseOrderByPlayCountDesc(lowerArtists);
            List<Track> otherTracks = trackRepository.findByAvailableTrueAndArtistNotInIgnoreCaseOrderByPlayCountDesc(lowerArtists);

            allTracks = new java.util.ArrayList<>(favTracks.size() + otherTracks.size());
            allTracks.addAll(favTracks);
            allTracks.addAll(otherTracks);
        }

        totalElements = allTracks.size();
        int fromIndex = Math.min(page * size, allTracks.size());
        int toIndex = Math.min(fromIndex + size, allTracks.size());
        List<Track> pageContent = allTracks.subList(fromIndex, toIndex);

        boolean hasNext = (page + 1) * size < totalElements;

        return Map.of(
                "content", pageContent,
                "totalElements", totalElements,
                "hasNext", hasNext
        );
    }

    @Transactional(readOnly = true)
    public Optional<Track> getTrackById(Long trackId) {
        return trackRepository.findById(trackId);
    }

    @Transactional(readOnly = true)
    public List<Track> searchTracks(String query) {
        return trackRepository.searchByTitleOrArtist(query);
    }

    @Transactional(readOnly = true)
    public List<Track> searchTracks(String query, int page, int size) {
        List<Track> all = trackRepository.searchByTitleOrArtist(query);
        int fromIndex = Math.min(page * size, all.size());
        int toIndex = Math.min(fromIndex + size, all.size());
        return all.subList(fromIndex, toIndex);
    }

    @Transactional
    public Track uploadTrack(Long userId, MultipartFile file, String title, String artist, String albumName) throws IOException {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new RuntimeException("User not found"));

        if (file.isEmpty()) {
            throw new RuntimeException("File is empty");
        }

        Path uploadPath = Paths.get(UPLOAD_DIR);
        if (!Files.exists(uploadPath)) {
            Files.createDirectories(uploadPath);
        }

        String originalFilename = file.getOriginalFilename();
        String extension = originalFilename != null && originalFilename.contains(".")
                ? originalFilename.substring(originalFilename.lastIndexOf("."))
                : ".mp3";
        String fileName = UUID.randomUUID() + extension;
        Path filePath = uploadPath.resolve(fileName);

        Files.copy(file.getInputStream(), filePath);

        // Find or create album
        Album album = null;
        String resolvedAlbumName = (albumName != null && !albumName.isBlank()) ? albumName : "Неизвестный альбом";

        if (artist != null && !artist.isBlank()) {
            album = albumRepository.findByTitleAndArtist(resolvedAlbumName, artist).orElse(null);
        }

        if (album == null) {
            album = Album.builder()
                    .title(resolvedAlbumName)
                    .artist(artist)
                    .uploadedBy(user)
                    .build();
            album = albumRepository.save(album);
        }

        Track track = Track.builder()
                .title(title != null ? title : originalFilename)
                .artist(artist)
                .album(album)
                .filePath(filePath.toString())
                .fileSize(file.getSize())
                .uploadedBy(user)
                .build();

        return trackRepository.save(track);
    }

    @Transactional
    public Track updateTrack(Long trackId, String title, String artist, String albumName, Boolean available) {
        Track track = trackRepository.findById(trackId)
                .orElseThrow(() -> new RuntimeException("Track not found"));

        if (title != null) track.setTitle(title);
        if (artist != null) track.setArtist(artist);
        if (available != null) track.setAvailable(available);

        // Handle album change
        if (albumName != null) {
            String resolvedAlbumName = albumName.isBlank() ? "Неизвестный альбом" : albumName;
            String trackArtist = artist != null ? artist : track.getArtist();
            Album newAlbum = albumRepository.findByTitleAndArtist(resolvedAlbumName, trackArtist).orElse(null);
            if (newAlbum == null) {
                newAlbum = Album.builder()
                        .title(resolvedAlbumName)
                        .artist(trackArtist)
                        .uploadedBy(track.getUploadedBy())
                        .build();
                newAlbum = albumRepository.save(newAlbum);
            }
            track.setAlbum(newAlbum);
        }

        return trackRepository.save(track);
    }

    @Transactional
    public void deleteTrack(Long trackId) {
        Track track = trackRepository.findById(trackId)
                .orElseThrow(() -> new RuntimeException("Track not found"));

        try {
            Files.deleteIfExists(Paths.get(track.getFilePath()));
        } catch (IOException e) {
            // Log warning but continue with database deletion
            System.err.println("Warning: Could not delete file: " + track.getFilePath());
        }

        trackRepository.delete(track);
    }

    @Transactional
    public Track uploadCover(Long trackId, MultipartFile file) throws IOException {
        Track track = trackRepository.findById(trackId)
                .orElseThrow(() -> new RuntimeException("Track not found"));

        if (file.isEmpty()) {
            throw new RuntimeException("File is empty");
        }

        Album album = track.getAlbum();
        if (album == null) {
            // Create album for this track
            album = Album.builder()
                    .title(track.getTitle())
                    .artist(track.getArtist())
                    .uploadedBy(track.getUploadedBy())
                    .build();
            album = albumRepository.save(album);
            track.setAlbum(album);
            trackRepository.save(track);
        }

        Path coverPath = Paths.get(COVERS_DIR);
        if (!Files.exists(coverPath)) {
            Files.createDirectories(coverPath);
        }

        String originalFilename = file.getOriginalFilename();
        String extension = originalFilename != null && originalFilename.contains(".")
                ? originalFilename.substring(originalFilename.lastIndexOf("."))
                : ".jpg";
        String fileName = "cover_" + album.getId() + "_" + UUID.randomUUID() + extension;
        Path filePath = coverPath.resolve(fileName);

        // Delete old cover if exists
        if (album.getCoverImageUrl() != null) {
            Files.deleteIfExists(Paths.get(album.getCoverImageUrl()));
        }

        Files.copy(file.getInputStream(), filePath);

        album.setCoverImageUrl(filePath.toString());
        albumRepository.save(album);

        return track;
    }
}
