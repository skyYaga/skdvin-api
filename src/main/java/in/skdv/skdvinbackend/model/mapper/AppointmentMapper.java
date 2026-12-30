package in.skdv.skdvinbackend.model.mapper;

import in.skdv.skdvinbackend.api.model.AppointmentDto;
import in.skdv.skdvinbackend.api.model.AppointmentStateDto;
import in.skdv.skdvinbackend.api.model.FreeSlotDto;
import in.skdv.skdvinbackend.api.model.GroupSlotDto;
import in.skdv.skdvinbackend.api.model.SlotAppointmentDto;
import in.skdv.skdvinbackend.model.common.FreeSlot;
import in.skdv.skdvinbackend.model.common.GroupSlot;
import in.skdv.skdvinbackend.model.entity.Appointment;
import in.skdv.skdvinbackend.model.entity.AppointmentState;
import org.mapstruct.IterableMapping;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.NullValueMappingStrategy;

import java.util.List;

@Mapper(uses = ApiTypeMapper.class)
public interface AppointmentMapper {

    AppointmentDto toDto(Appointment appointment);

    @IterableMapping(nullValueMappingStrategy = NullValueMappingStrategy.RETURN_DEFAULT)
    List<AppointmentDto> toDto(List<Appointment> appointments);

    // server-managed, the booking payload doesn't carry them
    @Mapping(target = "verificationToken", ignore = true)
    @Mapping(target = "reminderSent", ignore = true)
    @Mapping(target = "lang", ignore = true)
    Appointment toEntity(AppointmentDto appointmentDto);

    /** An appointment inside a slot of a jumpday, with the internal fields the booking DTO leaves out. */
    SlotAppointmentDto toSlotAppointmentDto(Appointment appointment);

    Appointment toEntity(SlotAppointmentDto appointmentDto);

    @IterableMapping(nullValueMappingStrategy = NullValueMappingStrategy.RETURN_DEFAULT)
    List<FreeSlotDto> toFreeSlotDto(List<FreeSlot> freeSlots);

    @IterableMapping(nullValueMappingStrategy = NullValueMappingStrategy.RETURN_DEFAULT)
    List<GroupSlotDto> toGroupSlotDto(List<GroupSlot> groupSlots);

    AppointmentState toEntity(AppointmentStateDto state);
}
