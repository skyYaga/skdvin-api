package in.skdv.skdvinbackend.model.mapper;

import in.skdv.skdvinbackend.api.model.JumpdayDto;
import in.skdv.skdvinbackend.api.model.JumpdayOverviewDto;
import in.skdv.skdvinbackend.api.model.SlotOverviewDto;
import in.skdv.skdvinbackend.model.entity.Jumpday;
import in.skdv.skdvinbackend.model.entity.Slot;
import org.mapstruct.IterableMapping;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.NullValueMappingStrategy;

import java.time.ZoneId;
import java.util.List;

@Mapper(uses = {ApiTypeMapper.class, AssignmentMapper.class, AppointmentMapper.class})
public interface JumpdayMapper {

    JumpdayDto toDto(Jumpday jumpday);

    @IterableMapping(nullValueMappingStrategy = NullValueMappingStrategy.RETURN_DEFAULT)
    List<JumpdayDto> toDto(List<Jumpday> jumpdays);

    @Mapping(target = ".", source = "jumpdayDto")
    @Mapping(target = "timezone", source = "zoneId")
    @Mapping(target = "objectId", ignore = true)
    Jumpday toEntity(JumpdayDto jumpdayDto, ZoneId zoneId);

    JumpdayOverviewDto toOverviewDto(Jumpday jumpday);

    @IterableMapping(nullValueMappingStrategy = NullValueMappingStrategy.RETURN_DEFAULT)
    List<JumpdayOverviewDto> toOverviewDto(List<Jumpday> jumpdays);

    SlotOverviewDto toSlotOverviewDto(Slot slot);
}
