package in.skdv.skdvinbackend.model.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class TandemmasterOverviewDTO {

    private String id;
    private String firstName;
    private String lastName;
    private boolean handcam;
}
