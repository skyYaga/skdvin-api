package in.skdv.skdvinbackend.controller.api;

import in.skdv.skdvinbackend.api.VideoFlyersApi;
import in.skdv.skdvinbackend.api.model.ResultDto;
import in.skdv.skdvinbackend.api.model.VideoflyerDetailsDto;
import in.skdv.skdvinbackend.api.model.VideoflyerDetailsInputDto;
import in.skdv.skdvinbackend.api.model.VideoflyerDetailsResultDto;
import in.skdv.skdvinbackend.api.model.VideoflyerDto;
import in.skdv.skdvinbackend.api.model.VideoflyerInputDto;
import in.skdv.skdvinbackend.api.model.VideoflyerListResultDto;
import in.skdv.skdvinbackend.api.model.VideoflyerResultDto;
import in.skdv.skdvinbackend.config.Claims;
import in.skdv.skdvinbackend.exception.ErrorMessage;
import in.skdv.skdvinbackend.exception.InvalidRequestException;
import in.skdv.skdvinbackend.model.entity.Videoflyer;
import in.skdv.skdvinbackend.model.entity.VideoflyerDetails;
import in.skdv.skdvinbackend.model.mapper.VideoflyerMapper;
import in.skdv.skdvinbackend.service.IVideoflyerService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@Slf4j
@RestController
@RequiredArgsConstructor
public class VideoflyerController implements VideoFlyersApi {

    private final IVideoflyerService videoflyerService;
    private final VideoflyerMapper videoflyerMapper;

    @Override
    @PreAuthorize("hasAuthority('SCOPE_create:videoflyer')")
    public VideoflyerResultDto addVideoflyer(VideoflyerDto input) {
        log.info("Adding videoflyer {}", input);
        Videoflyer videoflyer = videoflyerService.save(videoflyerMapper.toEntity(input));
        return new VideoflyerResultDto().success(true).payload(videoflyerMapper.toDto(videoflyer));
    }

    @Override
    @PreAuthorize("hasAuthority('SCOPE_read:videoflyer')")
    public VideoflyerListResultDto getAllVideoflyers() {
        log.info("Getting all videoflyers");
        List<Videoflyer> videoflyers = videoflyerService.findAll();
        return new VideoflyerListResultDto().success(true).payload(videoflyerMapper.toDto(videoflyers));
    }

    @Override
    @PreAuthorize("hasAuthority('SCOPE_read:videoflyer')")
    public VideoflyerDetailsResultDto getVideoflyer(String id) {
        log.info("Getting videoflyer by id {}", id);
        VideoflyerDetails videoflyer = videoflyerService.getById(id);
        return new VideoflyerDetailsResultDto().success(true).payload(videoflyerMapper.toDto(videoflyer));
    }

    @Override
    @PreAuthorize("hasAuthority('SCOPE_videoflyer')")
    public VideoflyerDetailsResultDto getMeVideoflyer() {
        log.info("Getting me videoflyer");
        VideoflyerDetails videoflyer = videoflyerService.getByEmail(Claims.getEmail());
        return new VideoflyerDetailsResultDto().success(true).payload(videoflyerMapper.toDto(videoflyer));
    }

    @Override
    @PreAuthorize("hasAuthority('SCOPE_videoflyer')")
    public ResultDto selfAssignVideoflyerToJumpdays(VideoflyerDetailsDto input) {
        log.info("Self assigning videoflyer to jumpdays {}", input);
        if (input.getEmail() == null || !input.getEmail().equals(Claims.getEmail())) {
            log.error("Input email doesn't match claims email");
            throw new InvalidRequestException(ErrorMessage.SELFASSIGNMENT_NODELETE);
        }
        videoflyerService.assignVideoflyer(videoflyerMapper.toEntity(input), true);
        return new ResultDto().success(true);
    }

    @Override
    @PreAuthorize("hasAuthority('SCOPE_update:videoflyer')")
    public VideoflyerResultDto updateVideoflyer(String id, VideoflyerInputDto input) {
        log.info("Updating videoflyer {}: {}", id, input);
        Videoflyer savedVideoflyer = videoflyerService.updateVideoflyer(videoflyerMapper.toEntity(id, input));
        return new VideoflyerResultDto().success(true).payload(videoflyerMapper.toDto(savedVideoflyer));
    }

    @Override
    @PreAuthorize("hasAuthority('SCOPE_delete:videoflyer')")
    public ResultDto deleteVideoflyer(String id) {
        log.info("Deleting videoflyer {}", id);
        videoflyerService.delete(id);
        return new ResultDto().success(true);
    }

    @Override
    @PreAuthorize("hasAuthority('SCOPE_update:videoflyer')")
    public ResultDto assignVideoflyerToJumpdays(String id, VideoflyerDetailsInputDto input) {
        log.info("Assigning videoflyer {} to jumpdays {}", id, input);
        videoflyerService.assignVideoflyer(videoflyerMapper.toEntity(id, input), false);
        return new ResultDto().success(true);
    }
}
