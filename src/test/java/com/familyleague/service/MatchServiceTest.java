package com.familyleague.service;

import com.familyleague.dto.request.CreateMatchRequest;
import com.familyleague.dto.response.MatchResponse;
import com.familyleague.entity.League;
import com.familyleague.entity.Match;
import com.familyleague.entity.Season;
import com.familyleague.entity.Team;
import com.familyleague.enums.MatchStatus;
import com.familyleague.enums.SeasonStatus;
import com.familyleague.exception.BusinessException;
import com.familyleague.repository.MatchRepository;
import com.familyleague.repository.SeasonRepository;
import com.familyleague.service.impl.MatchServiceImpl;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.Instant;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class MatchServiceTest {

    @Mock private MatchRepository matchRepository;
    @Mock private SeasonRepository seasonRepository;
    @Mock private SeasonService seasonService;
    @Mock private SeasonTeamService seasonTeamService;
    @Mock private TeamService teamService;

    @InjectMocks
    private MatchServiceImpl matchService;

    private Season mockSeason(UUID id) {
        League l = League.builder().name("IPL").sport("CRICKET").build();
        Season s = Season.builder().league(l).name("IPL 2024").startDate(LocalDate.now())
                .status(SeasonStatus.IN_PROGRESS).build();
        s.setId(id);
        return s;
    }

    private Team mockTeam(UUID id, String name) {
        Team t = Team.builder().name(name).shortName(name.substring(0, 2)).build();
        t.setId(id);
        return t;
    }

    @Test
    void createMatch_setsLockTimeCorrectly() {
        ReflectionTestUtils.setField(matchService, "matchLockHours", 1);
        ReflectionTestUtils.setField(matchService, "leagueLockHours", 4);

        UUID seasonId = UUID.randomUUID();
        UUID homeId = UUID.randomUUID();
        UUID awayId = UUID.randomUUID();
        Season season = mockSeason(seasonId);
        Team home = mockTeam(homeId, "Mumbai Indians");
        Team away = mockTeam(awayId, "Chennai Super Kings");
        Instant startTime = Instant.now().plus(48, ChronoUnit.HOURS);

        when(seasonService.getSeasonEntity(seasonId)).thenReturn(season);
        doNothing().when(seasonService).assertNotClosed(seasonId);
        doNothing().when(seasonTeamService).assertTeamInSeason(seasonId, homeId);
        doNothing().when(seasonTeamService).assertTeamInSeason(seasonId, awayId);
        when(matchRepository.existsBySeasonIdAndMatchNumberAndDeletedFalse(seasonId, 1)).thenReturn(false);
        when(teamService.getTeamEntity(homeId)).thenReturn(home);
        when(teamService.getTeamEntity(awayId)).thenReturn(away);
        when(matchRepository.existsBySeasonIdAndDeletedFalse(seasonId)).thenReturn(false);

        Match saved = Match.builder().season(season).homeTeam(home).awayTeam(away)
                .matchNumber(1).startTime(startTime)
                .lockTime(startTime.minus(1, ChronoUnit.HOURS)).build();
        when(matchRepository.save(any(Match.class))).thenReturn(saved);
        when(seasonRepository.save(any(Season.class))).thenReturn(season);

        CreateMatchRequest req = new CreateMatchRequest();
        req.setHomeTeamId(homeId);
        req.setAwayTeamId(awayId);
        req.setMatchNumber(1);
        req.setStartTime(startTime);

        MatchResponse resp = matchService.createMatch(seasonId, req);
        assertThat(resp.getLockTime()).isEqualTo(startTime.minus(1, ChronoUnit.HOURS));
    }

    @Test
    void createMatch_sameTeams_throws400() {
        ReflectionTestUtils.setField(matchService, "matchLockHours", 1);
        ReflectionTestUtils.setField(matchService, "leagueLockHours", 4);

        UUID seasonId = UUID.randomUUID();
        UUID teamId = UUID.randomUUID();
        Season season = mockSeason(seasonId);

        when(seasonService.getSeasonEntity(seasonId)).thenReturn(season);
        doNothing().when(seasonService).assertNotClosed(seasonId);

        CreateMatchRequest req = new CreateMatchRequest();
        req.setHomeTeamId(teamId);
        req.setAwayTeamId(teamId);
        req.setMatchNumber(1);
        req.setStartTime(Instant.now().plus(48, ChronoUnit.HOURS));

        assertThatThrownBy(() -> matchService.createMatch(seasonId, req))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("different");
    }

    @Test
    void updateMatchStatus_invalidTransition_throws() {
        UUID id = UUID.randomUUID();
        Season season = mockSeason(UUID.randomUUID());
        Team home = mockTeam(UUID.randomUUID(), "MI");
        Team away = mockTeam(UUID.randomUUID(), "CSK");
        Match match = Match.builder().season(season).homeTeam(home).awayTeam(away)
                .matchNumber(1).startTime(Instant.now()).lockTime(Instant.now())
                .status(MatchStatus.COMPLETED).build();
        when(matchRepository.findByIdAndDeletedFalse(id)).thenReturn(Optional.of(match));

        assertThatThrownBy(() -> matchService.updateMatchStatus(id, MatchStatus.LIVE))
                .isInstanceOf(BusinessException.class);
    }
}
