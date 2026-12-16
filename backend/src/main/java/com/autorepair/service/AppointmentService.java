package com.autorepair.service;

import com.autorepair.common.BusinessException;
import com.autorepair.common.BusinessNumbers;
import com.autorepair.common.PageResult;
import com.autorepair.dto.AppointmentRequest;
import com.autorepair.dto.ReasonRequest;
import com.autorepair.entity.Appointment;
import com.autorepair.entity.Vehicle;
import com.autorepair.entity.WorkOrder;
import com.autorepair.enums.AppointmentStatus;
import com.autorepair.mapper.AppointmentMapper;
import com.autorepair.mapper.WorkOrderMapper;
import com.autorepair.security.LoginUser;
import com.autorepair.security.SecurityUtils;
import com.autorepair.vo.AppointmentResponse;
import com.autorepair.vo.WorkOrderResponse;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class AppointmentService {
    private final AppointmentMapper appointmentMapper;
    private final WorkOrderMapper workOrderMapper;
    private final VehicleService vehicleService;
    private final WorkOrderService workOrderService;
    private final MailNotificationService mailNotificationService;
    private final ReferenceLookupService referenceLookupService;
    private final DashboardCacheService dashboardCacheService;

    public PageResult<AppointmentResponse> list(long page, long size, String status) {
        LoginUser current = SecurityUtils.currentUser();
        QueryWrapper<Appointment> wrapper = new QueryWrapper<>();
        boolean staffView = current.hasAnyRole("ADMIN", "ADVISOR", "TECHNICIAN");
        if (!staffView && current.hasRole("OWNER")) {
            wrapper.eq("owner_id", current.getUserId());
        }
        if (StringUtils.hasText(status)) {
            wrapper.eq("status", parseStatus(status));
        }
        wrapper.orderByDesc("id");
        Page<Appointment> result = appointmentMapper.selectPage(new Page<>(page, size), wrapper);
        List<AppointmentResponse> records = referenceLookupService.enrichAppointments(result.getRecords());
        return new PageResult<>(records, result.getTotal(), page, size);
    }

    public AppointmentResponse get(Long id) {
        Appointment appointment = requireAppointment(id);
        checkReadAccess(appointment);
        return referenceLookupService.enrichAppointment(appointment);
    }

    public AppointmentResponse create(AppointmentRequest request) {
        LoginUser current = SecurityUtils.currentUser();
        if (!current.hasRole("OWNER")) {
            throw BusinessException.forbidden("只有车主可以创建自己的预约");
        }
        Vehicle vehicle = vehicleService.requireVehicle(request.getVehicleId());
        vehicleService.checkOwner(vehicle, current.getUserId());
        Appointment appointment = new Appointment();
        appointment.setAppointmentNo(BusinessNumbers.next("APPT-"));
        appointment.setOwnerId(current.getUserId());
        appointment.setVehicleId(vehicle.getId());
        appointment.setExpectedTime(request.getExpectedTime());
        appointment.setProblemDescription(request.getProblemDescription());
        appointment.setStatus(AppointmentStatus.PENDING.name());
        appointmentMapper.insert(appointment);
        dashboardCacheService.evict();
        mailNotificationService.notifyAppointmentEvent(appointment, "待受理");
        return referenceLookupService.enrichAppointment(appointment);
    }

    public AppointmentResponse update(Long id, AppointmentRequest request) {
        Appointment appointment = requireAppointment(id);
        checkOwner(appointment);
        requireStatus(appointment, AppointmentStatus.PENDING);
        Vehicle vehicle = vehicleService.requireVehicle(request.getVehicleId());
        vehicleService.checkOwner(vehicle, appointment.getOwnerId());
        appointment.setVehicleId(request.getVehicleId());
        appointment.setExpectedTime(request.getExpectedTime());
        appointment.setProblemDescription(request.getProblemDescription());
        appointmentMapper.updateById(appointment);
        return referenceLookupService.enrichAppointment(appointment);
    }

    public void delete(Long id) {
        Appointment appointment = requireAppointment(id);
        checkOwner(appointment);
        requireStatus(appointment, AppointmentStatus.PENDING);
        appointmentMapper.deleteById(id);
        dashboardCacheService.evict();
    }

    public AppointmentResponse accept(Long id) {
        Appointment appointment = requireAppointment(id);
        requireStatus(appointment, AppointmentStatus.PENDING);
        appointment.setStatus(AppointmentStatus.ACCEPTED.name());
        appointmentMapper.updateById(appointment);
        dashboardCacheService.evict();
        mailNotificationService.notifyAppointmentEvent(appointment, "已受理");
        return referenceLookupService.enrichAppointment(appointment);
    }

    public AppointmentResponse reject(Long id, ReasonRequest request) {
        Appointment appointment = requireAppointment(id);
        requireStatus(appointment, AppointmentStatus.PENDING);
        appointment.setStatus(AppointmentStatus.REJECTED.name());
        appointment.setRejectReason(request.getReason());
        appointmentMapper.updateById(appointment);
        dashboardCacheService.evict();
        mailNotificationService.notifyAppointmentEvent(appointment, "已驳回");
        return referenceLookupService.enrichAppointment(appointment);
    }

    public AppointmentResponse cancel(Long id) {
        Appointment appointment = requireAppointment(id);
        checkOwner(appointment);
        if (!(AppointmentStatus.PENDING.name().equals(appointment.getStatus())
                || AppointmentStatus.ACCEPTED.name().equals(appointment.getStatus()))) {
            throw BusinessException.conflict("当前预约状态不能取消");
        }
        appointment.setStatus(AppointmentStatus.CANCELLED.name());
        appointmentMapper.updateById(appointment);
        dashboardCacheService.evict();
        return referenceLookupService.enrichAppointment(appointment);
    }

    @Transactional
    public WorkOrderResponse convert(Long id) {
        Appointment appointment = requireAppointment(id);
        requireStatus(appointment, AppointmentStatus.ACCEPTED);
        Long count = workOrderMapper.selectCount(new QueryWrapper<WorkOrder>().eq("appointment_id", id));
        if (count > 0) {
            throw BusinessException.conflict("该预约已生成维修工单");
        }
        WorkOrderResponse response = workOrderService.createFromAppointment(appointment);
        appointment.setStatus(AppointmentStatus.CONVERTED.name());
        appointmentMapper.updateById(appointment);
        dashboardCacheService.evict();
        return response;
    }

    public Appointment requireAppointment(Long id) {
        Appointment appointment = appointmentMapper.selectById(id);
        if (appointment == null) {
            throw BusinessException.notFound("预约不存在");
        }
        return appointment;
    }

    private void checkReadAccess(Appointment appointment) {
        LoginUser current = SecurityUtils.currentUser();
        if (current.hasAnyRole("ADMIN", "ADVISOR", "TECHNICIAN")) {
            return;
        }
        if (current.hasRole("OWNER") && !current.getUserId().equals(appointment.getOwnerId())) {
            throw BusinessException.forbidden("不能访问其他车主的预约");
        }
    }

    private void checkOwner(Appointment appointment) {
        if (!SecurityUtils.currentUserId().equals(appointment.getOwnerId())) {
            throw BusinessException.forbidden("只能操作自己的预约");
        }
    }

    private void requireStatus(Appointment appointment, AppointmentStatus expected) {
        if (!expected.name().equals(appointment.getStatus())) {
            throw BusinessException.conflict("预约当前状态为 " + appointment.getStatus() + "，不能执行该操作");
        }
    }

    private AppointmentStatus parseStatus(String status) {
        try {
            return AppointmentStatus.valueOf(status);
        } catch (IllegalArgumentException ex) {
            throw BusinessException.badRequest("无效的预约状态");
        }
    }
}
