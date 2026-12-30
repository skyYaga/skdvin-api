package in.skdv.skdvinbackend.model.mapper;

import in.skdv.skdvinbackend.api.model.VideoflyerDetailsDto;
import in.skdv.skdvinbackend.api.model.VideoflyerDetailsInputDto;
import in.skdv.skdvinbackend.api.model.VideoflyerDto;
import in.skdv.skdvinbackend.api.model.VideoflyerInputDto;
import in.skdv.skdvinbackend.model.common.SimpleAssignment;
import in.skdv.skdvinbackend.model.entity.Videoflyer;
import in.skdv.skdvinbackend.model.entity.VideoflyerDetails;
import org.mapstruct.IterableMapping;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.NullValueMappingStrategy;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

@Mapper(uses = ApiTypeMapper.class)
public interface VideoflyerMapper {

    VideoflyerDto toDto(Videoflyer videoflyer);

    @IterableMapping(nullValueMappingStrategy = NullValueMappingStrategy.RETURN_DEFAULT)
    List<VideoflyerDto> toDto(List<Videoflyer> videoflyers);

    Videoflyer toEntity(VideoflyerDto videoflyerDto);

    VideoflyerDetails toEntity(VideoflyerDetailsDto videoflyerDetailsDto);

    @Mapping(target = ".", source = "videoflyer")
    @Mapping(target = "assignments", source = "assignments")
    VideoflyerDetails toDetails(Videoflyer videoflyer, Map<LocalDate, SimpleAssignment> assignments);

    Videoflyer fromDetails(VideoflyerDetails videoflyerDetails);

    @Mapping(target = ".", source = "input")
    @Mapping(target = "id", source = "id")
    VideoflyerDetails toEntity(String id, VideoflyerDetailsInputDto input);

    @Mapping(target = ".", source = "input")
    @Mapping(target = "id", source = "id")
    Videoflyer toEntity(String id, VideoflyerInputDto input);

    VideoflyerDetailsDto toDto(VideoflyerDetails videoflyer);
}
