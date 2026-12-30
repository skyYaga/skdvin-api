package in.skdv.skdvinbackend.model.mapper;

import in.skdv.skdvinbackend.api.model.PublicSettingsDto;
import in.skdv.skdvinbackend.api.model.SettingsDto;
import in.skdv.skdvinbackend.api.model.SettingsInputDto;
import in.skdv.skdvinbackend.model.domain.PublicSettings;
import in.skdv.skdvinbackend.model.entity.settings.Settings;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(uses = ApiTypeMapper.class)
public interface SettingsMapper {

    SettingsDto toDto(Settings settings);

    Settings toEntity(SettingsDto input);

    Settings toEntity(String id, SettingsInputDto input);

    // The hints are always empty here, as they were before the API models were generated
    // (Lombok @Value never set them). Kept so this refactoring doesn't change the API; see the spec's quirks.
    @Mapping(target = ".", source = "commonSettings")
    @Mapping(target = ".", source = "languageSettings")
    @Mapping(target = "homepageHint", constant = "")
    @Mapping(target = "homepageHintTitle", constant = "")
    @Mapping(target = "additionalReminderHint", constant = "")
    PublicSettingsDto toDto(PublicSettings publicSettings);
}
