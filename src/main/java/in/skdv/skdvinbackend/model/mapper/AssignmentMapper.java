package in.skdv.skdvinbackend.model.mapper;

import in.skdv.skdvinbackend.api.model.TandemmasterAssignmentDto;
import in.skdv.skdvinbackend.api.model.TandemmasterOverviewAssignmentDto;
import in.skdv.skdvinbackend.api.model.TandemmasterOverviewDto;
import in.skdv.skdvinbackend.api.model.VideoflyerAssignmentDto;
import in.skdv.skdvinbackend.api.model.VideoflyerOverviewAssignmentDto;
import in.skdv.skdvinbackend.api.model.VideoflyerOverviewDto;
import in.skdv.skdvinbackend.model.common.SimpleAssignment;
import in.skdv.skdvinbackend.model.entity.Assignment;
import in.skdv.skdvinbackend.model.entity.Tandemmaster;
import in.skdv.skdvinbackend.model.entity.Videoflyer;
import org.mapstruct.IterableMapping;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.NullValueMappingStrategy;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.function.Function;

@Mapper(uses = {ApiTypeMapper.class, VideoflyerMapper.class, TandemmasterMapper.class})
public interface AssignmentMapper {

    SimpleAssignment tandemmasterToSimpleAssignment(Assignment<Tandemmaster> assignment);

    SimpleAssignment videoflyerToSimpleAssignment(Assignment<Videoflyer> assignment);

    @Mapping(target = ".", source = "simpleAssignment")
    @Mapping(target = "flyer", source = "flyer")
    Assignment<Tandemmaster> toAssignment(SimpleAssignment simpleAssignment, Tandemmaster flyer);

    @Mapping(target = ".", source = "simpleAssignment")
    @Mapping(target = "flyer", source = "flyer")
    Assignment<Videoflyer> toAssignment(SimpleAssignment simpleAssignment, Videoflyer flyer);

    TandemmasterAssignmentDto toTandemmasterAssignmentDto(Assignment<Tandemmaster> assignment);

    @IterableMapping(nullValueMappingStrategy = NullValueMappingStrategy.RETURN_DEFAULT)
    List<TandemmasterAssignmentDto> toTandemmasterAssignmentDto(List<Assignment<Tandemmaster>> assignments);

    Assignment<Tandemmaster> toTandemmasterAssignment(TandemmasterAssignmentDto assignment);

    List<Assignment<Tandemmaster>> toTandemmasterAssignment(List<TandemmasterAssignmentDto> assignments);

    VideoflyerAssignmentDto toVideoflyerAssignmentDto(Assignment<Videoflyer> assignment);

    @IterableMapping(nullValueMappingStrategy = NullValueMappingStrategy.RETURN_DEFAULT)
    List<VideoflyerAssignmentDto> toVideoflyerAssignmentDto(List<Assignment<Videoflyer>> assignments);

    Assignment<Videoflyer> toVideoflyerAssignment(VideoflyerAssignmentDto assignment);

    List<Assignment<Videoflyer>> toVideoflyerAssignment(List<VideoflyerAssignmentDto> assignments);

    // Read-only overview for tandem masters and video flyers: no flyer contact data,
    // and only entries that are actually assigned.

    TandemmasterOverviewDto toTandemmasterOverviewDto(Tandemmaster tandemmaster);

    VideoflyerOverviewDto toVideoflyerOverviewDto(Videoflyer videoflyer);

    TandemmasterOverviewAssignmentDto toTandemmasterOverviewAssignmentDto(Assignment<Tandemmaster> assignment);

    VideoflyerOverviewAssignmentDto toVideoflyerOverviewAssignmentDto(Assignment<Videoflyer> assignment);

    default List<TandemmasterOverviewAssignmentDto> toTandemmasterOverviewAssignmentDto(List<Assignment<Tandemmaster>> assignments) {
        return assignedOnly(assignments, this::toTandemmasterOverviewAssignmentDto);
    }

    default List<VideoflyerOverviewAssignmentDto> toVideoflyerOverviewAssignmentDto(List<Assignment<Videoflyer>> assignments) {
        return assignedOnly(assignments, this::toVideoflyerOverviewAssignmentDto);
    }

    private static <F extends in.skdv.skdvinbackend.model.common.AbstractFlyer, D> List<D> assignedOnly(
            List<Assignment<F>> assignments, Function<Assignment<F>, D> mapper) {
        if (assignments == null) {
            return new ArrayList<>();
        }
        return assignments.stream()
                .filter(a -> a != null && a.isAssigned() && a.getFlyer() != null)
                .map(mapper)
                .filter(Objects::nonNull)
                .collect(java.util.stream.Collectors.toCollection(ArrayList::new));
    }
}
