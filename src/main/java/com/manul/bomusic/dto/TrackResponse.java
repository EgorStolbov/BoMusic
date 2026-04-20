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
public class TrackResponse {
    private Long id;
    private String title;
    private String artist;
    private String album;
    private String albumCoverUrl;
    private Integer durationSeconds;
    private Boolean available;
    private LocalDateTime createdAt;
    private Long playCount;
    private Long likesCount;
    private Long dislikesCount;
}
