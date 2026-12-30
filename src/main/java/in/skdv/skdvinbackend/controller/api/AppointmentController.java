package in.skdv.skdvinbackend.controller.api;

import in.skdv.skdvinbackend.api.AppointmentsApi;
import in.skdv.skdvinbackend.api.model.AppointmentDto;
import in.skdv.skdvinbackend.api.model.AppointmentListResultDto;
import in.skdv.skdvinbackend.api.model.AppointmentResultDto;
import in.skdv.skdvinbackend.api.model.AppointmentStateUpdateDto;
import in.skdv.skdvinbackend.api.model.FreeSlotListResultDto;
import in.skdv.skdvinbackend.api.model.GroupSlotListResultDto;
import in.skdv.skdvinbackend.api.model.ResultDto;
import in.skdv.skdvinbackend.exception.ErrorMessage;
import in.skdv.skdvinbackend.exception.NotFoundException;
import in.skdv.skdvinbackend.model.common.FreeSlot;
import in.skdv.skdvinbackend.model.common.SlotQuery;
import in.skdv.skdvinbackend.model.entity.Appointment;
import in.skdv.skdvinbackend.model.mapper.AppointmentMapper;
import in.skdv.skdvinbackend.service.IAppointmentService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.MessageSource;
import org.springframework.context.i18n.LocaleContextHolder;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.util.List;

@Slf4j
@RequiredArgsConstructor
@RestController
public class AppointmentController implements AppointmentsApi {

    private final IAppointmentService appointmentService;
    private final MessageSource messageSource;
    private final AppointmentMapper appointmentMapper;

    @Override
    @PreAuthorize("hasAuthority('SCOPE_read:appointments')")
    public AppointmentResultDto readAppointment(Integer appointmentId) {
        log.info("Reading appointment {}", appointmentId);
        Appointment appointment = appointmentService.findAppointment(appointmentId);
        return result(appointment);
    }

    @Override
    @PreAuthorize("permitAll")
    public AppointmentResultDto addAppointment(AppointmentDto input) {
        log.info("Adding appointment {}", input);
        Appointment result = appointmentService.saveAppointment(appointmentMapper.toEntity(input));
        return result(result);
    }

    @Override
    @PreAuthorize("hasAuthority('SCOPE_create:appointments')")
    public AppointmentResultDto addAdminAppointment(AppointmentDto input) {
        log.info("Adding admin appointment {}", input);
        Appointment result = appointmentService.saveAdminAppointment(appointmentMapper.toEntity(input));
        return result(result);
    }

    @Override
    @PreAuthorize("hasAuthority('SCOPE_update:appointments')")
    public AppointmentResultDto updateAppointment(AppointmentDto input) {
        log.info("Updating appointment {}", input);
        Appointment result = appointmentService.updateAppointment(appointmentMapper.toEntity(input));
        return result(result);
    }

    @Override
    @PreAuthorize("hasAuthority('SCOPE_update:appointments')")
    public AppointmentResultDto updateAdminAppointment(AppointmentDto input) {
        log.info("Updating admin appointment {}", input);
        Appointment result = appointmentService.updateAdminAppointment(appointmentMapper.toEntity(input));
        return result(result);
    }

    @Override
    @PreAuthorize("hasAuthority('SCOPE_update:appointments')")
    public ResultDto deleteAppointment(Integer appointmentId) {
        log.info("Deleting appointment {}", appointmentId);
        Appointment appointment = appointmentService.findAppointment(appointmentId);
        if (appointment == null) {
            log.warn("Appointment {} not found", appointmentId);
            throw new NotFoundException(ErrorMessage.APPOINTMENT_NOT_FOUND);
        }
        appointmentService.deleteAppointment(appointment);
        return new ResultDto().success(true);
    }

    @Override
    @PreAuthorize("permitAll")
    public FreeSlotListResultDto findFreeSlots(Integer tandem, Integer picOrVid, Integer picAndVid, Integer handcam) {
        SlotQuery query = new SlotQuery(tandem, picOrVid, picAndVid, handcam);
        log.info("Finding free slots with query {}", query);
        List<FreeSlot> result = appointmentService.findFreeSlots(query);
        if (result.isEmpty()) {
            return new FreeSlotListResultDto().success(false).message(messageSource.getMessage(
                    ErrorMessage.APPOINTMENT_NO_FREE_SLOTS.toString(), null, LocaleContextHolder.getLocale()));
        }
        return new FreeSlotListResultDto().success(true).payload(appointmentMapper.toFreeSlotDto(result));
    }

    @Override
    @PreAuthorize("permitAll")
    public ResultDto confirmAppointment(Integer appointmentId, String token) {
        log.info("Confirm appointment {} with token {}", appointmentId, token);
        appointmentService.confirmAppointment(appointmentId, token);
        return new ResultDto().success(true);
    }

    @Override
    @PreAuthorize("hasAuthority('SCOPE_read:appointments')")
    public AppointmentListResultDto getAppointmentsByDate(LocalDate date) {
        log.info("Getting appointments by date {}", date);
        List<Appointment> appointments = appointmentService.findAppointmentsByDay(date);
        return new AppointmentListResultDto().success(true).payload(appointmentMapper.toDto(appointments));
    }

    @Override
    @PreAuthorize("hasAuthority('SCOPE_update:appointments')")
    public ResultDto updateAppointmentState(Integer appointmentId, AppointmentStateUpdateDto input) {
        log.info("Updating appointment {} state {}", appointmentId, input);
        Appointment appointment = appointmentService.findAppointment(appointmentId);
        appointmentService.updateAppointmentState(appointment, appointmentMapper.toEntity(input.getState()));
        return new ResultDto().success(true);
    }

    @Override
    @PreAuthorize("hasAuthority('SCOPE_read:appointments')")
    public GroupSlotListResultDto findGroupSlots(Integer tandem) {
        log.info("Finding group slot with tandem count {}", tandem);
        SlotQuery slotQuery = new SlotQuery(tandem, 0, 0, 0);
        return new GroupSlotListResultDto().success(true)
                .payload(appointmentMapper.toGroupSlotDto(appointmentService.findGroupSlots(slotQuery)));
    }

    private AppointmentResultDto result(Appointment appointment) {
        return new AppointmentResultDto().success(true).payload(appointmentMapper.toDto(appointment));
    }
}
