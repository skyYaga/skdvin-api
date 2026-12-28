package in.skdv.skdvinbackend.model.dto;

import in.skdv.skdvinbackend.model.common.SimpleAssignment;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@EqualsAndHashCode(callSuper = true)
public class AssignmentOverviewDTO<T> extends SimpleAssignment {

    private T flyer;
}
