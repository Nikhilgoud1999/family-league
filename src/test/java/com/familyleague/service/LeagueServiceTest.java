package com.familyleague.service;

import com.familyleague.dto.request.CreateLeagueRequest;
import com.familyleague.dto.response.LeagueResponse;
import com.familyleague.dto.response.PagedResponse;
import com.familyleague.entity.League;
import com.familyleague.enums.LeagueStatus;
import com.familyleague.exception.BusinessException;
import com.familyleague.exception.ResourceNotFoundException;
import com.familyleague.repository.LeagueRepository;
import com.familyleague.service.impl.LeagueServiceImpl;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class LeagueServiceTest {

    @Mock
    private LeagueRepository leagueRepository;

    @InjectMocks
    private LeagueServiceImpl leagueService;

    @Test
    void createLeague_success() {
        CreateLeagueRequest req = new CreateLeagueRequest();
        req.setName("IPL");
        req.setSport("CRICKET");

        when(leagueRepository.existsByNameAndDeletedFalse("IPL")).thenReturn(false);
        League saved = League.builder().name("IPL").sport("CRICKET").status(LeagueStatus.ACTIVE).build();
        when(leagueRepository.save(any(League.class))).thenReturn(saved);

        LeagueResponse resp = leagueService.createLeague(req);

        assertThat(resp.getName()).isEqualTo("IPL");
        assertThat(resp.getStatus()).isEqualTo(LeagueStatus.ACTIVE);
    }

    @Test
    void createLeague_duplicateName_throws409() {
        CreateLeagueRequest req = new CreateLeagueRequest();
        req.setName("IPL");
        req.setSport("CRICKET");

        when(leagueRepository.existsByNameAndDeletedFalse("IPL")).thenReturn(true);

        assertThatThrownBy(() -> leagueService.createLeague(req))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("already exists");
    }

    @Test
    void deleteLeague_softDeletesRecord() {
        UUID id = UUID.randomUUID();
        League league = League.builder().name("IPL").sport("CRICKET").build();
        when(leagueRepository.findByIdAndDeletedFalse(id)).thenReturn(Optional.of(league));
        when(leagueRepository.save(any(League.class))).thenReturn(league);

        leagueService.deleteLeague(id);

        assertThat(league.isDeleted()).isTrue();
        verify(leagueRepository).save(league);
    }

    @Test
    void getAllLeagues_withSearch_callsSearchQuery() {
        Page<League> page = new PageImpl<>(List.of());
        when(leagueRepository.searchLeagues(eq("ipl"), any())).thenReturn(page);

        PagedResponse<LeagueResponse> result = leagueService.getAllLeagues(PageRequest.of(0, 20), "ipl");

        assertThat(result.getContent()).isEmpty();
        verify(leagueRepository).searchLeagues(eq("ipl"), any());
    }

    @Test
    void getLeagueById_notFound_throws404() {
        UUID id = UUID.randomUUID();
        when(leagueRepository.findByIdAndDeletedFalse(id)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> leagueService.getLeagueById(id))
                .isInstanceOf(ResourceNotFoundException.class);
    }
}
