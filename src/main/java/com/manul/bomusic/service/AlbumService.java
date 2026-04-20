package com.manul.bomusic.service;

import com.manul.bomusic.dto.AlbumResponse;
import com.manul.bomusic.dto.TrackResponse;
import com.manul.bomusic.entity.Album;
import com.manul.bomusic.entity.Track;
import com.manul.bomusic.repository.AlbumRepository;
import com.manul.bomusic.repository.TrackRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class AlbumService {

    private final AlbumRepository albumRepository;
    private final TrackRepository trackRepository;

    @Transactional(readOnly = true)
    public AlbumResponse getAlbumById(Long id) {
        Album album = albumRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Album not found"));
        return toAlbumResponseWithTracks(album);
    }

    private AlbumResponse toAlbumResponseWithTracks(Album album) {
        String coverUrl = album.getCoverImageUrl() != null ? "/api/tracks/album/" + album.getId() + "/cover" : null;

        List<Track> tracks = trackRepository.findByAvailableTrueAndArtistEqualsIgnoreCaseOrderByPlayCountDesc(album.getArtist())
                .stream()
                .filter(t -> t.getAlbum() != null && t.getAlbum().getId().equals(album.getId()))
                .toList();

        List<TrackResponse> trackResponses = tracks.stream()
                .map(this::toTrackResponse)
                .toList();

        return AlbumResponse.builder()
                .id(album.getId())
                .title(album.getTitle())
                .artist(album.getArtist())
                .coverImageUrl(coverUrl)
                .tracksCount((long) trackResponses.size())
                .createdAt(album.getCreatedAt())
                .tracks(trackResponses)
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
