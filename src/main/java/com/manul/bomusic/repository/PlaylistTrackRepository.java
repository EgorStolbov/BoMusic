package com.manul.bomusic.repository;

import com.manul.bomusic.entity.PlaylistTrack;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface PlaylistTrackRepository extends JpaRepository<PlaylistTrack, Long> {

    Optional<PlaylistTrack> findByPlaylistIdAndTrackId(Long playlistId, Long trackId);

    List<PlaylistTrack> findByPlaylistIdOrderByPositionAsc(Long playlistId);

    void deleteByPlaylistIdAndTrackId(Long playlistId, Long trackId);

    List<PlaylistTrack> findByTrackId(Long trackId);

    List<PlaylistTrack> findByPlaylistName(String playlistName);
}
