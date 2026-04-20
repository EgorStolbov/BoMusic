package com.manul.bomusic.service;

import com.manul.bomusic.entity.Playlist;
import com.manul.bomusic.entity.PlaylistTrack;
import com.manul.bomusic.entity.Track;
import com.manul.bomusic.repository.PlaylistRepository;
import com.manul.bomusic.repository.PlaylistTrackRepository;
import com.manul.bomusic.repository.TrackRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class RecommendationService {

    private static final String FAVORITES_NAME = "Мне нравится";
    private static final String DISLIKES_NAME = "Не нравится";

    // ========== Веса для режима «ЕСТЬ избранное» ==========
    // Трек уже в избранном пользователя — предлагаем послушать снова
    private static final double WEIGHT_OWN_FAVORITE = 1000.0;
    // Исполнитель трека в списке избранных исполнителей пользователя
    private static final double WEIGHT_FAVORITE_ARTIST = 500.0;
    // Трек популярен среди похожих пользователей (совпадение избранных)
    private static final double WEIGHT_SIMILAR_USER = 100.0;
    // Популярность (playCount + likes) — лёгкий шум для разнообразия
    private static final double WEIGHT_POPULARITY_WHEN_FAVS = 5.0;
    // Штраф за дизлайки трека (глобальные) — небольшой
    private static final double WEIGHT_DISLIKES_WHEN_FAVS = 10.0;
    private static final long DISLIKE_THRESHOLD = 3;

    // ========== Штраф за автора дизлайкнутого трека ==========
    // Насколько сильно понижаем треки автора, которого пользователь дизлайкнул
    private static final double DISLIKED_ARTIST_PENALTY = 300.0;

    private final PlaylistRepository playlistRepository;
    private final PlaylistTrackRepository playlistTrackRepository;
    private final TrackRepository trackRepository;

    // --- Утилиты для безопасного доступа ---
    private static long safePlayCount(Track t) { return t.getPlayCount() != null ? t.getPlayCount() : 0L; }

    private long safeLikes(Track t) {
        Long c = playlistRepository.countFavoritesByTrackId(t.getId());
        return c != null ? c : 0L;
    }

    private long safeDislikes(Track t) {
        Long c = playlistRepository.countDislikesByTrackId(t.getId());
        return c != null ? c : 0L;
    }

    @Transactional(readOnly = true)
    public List<Track> getRecommendations(Long userId) {
        var ctx = buildUserContext(userId);

        // Если у пользователя нет избранных — возвращаем популярные треки
        if (ctx.userFavTrackIds.isEmpty()) {
            return getPopularTracks(ctx.dislikedTrackIds, ctx.dislikedArtists, 20);
        }

        return computePersonalizedRecommendations(ctx, Collections.emptySet(), 20);
    }

    /**
     * Рекомендации с исключением уже показанных треков (подгрузка следующей пачки).
     */
    @Transactional(readOnly = true)
    public List<Track> getRecommendationsWithExclusions(Long userId, Set<Long> excludedTrackIds) {
        var ctx = buildUserContext(userId);

        // Добавляем исключённые треки в дизлайки, чтобы они не попались
        ctx.dislikedTrackIds.addAll(excludedTrackIds);

        // Если нет избранных — популярные треки минус исключённые
        if (ctx.userFavTrackIds.isEmpty()) {
            return getPopularTracksWithExclusions(ctx.dislikedTrackIds, ctx.dislikedArtists, excludedTrackIds, 20);
        }

        return computePersonalizedRecommendations(ctx, excludedTrackIds, 20);
    }

    // ======================== Внутренние классы и методы ========================

    /**
     * Контекст пользователя: избранные треки, избранные авторы, дизлайки, авторы дизлайков.
     */
    private static class UserContext {
        final Set<Long> userFavTrackIds = new HashSet<>();
        final Set<String> userFavArtists = new HashSet<>();
        final Set<Long> dislikedTrackIds = new HashSet<>();
        final Set<String> dislikedArtists = new HashSet<>();
    }

    private UserContext buildUserContext(Long userId) {
        UserContext ctx = new UserContext();

        // Избранные треки и их авторы
        Playlist userFavorites = playlistRepository.findByUserIdAndName(userId, FAVORITES_NAME).orElse(null);
        if (userFavorites != null) {
            List<PlaylistTrack> favTracks = playlistTrackRepository.findByPlaylistIdOrderByPositionAsc(userFavorites.getId());
            for (PlaylistTrack pt : favTracks) {
                ctx.userFavTrackIds.add(pt.getTrack().getId());
                String artist = pt.getTrack().getArtist();
                if (artist != null && !artist.isBlank()) {
                    ctx.userFavArtists.add(artist.toLowerCase());
                }
            }
        }

        // Дизлайки и их авторы
        Playlist userDislikes = playlistRepository.findByUserIdAndName(userId, DISLIKES_NAME).orElse(null);
        if (userDislikes != null) {
            for (PlaylistTrack pt : playlistTrackRepository.findByPlaylistIdOrderByPositionAsc(userDislikes.getId())) {
                ctx.dislikedTrackIds.add(pt.getTrack().getId());
                String artist = pt.getTrack().getArtist();
                if (artist != null && !artist.isBlank()) {
                    ctx.dislikedArtists.add(artist.toLowerCase());
                }
            }
        }

        return ctx;
    }

    /**
     * Персонализированные рекомендации (когда у пользователя есть избранное).
     * Популярность играет минимальную роль, основной вес — избранные треки и их авторы.
     * Дизлайкнутые треки исключаются полностью, треки дизлайкнутых авторов получают огромный штраф.
     */
    private List<Track> computePersonalizedRecommendations(UserContext ctx, Set<Long> excludedTrackIds, int limit) {
        // Находим похожих пользователей
        Map<Long, Integer> userOverlap = findSimilarUsers(ctx.userFavTrackIds);

        // Все доступные треки для нормализации
        List<Track> allAvailable = trackRepository.findByAvailableTrueOrderByPlayCountDesc();
        long maxPlayCount = allAvailable.isEmpty() ? 1 : safePlayCount(allAvailable.get(0));
        if (maxPlayCount == 0) maxPlayCount = 1;

        long maxLikes = 1;
        long maxDislikes = 1;
        for (Track t : allAvailable) {
            long likes = safeLikes(t);
            long dl = safeDislikes(t);
            if (likes > maxLikes) maxLikes = likes;
            if (dl > maxDislikes) maxDislikes = dl;
        }

        Map<Long, Double> trackScores = new HashMap<>();
        Map<Long, Track> trackMap = new HashMap<>();

        for (Track track : allAvailable) {
            if (!track.getAvailable()) continue;

            // Полное исключение: дизлайкнутый трек
            if (ctx.dislikedTrackIds.contains(track.getId())) continue;
            // Полное исключение: уже показанный трек
            if (excludedTrackIds.contains(track.getId())) continue;

            String artist = track.getArtist();
            String artistLower = (artist != null && !artist.isBlank()) ? artist.toLowerCase() : null;

            // Полное исключение: трек дизлайкнутого автора
            if (artistLower != null && ctx.dislikedArtists.contains(artistLower)) continue;

            double score = 0.0;

            // --- Популярность: очень маленький вес (только для разнообразия) ---
            double playNorm = (double) safePlayCount(track) / maxPlayCount;
            double likesNorm = (double) safeLikes(track) / maxLikes;
            double dislikesNorm = (double) safeDislikes(track) / maxDislikes;

            score += (playNorm + likesNorm) * WEIGHT_POPULARITY_WHEN_FAVS;
            // Дизлайки — небольшой штраф
            if (safeDislikes(track) > DISLIKE_THRESHOLD) {
                double excess = (double) (safeDislikes(track) - DISLIKE_THRESHOLD);
                score -= (WEIGHT_DISLIKES_WHEN_FAVS * 0.3 + excess * 0.5);
            }

            // --- Трек из избранного пользователя (огромный вес) ---
            if (ctx.userFavTrackIds.contains(track.getId())) {
                score += WEIGHT_OWN_FAVORITE;
            }

            // --- Исполнитель из избранного (очень большой вес) ---
            if (artistLower != null && ctx.userFavArtists.contains(artistLower)) {
                score += WEIGHT_FAVORITE_ARTIST;
            }

            // --- Похожий пользователь ---
            for (Map.Entry<Long, Integer> entry : userOverlap.entrySet()) {
                Long similarUserId = entry.getKey();
                int overlap = entry.getValue();

                Playlist theirFavs = playlistRepository.findByUserIdAndName(similarUserId, FAVORITES_NAME).orElse(null);
                if (theirFavs == null) continue;

                for (PlaylistTrack pt : playlistTrackRepository.findByPlaylistIdOrderByPositionAsc(theirFavs.getId())) {
                    if (pt.getTrack().getId().equals(track.getId())) {
                        score += WEIGHT_SIMILAR_USER * overlap;
                        break;
                    }
                }
            }

            trackScores.merge(track.getId(), score, Double::sum);
            trackMap.putIfAbsent(track.getId(), track);
        }

        return selectFromPool(trackScores, trackMap, limit);
    }

    /**
     * Fallback: популярные треки, если у пользователя нет избранных.
     * Сортировка: playCount + likes - dislikes penalty.
     */
    private List<Track> getPopularTracks(Set<Long> dislikedTrackIds, Set<String> dislikedArtists, int limit) {
        List<Track> allTracks = trackRepository.findByAvailableTrueOrderByPlayCountDesc();

        long maxPlayCount = allTracks.isEmpty() ? 1 : safePlayCount(allTracks.get(0));
        if (maxPlayCount == 0) maxPlayCount = 1;

        long maxLikes = 1;
        long maxDislikes = 1;
        for (Track t : allTracks) {
            long likes = safeLikes(t);
            long dl = safeDislikes(t);
            if (likes > maxLikes) maxLikes = likes;
            if (dl > maxDislikes) maxDislikes = dl;
        }

        Map<Long, Double> scores = new HashMap<>();
        Map<Long, Track> trackMap = new HashMap<>();

        for (Track track : allTracks) {
            if (!track.getAvailable()) continue;
            if (dislikedTrackIds.contains(track.getId())) continue;
            String artist = track.getArtist();
            if (artist != null && !artist.isBlank() && dislikedArtists.contains(artist.toLowerCase())) continue;

            double score = 0.0;
            score += ((double) safePlayCount(track) / maxPlayCount) * 60.0;
            score += ((double) safeLikes(track) / maxLikes) * 30.0;

            long dislikesCount = safeDislikes(track);
            if (dislikesCount > DISLIKE_THRESHOLD) {
                score -= (dislikesCount - DISLIKE_THRESHOLD) * 5.0;
            }

            scores.put(track.getId(), score);
            trackMap.put(track.getId(), track);
        }

        return selectFromPool(scores, trackMap, limit);
    }

    /**
     * Популярные треки с исключением уже показанных.
     */
    private List<Track> getPopularTracksWithExclusions(
            Set<Long> dislikedTrackIds, Set<String> dislikedArtists,
            Set<Long> excludedTrackIds, int limit) {

        List<Track> allTracks = trackRepository.findByAvailableTrueOrderByPlayCountDesc();

        long maxPlayCount = allTracks.isEmpty() ? 1 : safePlayCount(allTracks.get(0));
        if (maxPlayCount == 0) maxPlayCount = 1;

        long maxLikes = 1;
        for (Track t : allTracks) {
            long likes = safeLikes(t);
            if (likes > maxLikes) maxLikes = likes;
        }

        Map<Long, Double> scores = new HashMap<>();
        Map<Long, Track> trackMap = new HashMap<>();

        for (Track track : allTracks) {
            if (!track.getAvailable()) continue;
            if (dislikedTrackIds.contains(track.getId())) continue;
            if (excludedTrackIds.contains(track.getId())) continue;
            String artist = track.getArtist();
            if (artist != null && !artist.isBlank() && dislikedArtists.contains(artist.toLowerCase())) continue;

            double score = 0.0;
            score += ((double) safePlayCount(track) / maxPlayCount) * 60.0;
            score += ((double) safeLikes(track) / maxLikes) * 30.0;

            long dislikesCount = safeDislikes(track);
            if (dislikesCount > DISLIKE_THRESHOLD) {
                score -= (dislikesCount - DISLIKE_THRESHOLD) * 5.0;
            }

            scores.put(track.getId(), score);
            trackMap.put(track.getId(), track);
        }

        return selectFromPool(scores, trackMap, limit);
    }

    /**
     * Находит пользователей с наибольшим пересечением избранных треков.
     * Возвращает Map: userId -> overlapCount (только для overlap >= 2).
     */
    private Map<Long, Integer> findSimilarUsers(Set<Long> userFavTrackIds) {
        Map<Long, Integer> overlapCounts = new HashMap<>();

        for (Long trackId : userFavTrackIds) {
            for (PlaylistTrack pt : playlistTrackRepository.findByTrackId(trackId)) {
                Long ownerId = pt.getPlaylist().getUser().getId();
                // userId не передан — фильтруем на уровне вызова если нужно
                overlapCounts.merge(ownerId, 1, Integer::sum);
            }
        }

        return overlapCounts.entrySet().stream()
                .filter(e -> e.getValue() >= 2)
                .collect(Collectors.toMap(Map.Entry::getKey, Map.Entry::getValue));
    }

    /**
     * Отбирает топ-N треков из пула с перемешиванием.
     */
    private List<Track> selectFromPool(Map<Long, Double> scores, Map<Long, Track> trackMap, int limit) {
        int poolSize = Math.min(limit * 2, scores.size());
        // Берём расширенный пул для разнообразия
        int extendedPool = Math.max(poolSize, limit * 2);

        List<Track> pool = scores.entrySet().stream()
                .sorted(Map.Entry.<Long, Double>comparingByValue().reversed())
                .limit(extendedPool)
                .map(e -> trackMap.get(e.getKey()))
                .filter(Objects::nonNull)
                .collect(Collectors.toList());

        Collections.shuffle(pool);

        return pool.stream().limit(limit).collect(Collectors.toList());
    }
}
