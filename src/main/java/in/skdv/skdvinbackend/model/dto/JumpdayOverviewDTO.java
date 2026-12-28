package in.skdv.skdvinbackend.model.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;
import java.util.List;

/**
 * Read-only jumpday view for tandem masters and video flyers.
 * Contains no customer data and no flyer contact data.
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class JumpdayOverviewDTO {

    private LocalDate date;
    private boolean jumping;
    private boolean freeTimes;
    private List<SlotOverviewDTO> slots;
    private List<AssignmentOverviewDTO<TandemmasterOverviewDTO>> tandemmaster;
    private List<AssignmentOverviewDTO<VideoflyerOverviewDTO>> videoflyer;
}
