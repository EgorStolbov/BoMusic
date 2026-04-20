package com.manul.bomusic.service;

import com.manul.bomusic.dto.*;
import com.manul.bomusic.entity.Album;
import com.manul.bomusic.entity.Artist;
import com.manul.bomusic.entity.Track;
import com.manul.bomusic.entity.User;
import com.manul.bomusic.repository.AlbumRepository;
import com.manul.bomusic.repository.ArtistRepository;
import com.manul.bomusic.repository.TrackRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class ArtistService {

    private final ArtistRepository artistRepository;
    private final TrackRepository trackRepository;
    private final AlbumRepository albumRepository;

    @Transactional(readOnly = true)
    public List<ArtistResponse> getAllArtists() {
        List<Artist> artists = artistRepository.findAll();
        return artists.stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public ArtistResponse getArtistById(Long id) {
        Artist artist = artistRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Artist not found"));
        return toResponseWithTracks(artist);
    }

    @Transactional(readOnly = true)
    public ArtistResponse getArtistByName(String name) {
        Artist artist = artistRepository.findByNameIgnoreCase(name)
                .orElseThrow(() -> new RuntimeException("Artist not found"));
        return toResponseWithTracks(artist);
    }

    @Transactional(readOnly = true)
    public List<ArtistResponse> searchArtists(String query) {
        List<Artist> artists = artistRepository.searchByName(query);
        return artists.stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional
    public ArtistResponse createArtist(ArtistRequest request, User createdBy) {
        if (artistRepository.existsByNameIgnoreCase(request.getName())) {
            throw new RuntimeException("Artist with this name already exists");
        }

        Artist artist = Artist.builder()
                .name(request.getName())
                .bio(request.getBio())
                .imageUrl(request.getImageUrl())
                .createdBy(createdBy)
                .build();

        artist = artistRepository.save(artist);
        return toResponse(artist);
    }

    @Transactional
    public ArtistResponse updateArtist(Long id, ArtistRequest request) {
        Artist artist = artistRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Artist not found"));

        artist.setName(request.getName());
        artist.setBio(request.getBio());
        artist.setImageUrl(request.getImageUrl());

        artist = artistRepository.save(artist);
        return toResponse(artist);
    }

    @Transactional
    public void deleteArtist(Long id) {
        if (!artistRepository.existsById(id)) {
            throw new RuntimeException("Artist not found");
        }
        artistRepository.deleteById(id);
    }

    private static final String ARTIST_IMAGES_DIR = System.getProperty("user.dir") + "/uploads/artists/";

    @Transactional
    public ArtistResponse uploadImage(Long artistId, MultipartFile file) throws IOException {
        Artist artist = artistRepository.findById(artistId)
                .orElseThrow(() -> new RuntimeException("Artist not found"));

        if (file.isEmpty()) {
            throw new RuntimeException("File is empty");
        }

        Path imagesPath = Paths.get(ARTIST_IMAGES_DIR);
        if (!Files.exists(imagesPath)) {
            Files.createDirectories(imagesPath);
        }

        String originalFilename = file.getOriginalFilename();
        String extension = originalFilename != null && originalFilename.contains(".")
                ? originalFilename.substring(originalFilename.lastIndexOf("."))
                : ".jpg";
        String fileName = "artist_" + artistId + "_" + UUID.randomUUID() + extension;
        Path filePath = imagesPath.resolve(fileName);

        // Delete old image if exists
        if (artist.getImageUrl() != null) {
            Files.deleteIfExists(Paths.get(artist.getImageUrl()));
        }

        Files.copy(file.getInputStream(), filePath);

        artist.setImageUrl(filePath.toString());
        artist = artistRepository.save(artist);
        return toResponse(artist);
    }

    private ArtistResponse toResponse(Artist artist) {
        String imageUrl = artist.getImageUrl() != null ? "/api/artists/" + artist.getId() + "/image" : null;

        return ArtistResponse.builder()
                .id(artist.getId())
                .name(artist.getName())
                .bio(artist.getBio())
                .imageUrl(imageUrl)
                .createdAt(artist.getCreatedAt())
                .updatedAt(artist.getUpdatedAt())
                .tracksCount(getTracksCountByArtist(artist))
                .build();
    }

    private ArtistResponse toResponseWithTracks(Artist artist) {
        List<Track> tracks = trackRepository.findByAvailableTrueAndArtistEqualsIgnoreCaseOrderByPlayCountDesc(artist.getName());
        String imageUrl = artist.getImageUrl() != null ? "/api/artists/" + artist.getId() + "/image" : null;

        List<TrackResponse> trackResponses = tracks.stream()
                .map(this::toTrackResponse)
                .toList();

        List<Album> albums = albumRepository.findByArtistEqualsIgnoreCaseOrderByCreatedAtDesc(artist.getName());
        List<AlbumResponse> albumResponses = albums.stream()
                .map(album -> toAlbumResponse(album, artist.getName()))
                .toList();

        return ArtistResponse.builder()
                .id(artist.getId())
                .name(artist.getName())
                .bio(artist.getBio())
                .imageUrl(imageUrl)
                .createdAt(artist.getCreatedAt())
                .updatedAt(artist.getUpdatedAt())
                .albums(albumResponses)
                .tracks(trackResponses)
                .tracksCount((long) trackResponses.size())
                .albumsCount((long) albumResponses.size())
                .build();
    }

    private Long getTracksCountByArtist(Artist artist) {
        return trackRepository.countByAvailableTrueAndArtistEqualsIgnoreCase(artist.getName());
    }

    private AlbumResponse toAlbumResponse(Album album, String artistName) {
        String coverUrl = album.getCoverImageUrl() != null ? "/api/tracks/album/" + album.getId() + "/cover" : null;

        long tracksCount = trackRepository.findByAvailableTrueAndArtistEqualsIgnoreCaseOrderByPlayCountDesc(artistName)
                .stream()
                .filter(t -> t.getAlbum() != null && t.getAlbum().getId().equals(album.getId()))
                .count();

        return AlbumResponse.builder()
                .id(album.getId())
                .title(album.getTitle())
                .artist(album.getArtist())
                .coverImageUrl(coverUrl)
                .tracksCount(tracksCount)
                .createdAt(album.getCreatedAt())
                .build();
    }

    private TrackResponse toTrackResponse(Track track) {
        String albumCoverUrl = track.getAlbum() != null && track.getAlbum().getCoverImageUrl() != null
                ? "/api/tracks/" + track.getId() + "/cover"
                : null;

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
                .likesCount(track.getLikesCount())
                .dislikesCount(track.getDislikesCount())
                .build();
    }
}
