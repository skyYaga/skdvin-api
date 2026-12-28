package in.skdv.skdvinbackend.model.mapper;

import in.skdv.skdvinbackend.model.common.SimpleAssignment;
import in.skdv.skdvinbackend.model.dto.AssignmentDTO;
import in.skdv.skdvinbackend.model.dto.AssignmentOverviewDTO;
import in.skdv.skdvinbackend.model.dto.TandemmasterOverviewDTO;
import in.skdv.skdvinbackend.model.dto.VideoflyerOverviewDTO;
import in.skdv.skdvinbackend.model.dto.TandemmasterDTO;
import in.skdv.skdvinbackend.model.dto.VideoflyerDTO;
import in.skdv.skdvinbackend.model.entity.Assignment;
import in.skdv.skdvinbackend.model.entity.Tandemmaster;
import in.skdv.skdvinbackend.model.entity.Videoflyer;
import org.mapstruct.IterableMapping;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.NullValueMappingStrategy;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.stream.Collectors;

@Component
@Mapper(uses = {VideoflyerMapper.class, TandemmasterMapper.class})
public interface AssignmentMapper {


    SimpleAssignment tandemmasterToSimpleAssignment(Assignment<Tandemmaster> assignment);

    SimpleAssignment videoflyerToSimpleAssignment(Assignment<Videoflyer> assignment);

    @Mapping(target = ".", source = "simpleAssignment")
    @Mapping(target = "flyer", source = "flyer")
    Assignment<Tandemmaster> toAssignment(SimpleAssignment simpleAssignment, Tandemmaster flyer);

    @Mapping(target = ".", source = "simpleAssignment")
    @Mapping(target = "flyer", source = "flyer")
    Assignment<Videoflyer> toAssignment(SimpleAssignment simpleAssignment, Videoflyer flyer);

    AssignmentDTO<TandemmasterDTO> toTandemmasterAssignmentDTO(Assignment<Tandemmaster> assignment);

    @IterableMapping(nullValueMappingStrategy = NullValueMappingStrategy.RETURN_DEFAULT)
    List<AssignmentDTO<TandemmasterDTO>> toTandemmasterAssignmentDTO(List<Assignment<Tandemmaster>> assignments);

    @IterableMapping(nullValueMappingStrategy = NullValueMappingStrategy.RETURN_DEFAULT)
    List<AssignmentDTO<VideoflyerDTO>> toVideoflyerAssignmentDTO(List<Assignment<Videoflyer>> assignments);

    AssignmentDTO<VideoflyerDTO> toVideoflyerAssignmentDTO(Assignment<Videoflyer> assignment);

    // Read-only overview for tandem masters and video flyers: no flyer contact data,
    // and only entries that are actually assigned.

    TandemmasterOverviewDTO toTandemmasterOverviewDTO(Tandemmaster tandemmaster);

    VideoflyerOverviewDTO toVideoflyerOverviewDTO(Videoflyer videoflyer);

    AssignmentOverviewDTO<TandemmasterOverviewDTO> toTandemmasterAssignmentOverviewDTO(Assignment<Tandemmaster> assignment);

    AssignmentOverviewDTO<VideoflyerOverviewDTO> toVideoflyerAssignmentOverviewDTO(Assignment<Videoflyer> assignment);

    default List<AssignmentOverviewDTO<TandemmasterOverviewDTO>> toTandemmasterAssignmentOverviewDTO(List<Assignment<Tandemmaster>> assignments) {
        if (assignments == null) {
            return new ArrayList<>();
        }
        return assignments.stream()
                .filter(a -> a != null && a.isAssigned() && a.getFlyer() != null)
                .map(this::toTandemmasterAssignmentOverviewDTO)
                .filter(Objects::nonNull)
                .collect(Collectors.toCollection(ArrayList::new));
    }

    default List<AssignmentOverviewDTO<VideoflyerOverviewDTO>> toVideoflyerAssignmentOverviewDTO(List<Assignment<Videoflyer>> assignments) {
        if (assignments == null) {
            return new ArrayList<>();
        }
        return assignments.stream()
                .filter(a -> a != null && a.isAssigned() && a.getFlyer() != null)
                .map(this::toVideoflyerAssignmentOverviewDTO)
                .filter(Objects::nonNull)
                .collect(Collectors.toCollection(ArrayList::new));
    }
}
