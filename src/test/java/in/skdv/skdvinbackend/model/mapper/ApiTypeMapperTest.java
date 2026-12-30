package in.skdv.skdvinbackend.model.mapper;

import in.skdv.skdvinbackend.api.model.AssignmentDto;
import in.skdv.skdvinbackend.model.common.SimpleAssignment;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class ApiTypeMapperTest {

    private final ApiTypeMapper mapper = new ApiTypeMapperImpl();

    @Test
    void timesAreHoursAndMinutes() {
        assertEquals("09:05", mapper.toTime(LocalTime.of(9, 5, 30)));
        assertEquals(LocalTime.of(9, 5), mapper.toLocalTime("09:05"));
        assertNull(mapper.toTime(null));
        assertNull(mapper.toLocalTime(null));
    }

    @Test
    void dateTimesAreIsoWithoutOffset() {
        LocalDateTime dateTime = LocalDateTime.of(2027, 5, 1, 14, 12, 9, 123_000_000);
        assertEquals("2027-05-01T14:12:09.123", mapper.toDateTime(dateTime));
        assertEquals("2027-05-01T14:12:00", mapper.toDateTime(LocalDateTime.of(2027, 5, 1, 14, 12)));
        assertEquals(dateTime, mapper.toLocalDateTime("2027-05-01T14:12:09.123"));
        assertNull(mapper.toDateTime(null));
        assertNull(mapper.toLocalDateTime(null));
    }

    @Test
    void zonesAreIds() {
        assertEquals("Europe/Berlin", mapper.toZone(ZoneId.of("Europe/Berlin")));
        assertEquals(ZoneId.of("Europe/Berlin"), mapper.toZoneId("Europe/Berlin"));
        assertNull(mapper.toZone(null));
        assertNull(mapper.toZoneId(null));
    }

    @Test
    void assignmentMapsAreKeyedByIsoDate() {
        SimpleAssignment assignment = new SimpleAssignment(true, false, "note", LocalTime.of(10, 0), LocalTime.of(14, 30));
        Map<LocalDate, SimpleAssignment> assignments = Map.of(LocalDate.of(2027, 5, 15), assignment);

        Map<String, AssignmentDto> dtos = mapper.toDto(assignments);

        AssignmentDto dto = dtos.get("2027-05-15");
        assertEquals(List.of("2027-05-15"), List.copyOf(dtos.keySet()));
        assertTrue(dto.getAssigned());
        assertFalse(dto.getAllday());
        assertEquals("note", dto.getNote());
        assertEquals("10:00", dto.getFrom());
        assertEquals("14:30", dto.getTo());
        assertEquals(assignments, mapper.toSimpleAssignments(dtos));
    }

    @Test
    void nullAssignmentMapsStayNull() {
        assertNull(mapper.toDto((Map<LocalDate, SimpleAssignment>) null));
        assertNull(mapper.toSimpleAssignments(null));
    }
}
