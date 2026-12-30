package in.skdv.skdvinbackend.model.mapper;

import in.skdv.skdvinbackend.ModelMockHelper;
import in.skdv.skdvinbackend.api.model.AppointmentDto;
import in.skdv.skdvinbackend.model.entity.Appointment;
import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class AppointmentMapperTest {

    private final AppointmentMapper mapper = new AppointmentMapperImpl(new ApiTypeMapperImpl());

    @Test
    void convertToDto() {
        Appointment appointment = ModelMockHelper.createSingleAppointment();

        AppointmentDto appointmentDTO = mapper.toDto(appointment);

        assertEquals(appointment.getDate(), appointmentDTO.getDate());
        assertEquals(appointment.getCustomer().getEmail(), appointmentDTO.getCustomer().getEmail());
        assertEquals(appointment.getCustomer().getFirstName(), appointmentDTO.getCustomer().getFirstName());
        assertEquals(appointment.getCustomer().getJumpers().getFirst().getDateOfBirth(),
                appointmentDTO.getCustomer().getJumpers().getFirst().getDateOfBirth());
        assertEquals(appointment.getTandem(), appointmentDTO.getTandem());
        assertEquals(appointment.getPicOrVid(), appointmentDTO.getPicOrVid());
        assertEquals(appointment.getState().name(), appointmentDTO.getState().name());
    }

    @Test
    void convertToDtoList() {
        Appointment appointment1 = ModelMockHelper.createSingleAppointment();
        Appointment appointment2 = ModelMockHelper.createSecondAppointment();
        List<Appointment> appointments = Arrays.asList(appointment1, appointment2);

        List<AppointmentDto> appointmentDTOList = mapper.toDto(appointments);

        assertEquals(appointments.size(), appointmentDTOList.size());
        assertEquals(appointment1.getCustomer().getLastName(), appointmentDTOList.get(0).getCustomer().getLastName());
        assertEquals(appointment2.getTandem(), appointmentDTOList.get(1).getTandem());
    }

    @Test
    void convertToEntity() {
        Appointment appointment = ModelMockHelper.createSingleAppointment();
        AppointmentDto appointmentDTO = mapper.toDto(appointment);

        Appointment mapped = mapper.toEntity(appointmentDTO);

        assertEquals(appointment.getDate(), mapped.getDate());
        assertEquals(appointment.getCustomer(), mapped.getCustomer());
        assertEquals(appointment.getState(), mapped.getState());
        appointment = mapped;
        assertEquals(appointmentDTO.getTandem(), appointment.getTandem());
        assertEquals(appointmentDTO.getPicOrVid(), appointment.getPicOrVid());

    }

    @Test
    void convertToDto_Null() {
        Appointment appointment = null;
        assertNull(mapper.toDto(appointment));
    }

    @Test
    void convertToDtoList_Null() {
        List<Appointment> appointments = null;
        assertEquals( 0, mapper.toDto(appointments).size());
    }

    @Test
    void convertToEntity_Null() {
        assertNull(mapper.toEntity((AppointmentDto) null));
    }
}