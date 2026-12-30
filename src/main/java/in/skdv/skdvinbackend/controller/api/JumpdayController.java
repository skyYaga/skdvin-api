package in.skdv.skdvinbackend.controller.api;

import in.skdv.skdvinbackend.api.JumpdaysApi;
import in.skdv.skdvinbackend.api.model.JumpdayDto;
import in.skdv.skdvinbackend.api.model.JumpdayListResultDto;
import in.skdv.skdvinbackend.api.model.JumpdayOverviewListResultDto;
import in.skdv.skdvinbackend.api.model.JumpdayOverviewResultDto;
import in.skdv.skdvinbackend.api.model.JumpdayResultDto;
import in.skdv.skdvinbackend.api.model.ResultDto;
import in.skdv.skdvinbackend.model.entity.Jumpday;
import in.skdv.skdvinbackend.model.mapper.JumpdayMapper;
import in.skdv.skdvinbackend.service.IJumpdayService;
import in.skdv.skdvinbackend.service.ITimezoneService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;

@Slf4j
@RestController
@RequiredArgsConstructor
public class JumpdayController implements JumpdaysApi {

    private static final String OVERVIEW_AUTHORITIES =
            "hasAuthority('SCOPE_tandemmaster') or hasAuthority('SCOPE_videoflyer') or hasAuthority('SCOPE_read:jumpdays')";

    private final IJumpdayService jumpdayService;
    private final JumpdayMapper jumpdayMapper;
    private final ITimezoneService timezoneService;

    @Override
    @PreAuthorize("hasAuthority('SCOPE_read:jumpdays')")
    public JumpdayListResultDto readJumpdays(String month) {
        log.info("Reading jumpdays");
        return new JumpdayListResultDto().success(true).payload(jumpdayMapper.toDto(findJumpdays(month)));
    }

    @Override
    @PreAuthorize("hasAuthority('SCOPE_read:jumpdays')")
    public JumpdayResultDto readJumpday(String jumpdayDate) {
        log.info("Reading jumpday {}", jumpdayDate);
        Jumpday jumpday = jumpdayService.findJumpday(LocalDate.parse(jumpdayDate));
        return result(jumpday);
    }

    /**
     * Read-only jumpday overview for weekend planning. Contains slot capacities and
     * assigned crew names, but no customer data and no crew contact data.
     */
    @Override
    @PreAuthorize(OVERVIEW_AUTHORITIES)
    public JumpdayOverviewListResultDto readJumpdaysOverview(String month) {
        log.info("Reading jumpday overview");
        return new JumpdayOverviewListResultDto().success(true).payload(jumpdayMapper.toOverviewDto(findJumpdays(month)));
    }

    @Override
    @PreAuthorize(OVERVIEW_AUTHORITIES)
    public JumpdayOverviewResultDto readJumpdayOverview(String jumpdayDate) {
        log.info("Reading jumpday overview {}", jumpdayDate);
        Jumpday jumpday = jumpdayService.findJumpday(LocalDate.parse(jumpdayDate));
        return new JumpdayOverviewResultDto().success(true).payload(jumpdayMapper.toOverviewDto(jumpday));
    }

    @Override
    @PreAuthorize("hasAuthority('SCOPE_create:jumpdays')")
    public JumpdayResultDto addJumpday(JumpdayDto input) {
        log.info("Adding jumpday {}", input);
        Jumpday result = jumpdayService.saveJumpday(jumpdayMapper.toEntity(input, timezoneService.getZoneId()));
        return result(result);
    }

    @Override
    @PreAuthorize("hasAuthority('SCOPE_update:jumpdays')")
    public JumpdayResultDto updateJumpday(String jumpdayDate, JumpdayDto input) {
        log.info("Updating jumpday {}, {}", jumpdayDate, input);
        Jumpday updatedJumpday = jumpdayService.updateJumpday(LocalDate.parse(jumpdayDate),
                jumpdayMapper.toEntity(input, timezoneService.getZoneId()));
        return result(updatedJumpday);
    }

    @Override
    @PreAuthorize("hasAuthority('SCOPE_update:jumpdays')")
    public ResultDto deleteJumpday(String jumpdayDate) {
        log.info("Deleting jumpday {}", jumpdayDate);
        jumpdayService.deleteJumpday(LocalDate.parse(jumpdayDate));
        return new ResultDto().success(true);
    }

    private List<Jumpday> findJumpdays(String month) {
        if (month != null) {
            return jumpdayService.findJumpdaysByMonth(YearMonth.parse(month));
        }
        return jumpdayService.findJumpdays();
    }

    private JumpdayResultDto result(Jumpday jumpday) {
        return new JumpdayResultDto().success(true).payload(jumpdayMapper.toDto(jumpday));
    }
}
