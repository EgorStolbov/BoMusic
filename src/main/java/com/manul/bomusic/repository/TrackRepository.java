package com.manul.bomusic.repository;

import com.manul.bomusic.entity.Track;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface TrackRepository extends JpaRepository<Track, Long> {

    List<Track> findByTitleContainingIgnoreCase(String title);

    List<Track> findByArtistContainingIgnoreCase(String artist);

    @Query("SELECT t FROM Track t WHERE LOWER(t.title) LIKE LOWER(CONCAT('%', :query, '%')) OR LOWER(t.artist) LIKE LOWER(CONCAT('%', :query, '%'))")
    List<Track> searchByTitleOrArtist(String query);

    @Query("SELECT t FROM Track t WHERE t.available = true ORDER BY t.playCount DESC")
    List<Track> findByAvailableTrueOrderByPlayCountDesc();

    @Query("SELECT t FROM Track t WHERE t.available = true AND LOWER(t.artist) IN :artists ORDER BY t.playCount DESC")
    List<Track> findByAvailableTrueAndArtistInIgnoreCaseOrderByPlayCountDesc(List<String> artists);

    @Query("SELECT t FROM Track t WHERE t.available = true AND (t.artist IS NULL OR LOWER(t.artist) NOT IN :artists) ORDER BY t.playCount DESC")
    List<Track> findByAvailableTrueAndArtistNotInIgnoreCaseOrderByPlayCountDesc(List<String> artists);

    @Query("SELECT t FROM Track t WHERE t.available = true ORDER BY FUNCTION('random')")
    List<Track> findByAvailableTrueRandom();

    @Query("SELECT COUNT(t) FROM Track t WHERE t.available = true")
    long countAvailableTracks();

    @Query("SELECT t FROM Track t WHERE t.available = true AND LOWER(t.artist) = LOWER(:artist) ORDER BY t.playCount DESC")
    List<Track> findByAvailableTrueAndArtistEqualsIgnoreCaseOrderByPlayCountDesc(@Param("artist") String artist);

    @Query("SELECT COUNT(t) FROM Track t WHERE t.available = true AND LOWER(t.artist) = LOWER(:artist)")
    long countByAvailableTrueAndArtistEqualsIgnoreCase(@Param("artist") String artist);
}
