package com.manul.bomusic.repository;

import com.manul.bomusic.entity.Album;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface AlbumRepository extends JpaRepository<Album, Long> {

    Optional<Album> findByTitleAndArtist(String title, String artist);

    List<Album> findByTitleContainingIgnoreCase(String title);

    List<Album> findByArtistContainingIgnoreCase(String artist);

    @Query("SELECT a FROM Album a WHERE LOWER(a.artist) = LOWER(:artist) ORDER BY a.createdAt DESC")
    List<Album> findByArtistEqualsIgnoreCaseOrderByCreatedAtDesc(@Param("artist") String artist);
}
