package com.familyleague.service;

import com.familyleague.entity.League;
import com.familyleague.entity.Season;
import com.familyleague.entity.SeasonTeam;
import com.familyleague.entity.Team;
import com.familyleague.enums.SeasonStatus;
import com.familyleague.exception.BusinessException;
import com.familyleague.repository.SeasonTeamRepository;
import com.familyleague.service.impl.SeasonTeamServiceImpl;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;

import java.time.LocalDate;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class SeasonTeamServiceTest {

    @Mock
    private SeasonTeamRepository seasonTeamRepository;

    @Mock
    private SeasonService seasonService;

    @Mock
    private TeamService teamService;

    @InjectMocks
    private SeasonTeamServiceImpl seasonTeamService;

    private Team mockTeam(UUID id) {
        Team t = Team.builder().name("MI").shortName("MI").build();
        t.setId(id);
        return t;
    }

    private Season mockSeason(UUID id) {
        League l = League.builder().name("IPL").sport("CRICKET").build();
        Season s = Season.builder().league(l).name("IPL 2024").startDate(LocalDate.now()).build();
        s.setId(id);
        return s;
    }

    @Test
    void assignTeam_success() {
        UUID seasonId = UUID.randomUUID();
        UUID teamId = UUID.randomUUID();
        Team team = mockTeam(teamId);
        Season season = mockSeason(seasonId);

        doNothing().when(seasonService).assertNotClosed(seasonId);
        when(teamService.getTeamEntity(teamId)).thenReturn(team);
        when(seasonService.getSeasonEntity(seasonId)).thenReturn(season);
        when(seasonTeamRepository.existsBySeasonIdAndTeamIdAndDeletedFalse(seasonId, teamId)).thenReturn(false);
        when(seasonTeamRepository.save(any(SeasonTeam.class))).thenReturn(new SeasonTeam());

        var result = seasonTeamService.assignTeamToSeason(seasonId, teamId);
        assertThat(result.getTeamId()).isEqualTo(teamId);
    }

    @Test
    void assignTeam_duplicate_throws409() {
        UUID seasonId = UUID.randomUUID();
        UUID teamId = UUID.randomUUID();
        Team team = mockTeam(teamId);
        Season season = mockSeason(seasonId);

        doNothing().when(seasonService).assertNotClosed(seasonId);
        when(teamService.getTeamEntity(teamId)).thenReturn(team);
        when(seasonService.getSeasonEntity(seasonId)).thenReturn(season);
        when(seasonTeamRepository.existsBySeasonIdAndTeamIdAndDeletedFalse(seasonId, teamId)).thenReturn(true);

        assertThatThrownBy(() -> seasonTeamService.assignTeamToSeason(seasonId, teamId))
                .isInstanceOf(BusinessException.class)
                .satisfies(ex -> assertThat(((BusinessException) ex).getStatus()).isEqualTo(HttpStatus.CONFLICT));
    }

    @Test
    void assertTeamInSeason_notAssigned_throwsException() {
        UUID seasonId = UUID.randomUUID();
        UUID teamId = UUID.randomUUID();
        when(seasonTeamRepository.existsBySeasonIdAndTeamIdAndDeletedFalse(seasonId, teamId)).thenReturn(false);

        assertThatThrownBy(() -> seasonTeamService.assertTeamInSeason(seasonId, teamId))
                .isInstanceOf(BusinessException.class)
                .satisfies(ex -> assertThat(((BusinessException) ex).getStatus()).isEqualTo(HttpStatus.BAD_REQUEST));
    }

    @Test
    void removeTeamFromSeason_softDeletes() {
        UUID seasonId = UUID.randomUUID();
        UUID teamId = UUID.randomUUID();
        Team team = mockTeam(teamId);
        Season season = mockSeason(seasonId);
        SeasonTeam st = SeasonTeam.builder().season(season).team(team).build();

        doNothing().when(seasonService).assertNotClosed(seasonId);
        when(seasonTeamRepository.findBySeasonIdAndTeamIdAndDeletedFalse(seasonId, teamId))
                .thenReturn(Optional.of(st));
        when(seasonTeamRepository.save(any(SeasonTeam.class))).thenReturn(st);

        seasonTeamService.removeTeamFromSeason(seasonId, teamId);

        assertThat(st.isDeleted()).isTrue();
    }
}
