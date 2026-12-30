package in.skdv.skdvinbackend.model.mapper;

import in.skdv.skdvinbackend.api.model.*;
import in.skdv.skdvinbackend.api.model.JumpdayDto;
import in.skdv.skdvinbackend.api.model.JumpdayOverviewDto;
import in.skdv.skdvinbackend.api.model.SlotOverviewDto;
import in.skdv.skdvinbackend.model.entity.Assignment;
import in.skdv.skdvinbackend.model.entity.Tandemmaster;
import in.skdv.skdvinbackend.model.entity.Videoflyer;
import in.skdv.skdvinbackend.api.model.TandemmasterDto;
import in.skdv.skdvinbackend.api.model.VideoflyerDto;
import in.skdv.skdvinbackend.model.entity.Jumpday;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import static in.skdv.skdvinbackend.ModelMockHelper.*;
import static org.junit.jupiter.api.Assertions.*;

class JumpdayMapperTest {

    private final JumpdayMapper mapper = new JumpdayMapperImpl(new ApiTypeMapperImpl(),
            new AssignmentMapperImpl(new ApiTypeMapperImpl(), new VideoflyerMapperImpl(new ApiTypeMapperImpl()), new TandemmasterMapperImpl(new ApiTypeMapperImpl())),
            new AppointmentMapperImpl(new ApiTypeMapperImpl()));
    private final ZoneId zoneId = ZoneId.of("Europe/Berlin");

    @Test
    void toDto() {
        Jumpday jumpday = createJumpday();

        JumpdayDto jumpdayDTO = mapper.toDto(jumpday);

        assertEquals(jumpday.getDate(), jumpdayDTO.getDate());
        assertEquals(jumpday.getSlots().size(), jumpdayDTO.getSlots().size());
        assertEquals("10:00", jumpdayDTO.getSlots().getFirst().getTime());
        assertEquals(jumpday.getSlots().getFirst().getTandemTotal(), jumpdayDTO.getSlots().getFirst().getTandemTotal());
        assertEquals(jumpday.getSlots().getFirst().getTandemAvailable(), jumpdayDTO.getSlots().getFirst().getTandemAvailable());
        assertEquals("Europe/Berlin", jumpdayDTO.getTimezone());
    }

    @Test
    void toDtoList() {
        Jumpday jumpday1 = createJumpday(LocalDate.now());
        Jumpday jumpday2 = createJumpday(LocalDate.now().plusDays(1));
        List<Jumpday> jumpdays = Arrays.asList(jumpday1, jumpday2);

        List<JumpdayDto> jumpdayDTOList = mapper.toDto(jumpdays);

        assertEquals(jumpdays.size(), jumpdayDTOList.size());
        assertEquals(jumpday1.getDate(), jumpdayDTOList.get(0).getDate());
        assertEquals(jumpday2.getSlots().size(), jumpdayDTOList.get(1).getSlots().size());
    }

    @Test
    void toEntity() {
        Jumpday jumpday = createJumpday();
        JumpdayDto jumpdayDTO = mapper.toDto(jumpday);

        Jumpday mapped = mapper.toEntity(jumpdayDTO, zoneId);

        assertEquals(jumpday.getDate(), mapped.getDate());
        assertEquals(jumpday.getSlots(), mapped.getSlots());
        assertEquals(zoneId, mapped.getTimezone());
    }

    @Test
    void toDto_Null() {
        Jumpday jumpday = null;
        assertNull(mapper.toDto(jumpday));
    }

    @Test
    void toDtoList_Null() {
        List<Jumpday> jumpdays = null;
        assertEquals(0, mapper.toDto(jumpdays).size());
    }

    @Test
    void toEntity_Null() {
        assertNull(mapper.toEntity(null, null));
    }

    @Test
    void testtoDto_withAssignments() {
        Jumpday jumpday = createJumpday();
        jumpday.setTandemmaster(new ArrayList<>(Collections.singletonList(createAssignment(createTandemmaster()))));
        jumpday.setVideoflyer(new ArrayList<>(Collections.singletonList(createAssignment(createVideoflyer()))));

        JumpdayDto jumpdayDTO = mapper.toDto(jumpday);

        assertTrue(jumpdayDTO.getTandemmaster().get(0).getFlyer() instanceof TandemmasterDto);
        assertTrue(jumpdayDTO.getVideoflyer().get(0).getFlyer() instanceof VideoflyerDto);
        assertEquals(jumpday.getTandemmaster().size(), jumpdayDTO.getTandemmaster().size());
        assertEquals(jumpday.getVideoflyer().size(), jumpdayDTO.getVideoflyer().size());
    }

    @Test
    void toOverviewDto() {
        Jumpday jumpday = createJumpday();
        jumpday.getSlots().get(0).getAppointments().add(createSingleAppointment());
        jumpday.getSlots().get(0).getAppointments().add(createSecondAppointment());

        Tandemmaster tandemmaster = createTandemmaster("Stefan", "Tandem");
        tandemmaster.setId("tm1");
        tandemmaster.setEmail("stefan@example.com");
        tandemmaster.setHandcam(true);
        Assignment<Tandemmaster> unassigned = createAssignment(createTandemmaster("Udo", "Unassigned"));
        unassigned.setAssigned(false);
        Assignment<Tandemmaster> withoutFlyer = createAssignment((Tandemmaster) null);
        jumpday.setTandemmaster(new ArrayList<>(Arrays.asList(createAssignment(tandemmaster), unassigned, withoutFlyer, null)));

        Videoflyer videoflyer = createVideoflyer("Vera", "Video");
        videoflyer.setId("vf1");
        jumpday.setVideoflyer(new ArrayList<>(List.of(createAssignment(videoflyer))));

        JumpdayOverviewDto dto = mapper.toOverviewDto(jumpday);

        assertEquals(jumpday.getDate(), dto.getDate());
        assertEquals(jumpday.isJumping(), dto.getJumping());
        assertEquals(jumpday.isFreeTimes(), dto.getFreeTimes());
        assertEquals(2, dto.getSlots().size());
        SlotOverviewDto slot = dto.getSlots().get(0);
        assertEquals(jumpday.getSlots().get(0).getTime().format(ApiTypeMapper.TIME), slot.getTime());
        assertEquals(4, slot.getTandemTotal());
        assertEquals(3, slot.getTandemBooked());
        assertEquals(1, slot.getTandemAvailable());
        assertEquals(1, slot.getPicOrVidBooked());
        assertEquals(1, slot.getPicOrVidAvailable());
        assertEquals(1, slot.getPicAndVidAvailable());
        assertEquals(1, slot.getHandcamAvailable());

        assertEquals(1, dto.getTandemmaster().size());
        assertEquals("tm1", dto.getTandemmaster().get(0).getFlyer().getId());
        assertEquals("Stefan", dto.getTandemmaster().get(0).getFlyer().getFirstName());
        assertEquals("Tandem", dto.getTandemmaster().get(0).getFlyer().getLastName());
        assertTrue(dto.getTandemmaster().get(0).getFlyer().getHandcam());
        assertEquals("Example Note", dto.getTandemmaster().get(0).getNote());
        assertTrue(dto.getTandemmaster().get(0).getAssigned());

        assertEquals(1, dto.getVideoflyer().size());
        assertEquals("vf1", dto.getVideoflyer().get(0).getFlyer().getId());
        assertEquals("Vera", dto.getVideoflyer().get(0).getFlyer().getFirstName());
    }

    @Test
    void toOverviewDto_NullAssignments() {
        Jumpday jumpday = createJumpday();
        jumpday.setTandemmaster(null);
        jumpday.setVideoflyer(null);

        JumpdayOverviewDto dto = mapper.toOverviewDto(jumpday);

        assertTrue(dto.getTandemmaster().isEmpty());
        assertTrue(dto.getVideoflyer().isEmpty());
    }

    @Test
    void toOverviewDto_Null() {
        Jumpday jumpday = null;
        assertNull(mapper.toOverviewDto(jumpday));
    }

    @Test
    void toOverviewDtoList_Null() {
        List<Jumpday> jumpdays = null;
        assertEquals(0, mapper.toOverviewDto(jumpdays).size());
    }
}
