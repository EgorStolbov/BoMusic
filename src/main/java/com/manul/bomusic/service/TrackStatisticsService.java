package com.manul.bomusic.service;

import com.manul.bomusic.entity.Track;
import com.manul.bomusic.entity.TrackPlay;
import com.manul.bomusic.entity.User;
import com.manul.bomusic.repository.TrackPlayRepository;
import com.manul.bomusic.repository.TrackRepository;
import com.manul.bomusic.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.Optional;

@Service
@RequiredArgsConstructor
public class TrackStatisticsService {

    private final TrackPlayRepository trackPlayRepository;
    private final TrackRepository trackRepository;
    private final UserRepository userRepository;

    @Transactional
    public void registerPlay(Long trackId, Long userId) {
        Track track = trackRepository.findById(trackId)
                .orElseThrow(() -> new RuntimeException("Track not found"));

        // Проверяем, не было ли уже прослушивания этого трека тем же пользователем в течение последнего часа
        LocalDateTime oneHourAgo = LocalDateTime.now().minusHours(1);
        Long recentPlays = trackPlayRepository.countByTrackIdAndUserIdAndPlayedAtAfter(trackId, userId, oneHourAgo);
        
        if (recentPlays > 0) {
            // Уже было прослушивание в течение часа, не регистрируем повторно
            return;
        }

        User user = userId != null ? userRepository.findById(userId)
                .orElseThrow(() -> new RuntimeException("User not found")) : null;

        TrackPlay trackPlay = TrackPlay.builder()
                .track(track)
                .user(user)
                .build();

        trackPlayRepository.save(trackPlay);

        // Увеличиваем счетчик в сущности Track
        track.setPlayCount(track.getPlayCount() + 1);
        trackRepository.save(track);
    }

    @Transactional(readOnly = true)
    public long getPlayCount(Long trackId) {
        return trackPlayRepository.countByTrackId(trackId);
    }
}
