package in.skdv.skdvinbackend.model.mapper;

import in.skdv.skdvinbackend.api.model.AssignmentDto;
import in.skdv.skdvinbackend.model.common.SimpleAssignment;
import org.mapstruct.Mapper;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Conversions between entity types and the plain types of the generated API models, shared by all mappers.
 * Times are {@code HH:mm} and date-times ISO without offset, as Jackson wrote them before the API models were
 * generated.
 */
@Mapper
public interface ApiTypeMapper {

    DateTimeFormatter TIME = DateTimeFormatter.ofPattern("HH:mm");

    default String toTime(LocalTime time) {
        return time == null ? null : time.format(TIME);
    }

    default LocalTime toLocalTime(String time) {
        return time == null ? null : LocalTime.parse(time, TIME);
    }

    default String toDateTime(LocalDateTime dateTime) {
        return dateTime == null ? null : dateTime.format(DateTimeFormatter.ISO_LOCAL_DATE_TIME);
    }

    default LocalDateTime toLocalDateTime(String dateTime) {
        return dateTime == null ? null : LocalDateTime.parse(dateTime);
    }

    default String toZone(ZoneId zoneId) {
        return zoneId == null ? null : zoneId.getId();
    }

    default ZoneId toZoneId(String zoneId) {
        return zoneId == null ? null : ZoneId.of(zoneId);
    }

    AssignmentDto toDto(SimpleAssignment assignment);

    SimpleAssignment toSimpleAssignment(AssignmentDto assignment);

    default Map<String, AssignmentDto> toDto(Map<LocalDate, SimpleAssignment> assignments) {
        if (assignments == null) {
            return null;
        }
        Map<String, AssignmentDto> result = new LinkedHashMap<>();
        assignments.forEach((date, assignment) -> result.put(date.toString(), toDto(assignment)));
        return result;
    }

    default Map<LocalDate, SimpleAssignment> toSimpleAssignments(Map<String, AssignmentDto> assignments) {
        if (assignments == null) {
            return null;
        }
        Map<LocalDate, SimpleAssignment> result = new LinkedHashMap<>();
        assignments.forEach((date, assignment) -> result.put(LocalDate.parse(date), toSimpleAssignment(assignment)));
        return result;
    }
}
