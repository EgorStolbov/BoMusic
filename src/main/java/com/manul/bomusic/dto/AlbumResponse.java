package com.manul.bomusic.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AlbumResponse {
    private Long id;
    private String title;
    private String artist;
    private String coverImageUrl;
    private Long tracksCount;
    private LocalDateTime createdAt;
    private List<TrackResponse> tracks;
}
