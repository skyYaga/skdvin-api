package in.skdv.skdvinbackend.controller.api;

import in.skdv.skdvinbackend.api.TandemMastersApi;
import in.skdv.skdvinbackend.api.model.ResultDto;
import in.skdv.skdvinbackend.api.model.TandemmasterDetailsDto;
import in.skdv.skdvinbackend.api.model.TandemmasterDetailsInputDto;
import in.skdv.skdvinbackend.api.model.TandemmasterDetailsResultDto;
import in.skdv.skdvinbackend.api.model.TandemmasterDto;
import in.skdv.skdvinbackend.api.model.TandemmasterInputDto;
import in.skdv.skdvinbackend.api.model.TandemmasterListResultDto;
import in.skdv.skdvinbackend.api.model.TandemmasterResultDto;
import in.skdv.skdvinbackend.config.Claims;
import in.skdv.skdvinbackend.exception.ErrorMessage;
import in.skdv.skdvinbackend.exception.InvalidRequestException;
import in.skdv.skdvinbackend.model.entity.Tandemmaster;
import in.skdv.skdvinbackend.model.entity.TandemmasterDetails;
import in.skdv.skdvinbackend.model.mapper.TandemmasterMapper;
import in.skdv.skdvinbackend.service.ITandemmasterService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@Slf4j
@RestController
@RequiredArgsConstructor
public class TandemmasterController implements TandemMastersApi {

    private final ITandemmasterService tandemmasterService;
    private final TandemmasterMapper tandemmasterMapper;

    @Override
    @PreAuthorize("hasAuthority('SCOPE_create:tandemmaster')")
    public TandemmasterResultDto addTandemmaster(TandemmasterDto input) {
        log.info("Adding tandemmaster {}", input);
        Tandemmaster tandemmaster = tandemmasterService.save(tandemmasterMapper.toEntity(input));
        return new TandemmasterResultDto().success(true).payload(tandemmasterMapper.toDto(tandemmaster));
    }

    @Override
    @PreAuthorize("hasAuthority('SCOPE_read:tandemmaster')")
    public TandemmasterListResultDto getAllTandemmasters() {
        log.info("Getting all tandemmasters");
        List<Tandemmaster> tandemmasters = tandemmasterService.findAll();
        return new TandemmasterListResultDto().success(true).payload(tandemmasterMapper.toDto(tandemmasters));
    }

    @Override
    @PreAuthorize("hasAuthority('SCOPE_read:tandemmaster')")
    public TandemmasterDetailsResultDto getTandemmaster(String id) {
        log.info("Getting tandemmaster by id {}", id);
        TandemmasterDetails tandemmaster = tandemmasterService.getById(id);
        return new TandemmasterDetailsResultDto().success(true).payload(tandemmasterMapper.toDto(tandemmaster));
    }

    @Override
    @PreAuthorize("hasAuthority('SCOPE_tandemmaster')")
    public TandemmasterDetailsResultDto getMeTandemmaster() {
        log.info("Getting me tandemmaster");
        TandemmasterDetails tandemmaster = tandemmasterService.getByEmail(Claims.getEmail());
        return new TandemmasterDetailsResultDto().success(true).payload(tandemmasterMapper.toDto(tandemmaster));
    }

    @Override
    @PreAuthorize("hasAuthority('SCOPE_tandemmaster')")
    public ResultDto selfAssignTandemmasterToJumpdays(TandemmasterDetailsDto input) {
        log.info("Self assigning tandemmaster to jumpdays {}", input);
        if (input.getEmail() == null || !input.getEmail().equals(Claims.getEmail())) {
            log.error("Input email doesn't match claims email");
            throw new InvalidRequestException(ErrorMessage.SELFASSIGNMENT_NODELETE);
        }
        tandemmasterService.assignTandemmaster(tandemmasterMapper.toEntity(input), true);
        return new ResultDto().success(true);
    }

    @Override
    @PreAuthorize("hasAuthority('SCOPE_update:tandemmaster')")
    public TandemmasterResultDto updateTandemmaster(String id, TandemmasterInputDto input) {
        log.info("Updating tandemmaster {}: {}", id, input);
        Tandemmaster savedTandemmaster = tandemmasterService.updateTandemmaster(tandemmasterMapper.toEntity(id, input));
        return new TandemmasterResultDto().success(true).payload(tandemmasterMapper.toDto(savedTandemmaster));
    }

    @Override
    @PreAuthorize("hasAuthority('SCOPE_delete:tandemmaster')")
    public ResultDto deleteTandemmaster(String id) {
        log.info("Deleting tandemmaster {}", id);
        tandemmasterService.delete(id);
        return new ResultDto().success(true);
    }

    @Override
    @PreAuthorize("hasAuthority('SCOPE_update:tandemmaster')")
    public ResultDto assignTandemmasterToJumpdays(String id, TandemmasterDetailsInputDto input) {
        log.info("Assigning tandemmaster {} to jumpdays {}", id, input);
        tandemmasterService.assignTandemmaster(tandemmasterMapper.toEntity(id, input), false);
        return new ResultDto().success(true);
    }
}
