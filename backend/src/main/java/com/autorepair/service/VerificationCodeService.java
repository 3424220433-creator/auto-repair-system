package com.autorepair.service;

import com.autorepair.common.BusinessException;
import com.autorepair.entity.Appointment;
import com.autorepair.entity.VerificationCode;
import com.autorepair.enums.AppointmentStatus;
import com.autorepair.enums.VerificationStatus;
import com.autorepair.mapper.AppointmentMapper;
import com.autorepair.mapper.VerificationCodeMapper;
import com.autorepair.security.LoginUser;
import com.autorepair.security.SecurityUtils;
import com.autorepair.vo.VerificationCodeResponse;
import com.autorepair.vo.VerificationResultResponse;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Locale;

/**
 * 预约到店核销码：车主生成二维码，服务顾问扫码或输码核销，核销后预约进入已受理状态。
 */
@Slf4j
@Service
public class VerificationCodeService {
    public static final String BIZ_APPOINTMENT = "APPOINTMENT";
    private static final String QR_CONTENT_PREFIX = "AUTOREPAIR-CHECKIN:";
    private static final char[] CODE_ALPHABET = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789".toCharArray();
    private static final int CODE_LENGTH = 12;
    private static final SecureRandom RANDOM = new SecureRandom();

    private final VerificationCodeMapper verificationCodeMapper;
    private final AppointmentMapper appointmentMapper;
    private final AppointmentService appointmentService;
    private final QrCodeService qrCodeService;
    private final DashboardCacheService dashboardCacheService;
    private final int expiryHours;

    public VerificationCodeService(VerificationCodeMapper verificationCodeMapper,
                                   AppointmentMapper appointmentMapper,
                                   AppointmentService appointmentService,
                                   QrCodeService qrCodeService,
                                   DashboardCacheService dashboardCacheService,
                                   @Value("${app.verification.expiry-hours:72}") int expiryHours) {
        this.verificationCodeMapper = verificationCodeMapper;
        this.appointmentMapper = appointmentMapper;
        this.appointmentService = appointmentService;
        this.qrCodeService = qrCodeService;
        this.dashboardCacheService = dashboardCacheService;
        this.expiryHours = expiryHours;
    }

    @Transactional
    public VerificationCodeResponse issueForAppointment(Long appointmentId) {
        Appointment appointment = appointmentService.requireAppointment(appointmentId);
        checkIssueAccess(appointment);
        if (!isCheckInStatus(appointment.getStatus())) {
            throw BusinessException.conflict("预约当前状态为 " + appointment.getStatus() + "，不能生成核销码");
        }
        revokeActiveCodes(appointmentId);
        LocalDateTime expireAt = LocalDateTime.now().plusHours(expiryHours);
        VerificationCode entity = new VerificationCode();
        entity.setBizType(BIZ_APPOINTMENT);
        entity.setBizId(appointmentId);
        entity.setCode(nextUniqueCode());
        entity.setStatus(VerificationStatus.ACTIVE.name());
        entity.setExpireAt(expireAt);
        verificationCodeMapper.insert(entity);

        String qrContent = QR_CONTENT_PREFIX + entity.getCode();
        return new VerificationCodeResponse(entity.getCode(), entity.getBizType(), entity.getBizId(),
                entity.getStatus(), expireAt, qrContent, qrCodeService.toBase64Png(qrContent));
    }

    @Transactional
    public VerificationResultResponse consume(String rawCode) {
        String code = rawCode.trim().toUpperCase(Locale.ROOT);
        VerificationCode entity = verificationCodeMapper.selectOne(
                new QueryWrapper<VerificationCode>().eq("code", code));
        if (entity == null) {
            throw BusinessException.notFound("核销码不存在，请核对后重试");
        }
        if (!VerificationStatus.ACTIVE.name().equals(entity.getStatus())) {
            throw BusinessException.conflict("核销码已使用或已失效");
        }
        LocalDateTime now = LocalDateTime.now();
        if (entity.getExpireAt() != null && entity.getExpireAt().isBefore(now)) {
            throw BusinessException.conflict("核销码已过期，请车主重新生成");
        }
        Appointment appointment = appointmentService.requireAppointment(entity.getBizId());
        if (!isCheckInStatus(appointment.getStatus())) {
            throw BusinessException.conflict("预约当前状态为 " + appointment.getStatus() + "，不能核销");
        }
        entity.setStatus(VerificationStatus.USED.name());
        entity.setUsedAt(now);
        entity.setUsedBy(SecurityUtils.currentUserId());
        verificationCodeMapper.updateById(entity);

        if (AppointmentStatus.PENDING.name().equals(appointment.getStatus())) {
            appointment.setStatus(AppointmentStatus.ACCEPTED.name());
            appointmentMapper.updateById(appointment);
            dashboardCacheService.evict();
        }
        log.info("预约核销成功：appointmentId={}，code={}，operator={}",
                appointment.getId(), code, entity.getUsedBy());
        return new VerificationResultResponse(code, entity.getBizType(), entity.getBizId(),
                appointment.getAppointmentNo(), appointment.getStatus(), now);
    }

    private void revokeActiveCodes(Long appointmentId) {
        List<VerificationCode> activeCodes = verificationCodeMapper.selectList(
                new QueryWrapper<VerificationCode>()
                        .eq("biz_type", BIZ_APPOINTMENT)
                        .eq("biz_id", appointmentId)
                        .eq("status", VerificationStatus.ACTIVE.name()));
        for (VerificationCode active : activeCodes) {
            active.setStatus(VerificationStatus.REVOKED.name());
            verificationCodeMapper.updateById(active);
        }
    }

    private String nextUniqueCode() {
        for (int attempt = 0; attempt < 5; attempt++) {
            StringBuilder builder = new StringBuilder(CODE_LENGTH);
            for (int i = 0; i < CODE_LENGTH; i++) {
                builder.append(CODE_ALPHABET[RANDOM.nextInt(CODE_ALPHABET.length)]);
            }
            String candidate = builder.toString();
            if (verificationCodeMapper.selectCount(new QueryWrapper<VerificationCode>().eq("code", candidate)) == 0) {
                return candidate;
            }
        }
        throw new BusinessException(org.springframework.http.HttpStatus.INTERNAL_SERVER_ERROR,
                "核销码生成失败，请稍后重试");
    }

    private boolean isCheckInStatus(String status) {
        return AppointmentStatus.PENDING.name().equals(status) || AppointmentStatus.ACCEPTED.name().equals(status);
    }

    private void checkIssueAccess(Appointment appointment) {
        LoginUser current = SecurityUtils.currentUser();
        if (current.hasRole("OWNER") && !current.getUserId().equals(appointment.getOwnerId())) {
            throw BusinessException.forbidden("不能为其他车主的预约生成核销码");
        }
    }
}
