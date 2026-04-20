package com.manul.bomusic.repository;

import com.manul.bomusic.entity.Playlist;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface PlaylistRepository extends JpaRepository<Playlist, Long> {

    List<Playlist> findByUserId(Long userId);

    List<Playlist> findByNameContainingIgnoreCase(String name);

    Optional<Playlist> findByUserIdAndName(Long userId, String name);

    @Query("SELECT COUNT(pt) FROM Playlist p JOIN PlaylistTrack pt ON p.id = pt.playlist.id WHERE p.name = 'Мне нравится' AND pt.track.id = :trackId")
    Long countFavoritesByTrackId(@Param("trackId") Long trackId);

    @Query("SELECT COUNT(pt) FROM Playlist p JOIN PlaylistTrack pt ON p.id = pt.playlist.id WHERE p.name = 'Не нравится' AND pt.track.id = :trackId")
    Long countDislikesByTrackId(@Param("trackId") Long trackId);
}
