package in.skdv.skdvinbackend.controller.api;

import in.skdv.skdvinbackend.api.SettingsApi;
import in.skdv.skdvinbackend.api.model.PublicSettingsResultDto;
import in.skdv.skdvinbackend.api.model.SettingsDto;
import in.skdv.skdvinbackend.api.model.SettingsInputDto;
import in.skdv.skdvinbackend.api.model.SettingsResultDto;
import in.skdv.skdvinbackend.model.domain.PublicSettings;
import in.skdv.skdvinbackend.model.entity.settings.Settings;
import in.skdv.skdvinbackend.model.mapper.SettingsMapper;
import in.skdv.skdvinbackend.service.ISettingsService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.i18n.LocaleContextHolder;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.RestController;

@Slf4j
@RestController
@RequiredArgsConstructor
public class SettingsController implements SettingsApi {

    private final ISettingsService settingsService;
    private final SettingsMapper mapper;

    @Override
    @PreAuthorize("hasAuthority('SCOPE_create:settings')")
    public SettingsResultDto addSettings(SettingsDto input) {
        log.info("Adding settings {}", input);
        Settings settings = settingsService.saveSettings(mapper.toEntity(input));
        return new SettingsResultDto().success(true).payload(mapper.toDto(settings));
    }

    @Override
    @PreAuthorize("hasAuthority('SCOPE_read:settings')")
    public SettingsResultDto getSettings() {
        log.info("Getting settings");
        return new SettingsResultDto().success(true).payload(mapper.toDto(settingsService.getSettings()));
    }

    @Override
    @PreAuthorize("permitAll")
    public PublicSettingsResultDto getCommonSettings(String acceptLanguage) {
        // the language comes from LocaleContextHolder, which Spring fills from this header
        log.info("Getting public settings");
        PublicSettings publicSettings = settingsService.getPublicSettingsByLanguage(LocaleContextHolder.getLocale().getLanguage());
        return new PublicSettingsResultDto().success(true).payload(mapper.toDto(publicSettings));
    }

    @Override
    @PreAuthorize("hasAuthority('SCOPE_update:settings')")
    public SettingsResultDto updateSettings(String id, SettingsInputDto input) {
        log.info("Updating settings {}: {}", id, input);
        Settings savedSettings = settingsService.updateSettings(mapper.toEntity(id, input));
        return new SettingsResultDto().success(true).payload(mapper.toDto(savedSettings));
    }
}
