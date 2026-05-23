package com.familyleague.service.impl;

import com.familyleague.dto.response.SeasonTeamResponse;
import com.familyleague.dto.response.TeamResponse;
import com.familyleague.entity.Season;
import com.familyleague.entity.SeasonTeam;
import com.familyleague.entity.Team;
import com.familyleague.exception.BusinessException;
import com.familyleague.repository.SeasonTeamRepository;
import com.familyleague.service.SeasonService;
import com.familyleague.service.SeasonTeamService;
import com.familyleague.service.TeamService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class SeasonTeamServiceImpl implements SeasonTeamService {

    private final SeasonTeamRepository seasonTeamRepository;
    private final SeasonService seasonService;
    private final TeamService teamService;

    @Override
    @Transactional
    public SeasonTeamResponse assignTeamToSeason(UUID seasonId, UUID teamId) {
        seasonService.assertNotClosed(seasonId);
        Team team = teamService.getTeamEntity(teamId);
        Season season = seasonService.getSeasonEntity(seasonId);

        if (seasonTeamRepository.existsBySeasonIdAndTeamIdAndDeletedFalse(seasonId, teamId)) {
            throw new BusinessException("Team is already assigned to this season", HttpStatus.CONFLICT);
        }

        SeasonTeam st = SeasonTeam.builder().season(season).team(team).build();
        seasonTeamRepository.save(st);
        log.info("Team {} assigned to season {}", teamId, seasonId);

        return SeasonTeamResponse.builder()
                .seasonId(seasonId)
                .teamId(team.getId())
                .teamName(team.getName())
                .shortName(team.getShortName())
                .logoUrl(team.getLogoUrl())
                .build();
    }

    @Override
    @Transactional
    public void removeTeamFromSeason(UUID seasonId, UUID teamId) {
        seasonService.assertNotClosed(seasonId);
        SeasonTeam st = seasonTeamRepository.findBySeasonIdAndTeamIdAndDeletedFalse(seasonId, teamId)
                .orElseThrow(() -> new BusinessException("Team is not assigned to this season", HttpStatus.NOT_FOUND));
        st.setDeleted(true);
        seasonTeamRepository.save(st);
        log.info("Team {} removed from season {}", teamId, seasonId);
    }

    @Override
    public List<TeamResponse> getTeamsInSeason(UUID seasonId) {
        return seasonTeamRepository.findAllBySeasonIdAndDeletedFalse(seasonId)
                .stream()
                .map(st -> TeamResponse.builder()
                        .id(st.getTeam().getId())
                        .name(st.getTeam().getName())
                        .shortName(st.getTeam().getShortName())
                        .logoUrl(st.getTeam().getLogoUrl())
                        .build())
                .toList();
    }

    @Override
    public void assertTeamInSeason(UUID seasonId, UUID teamId) {
        if (!seasonTeamRepository.existsBySeasonIdAndTeamIdAndDeletedFalse(seasonId, teamId)) {
            throw new BusinessException("Team is not assigned to this season", HttpStatus.BAD_REQUEST);
        }
    }
}
