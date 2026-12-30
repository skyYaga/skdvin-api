package in.skdv.skdvinbackend.model.mapper;

import in.skdv.skdvinbackend.api.model.TandemmasterDetailsDto;
import in.skdv.skdvinbackend.api.model.TandemmasterDetailsInputDto;
import in.skdv.skdvinbackend.api.model.TandemmasterDto;
import in.skdv.skdvinbackend.api.model.TandemmasterInputDto;
import in.skdv.skdvinbackend.model.common.SimpleAssignment;
import in.skdv.skdvinbackend.model.entity.Tandemmaster;
import in.skdv.skdvinbackend.model.entity.TandemmasterDetails;
import org.mapstruct.IterableMapping;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.NullValueMappingStrategy;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

@Mapper(uses = ApiTypeMapper.class)
public interface TandemmasterMapper {

    TandemmasterDto toDto(Tandemmaster tandemmaster);

    @IterableMapping(nullValueMappingStrategy = NullValueMappingStrategy.RETURN_DEFAULT)
    List<TandemmasterDto> toDto(List<Tandemmaster> tandemmasters);

    Tandemmaster toEntity(TandemmasterDto tandemmasterDto);

    TandemmasterDetails toEntity(TandemmasterDetailsDto tandemmasterDetailsDto);

    @Mapping(target = ".", source = "tandemmaster")
    @Mapping(target = "assignments", source = "assignments")
    TandemmasterDetails toDetails(Tandemmaster tandemmaster, Map<LocalDate, SimpleAssignment> assignments);

    Tandemmaster fromDetails(TandemmasterDetails tandemmasterDetails);

    @Mapping(target = ".", source = "input")
    @Mapping(target = "id", source = "id")
    TandemmasterDetails toEntity(String id, TandemmasterDetailsInputDto input);

    @Mapping(target = ".", source = "input")
    @Mapping(target = "id", source = "id")
    Tandemmaster toEntity(String id, TandemmasterInputDto input);

    TandemmasterDetailsDto toDto(TandemmasterDetails tandemmaster);
}
