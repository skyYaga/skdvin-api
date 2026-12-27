package in.skdv.skdvinbackend.model.entity.settings;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CommonSettings {

    private SelfAssignmentMode selfAssignmentMode;
    private boolean picAndVidEnabled;

}
