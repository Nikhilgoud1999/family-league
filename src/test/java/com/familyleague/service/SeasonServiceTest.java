package com.familyleague.service;

import com.familyleague.dto.request.CreateSeasonRequest;
import com.familyleague.dto.request.UpdateSeasonRequest;
import com.familyleague.dto.response.SeasonResponse;
import com.familyleague.entity.League;
import com.familyleague.entity.Season;
import com.familyleague.enums.SeasonStatus;
import com.familyleague.exception.BusinessException;
import com.familyleague.repository.LeagueRepository;
import com.familyleague.repository.SeasonRepository;
import com.familyleague.service.impl.SeasonServiceImpl;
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
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class SeasonServiceTest {

    @Mock
    private SeasonRepository seasonRepository;

    @Mock
    private LeagueRepository leagueRepository;

    @InjectMocks
    private SeasonServiceImpl seasonService;

    private League mockLeague(UUID id) {
        League l = League.builder().name("IPL").sport("CRICKET").build();
        l.setId(id);
        return l;
    }

    private Season mockSeason(UUID id, SeasonStatus status, League league) {
        Season s = Season.builder().league(league).name("IPL 2024").startDate(LocalDate.now()).build();
        s.setId(id);
        s.setStatus(status);
        return s;
    }

    @Test
    void createSeason_success() {
        UUID leagueId = UUID.randomUUID();
        League league = mockLeague(leagueId);
        when(leagueRepository.findByIdAndDeletedFalse(leagueId)).thenReturn(Optional.of(league));

        Season saved = Season.builder().league(league).name("IPL 2024")
                .startDate(LocalDate.now()).build();
        when(seasonRepository.save(any(Season.class))).thenReturn(saved);

        CreateSeasonRequest req = new CreateSeasonRequest();
        req.setName("IPL 2024");
        req.setStartDate(LocalDate.now());

        SeasonResponse resp = seasonService.createSeason(leagueId, req);
        assertThat(resp.getLeagueId()).isEqualTo(leagueId);
        assertThat(resp.getName()).isEqualTo("IPL 2024");
    }

    @Test
    void updateSeason_blockedWhenClosed() {
        UUID id = UUID.randomUUID();
        UUID leagueId = UUID.randomUUID();
        Season season = mockSeason(id, SeasonStatus.CLOSED, mockLeague(leagueId));
        when(seasonRepository.findByIdAndDeletedFalse(id)).thenReturn(Optional.of(season));

        assertThatThrownBy(() -> seasonService.updateSeason(id, new UpdateSeasonRequest()))
                .isInstanceOf(BusinessException.class)
                .satisfies(ex -> assertThat(((BusinessException) ex).getStatus()).isEqualTo(HttpStatus.FORBIDDEN));
    }

    @Test
    void deleteSeason_blockedWhenClosed() {
        UUID id = UUID.randomUUID();
        Season season = mockSeason(id, SeasonStatus.CLOSED, mockLeague(UUID.randomUUID()));
        when(seasonRepository.findByIdAndDeletedFalse(id)).thenReturn(Optional.of(season));

        assertThatThrownBy(() -> seasonService.deleteSeason(id))
                .isInstanceOf(BusinessException.class)
                .satisfies(ex -> assertThat(((BusinessException) ex).getStatus()).isEqualTo(HttpStatus.FORBIDDEN));
    }

    @Test
    void transitionStatus_validPath() {
        UUID id = UUID.randomUUID();
        Season season = mockSeason(id, SeasonStatus.UPCOMING, mockLeague(UUID.randomUUID()));
        when(seasonRepository.findByIdAndDeletedFalse(id)).thenReturn(Optional.of(season));
        when(seasonRepository.save(any(Season.class))).thenReturn(season);

        SeasonResponse resp = seasonService.transitionStatus(id, SeasonStatus.IN_PROGRESS);
        assertThat(resp.getStatus()).isEqualTo(SeasonStatus.IN_PROGRESS);
    }

    @Test
    void transitionStatus_closedToAny_throws400() {
        UUID id = UUID.randomUUID();
        Season season = mockSeason(id, SeasonStatus.CLOSED, mockLeague(UUID.randomUUID()));
        when(seasonRepository.findByIdAndDeletedFalse(id)).thenReturn(Optional.of(season));

        assertThatThrownBy(() -> seasonService.transitionStatus(id, SeasonStatus.IN_PROGRESS))
                .isInstanceOf(BusinessException.class)
                .satisfies(ex -> assertThat(((BusinessException) ex).getStatus()).isEqualTo(HttpStatus.BAD_REQUEST));
    }

    @Test
    void transitionStatus_invalidPath_throws400() {
        UUID id = UUID.randomUUID();
        Season season = mockSeason(id, SeasonStatus.UPCOMING, mockLeague(UUID.randomUUID()));
        when(seasonRepository.findByIdAndDeletedFalse(id)).thenReturn(Optional.of(season));

        assertThatThrownBy(() -> seasonService.transitionStatus(id, SeasonStatus.CLOSED))
                .isInstanceOf(BusinessException.class)
                .satisfies(ex -> assertThat(((BusinessException) ex).getStatus()).isEqualTo(HttpStatus.BAD_REQUEST));
    }

    @Test
    void assertNotClosed_closedSeason_throwsForbidden() {
        UUID id = UUID.randomUUID();
        Season season = mockSeason(id, SeasonStatus.CLOSED, mockLeague(UUID.randomUUID()));
        when(seasonRepository.findByIdAndDeletedFalse(id)).thenReturn(Optional.of(season));

        assertThatThrownBy(() -> seasonService.assertNotClosed(id))
                .isInstanceOf(BusinessException.class)
                .satisfies(ex -> assertThat(((BusinessException) ex).getStatus()).isEqualTo(HttpStatus.FORBIDDEN));
    }
}
