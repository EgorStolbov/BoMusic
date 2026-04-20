package com.manul.bomusic.controller;

import com.manul.bomusic.dto.ArtistRequest;
import com.manul.bomusic.dto.ArtistResponse;
import com.manul.bomusic.entity.Artist;
import com.manul.bomusic.entity.User;
import com.manul.bomusic.repository.ArtistRepository;
import com.manul.bomusic.repository.UserRepository;
import com.manul.bomusic.service.ArtistService;
import lombok.RequiredArgsConstructor;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/artists")
@RequiredArgsConstructor
public class ArtistController {

    private final ArtistService artistService;
    private final UserRepository userRepository;
    private final ArtistRepository artistRepository;

    @GetMapping("/public")
    public ResponseEntity<List<ArtistResponse>> getAllArtists() {
        List<ArtistResponse> artists = artistService.getAllArtists();
        return ResponseEntity.ok(artists);
    }

    @GetMapping("/public/search")
    public ResponseEntity<List<ArtistResponse>> searchArtists(@RequestParam String query) {
        List<ArtistResponse> artists = artistService.searchArtists(query);
        return ResponseEntity.ok(artists);
    }

    @GetMapping("/public/{id}")
    public ResponseEntity<ArtistResponse> getArtistById(@PathVariable Long id) {
        ArtistResponse artist = artistService.getArtistById(id);
        return ResponseEntity.ok(artist);
    }

    @GetMapping("/public/by-name")
    public ResponseEntity<ArtistResponse> getArtistByName(@RequestParam String name) {
        ArtistResponse artist = artistService.getArtistByName(name);
        return ResponseEntity.ok(artist);
    }

    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ArtistResponse> createArtist(
            @RequestBody ArtistRequest request,
            Authentication authentication) {
        User user = getCurrentUser(authentication);
        ArtistResponse artist = artistService.createArtist(request, user);
        return ResponseEntity.status(HttpStatus.CREATED).body(artist);
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ArtistResponse> updateArtist(
            @PathVariable Long id,
            @RequestBody ArtistRequest request) {
        ArtistResponse artist = artistService.updateArtist(id, request);
        return ResponseEntity.ok(artist);
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<?> deleteArtist(@PathVariable Long id) {
        artistService.deleteArtist(id);
        return ResponseEntity.ok(Map.of("message", "Artist deleted successfully"));
    }

    @PostMapping(value = "/{id}/image", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ArtistResponse> uploadImage(
            @PathVariable Long id,
            @RequestParam("file") MultipartFile file) throws Exception {
        ArtistResponse artist = artistService.uploadImage(id, file);
        return ResponseEntity.ok(artist);
    }

    @GetMapping("/{id}/image")
    public ResponseEntity<Resource> getImage(@PathVariable Long id) {
        Artist artist = artistRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Artist not found"));

        if (artist.getImageUrl() == null) {
            return ResponseEntity.notFound().build();
        }

        Resource resource = new FileSystemResource(artist.getImageUrl());
        return ResponseEntity.ok()
                .contentType(MediaType.IMAGE_JPEG)
                .body(resource);
    }

    private User getCurrentUser(Authentication authentication) {
        return userRepository.findByUsername(authentication.getName())
                .orElseThrow(() -> new RuntimeException("User not found"));
    }
}
