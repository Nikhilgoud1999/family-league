package com.familyleague.entity;

import com.familyleague.enums.LeagueStatus;
import jakarta.persistence.*;
import lombok.*;

import java.util.List;

@Entity
@Table(name = "leagues")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class League extends BaseEntity {

    @Column(nullable = false, unique = true, length = 100)
    private String name;

    @Column(columnDefinition = "TEXT")
    private String description;

    @Column(nullable = false, length = 50)
    private String sport;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    @Builder.Default
    private LeagueStatus status = LeagueStatus.ACTIVE;

    @OneToMany(mappedBy = "league", fetch = FetchType.LAZY)
    private List<Season> seasons;
}
