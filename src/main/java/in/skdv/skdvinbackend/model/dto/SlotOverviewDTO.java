package in.skdv.skdvinbackend.model.dto;

import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalTime;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class SlotOverviewDTO {

    @JsonFormat(pattern = "HH:mm")
    private LocalTime time;

    private int tandemTotal;
    private int tandemBooked;
    private int tandemAvailable;

    private int picOrVidTotal;
    private int picOrVidBooked;
    private int picOrVidAvailable;

    private int picAndVidTotal;
    private int picAndVidBooked;
    private int picAndVidAvailable;

    private int handcamTotal;
    private int handcamBooked;
    private int handcamAvailable;
}
