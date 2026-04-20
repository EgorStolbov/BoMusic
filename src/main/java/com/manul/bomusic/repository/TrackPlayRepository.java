package com.manul.bomusic.repository;

import com.manul.bomusic.entity.TrackPlay;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.Optional;

@Repository
public interface TrackPlayRepository extends JpaRepository<TrackPlay, Long> {

    @Query("SELECT COUNT(tp) FROM TrackPlay tp WHERE tp.track.id = :trackId")
    Long countByTrackId(@Param("trackId") Long trackId);

    @Query("SELECT COUNT(tp) FROM TrackPlay tp WHERE tp.track.id = :trackId AND tp.user.id = :userId AND tp.playedAt >= :since")
    Long countByTrackIdAndUserIdAndPlayedAtAfter(@Param("trackId") Long trackId, @Param("userId") Long userId, @Param("since") LocalDateTime since);

    Optional<TrackPlay> findByTrackIdAndUserIdAndPlayedAt(Long trackId, Long userId, LocalDateTime playedAt);
}
