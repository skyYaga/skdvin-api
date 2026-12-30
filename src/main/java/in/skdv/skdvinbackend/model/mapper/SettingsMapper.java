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

    @Mapping(target = ".", source = "commonSettings")
    @Mapping(target = ".", source = "languageSettings")
    PublicSettingsDto toDto(PublicSettings publicSettings);
}
