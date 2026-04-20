package com.manul.bomusic.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.CreationTimestamp;

import java.time.LocalDateTime;

@Entity
@Table(name = "track_plays", uniqueConstraints = {
    @UniqueConstraint(columnNames = {"track_id", "user_id", "played_at"})
})
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class TrackPlay {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "track_id", nullable = false)
    private Track track;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id")
    private User user;

    @Column(name = "played_at", nullable = false)
    @CreationTimestamp
    private LocalDateTime playedAt;
}
