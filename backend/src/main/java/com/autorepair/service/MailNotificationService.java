package com.autorepair.service;

import com.autorepair.entity.Appointment;
import com.autorepair.entity.NotificationMail;
import com.autorepair.enums.MailStatus;
import com.autorepair.mapper.NotificationMailMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * 预约邮件提醒。app.mail.enabled=false 或未配置收件人时只写入通知台账并标记 SKIPPED，
 * 发送失败也只记录 FAILED，绝不阻断预约主流程。
 */
@Slf4j
@Service
public class MailNotificationService {
    public static final String BIZ_APPOINTMENT = "APPOINTMENT";
    private static final DateTimeFormatter DATE_TIME = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    private final NotificationMailMapper notificationMailMapper;
    private final ObjectProvider<JavaMailSender> mailSenderProvider;
    private final boolean enabled;
    private final String from;
    private final String subjectPrefix;
    private final String notifyTo;

    public MailNotificationService(NotificationMailMapper notificationMailMapper,
                                   ObjectProvider<JavaMailSender> mailSenderProvider,
                                   @Value("${app.mail.enabled:false}") boolean enabled,
                                   @Value("${app.mail.from:no-reply@auto-repair.local}") String from,
                                   @Value("${app.mail.subject-prefix:[驰修]}") String subjectPrefix,
                                   @Value("${app.mail.notify-to:}") String notifyTo) {
        this.notificationMailMapper = notificationMailMapper;
        this.mailSenderProvider = mailSenderProvider;
        this.enabled = enabled;
        this.from = from;
        this.subjectPrefix = subjectPrefix;
        this.notifyTo = notifyTo;
    }

    public void notifyAppointmentEvent(Appointment appointment, String event) {
        String subject = subjectPrefix + "预约" + event + "：" + appointment.getAppointmentNo();
        StringBuilder content = new StringBuilder()
                .append("预约编号：").append(appointment.getAppointmentNo()).append('\n')
                .append("预约状态：").append(appointment.getStatus()).append('\n')
                .append("车主ID：").append(appointment.getOwnerId()).append('\n')
                .append("车辆ID：").append(appointment.getVehicleId()).append('\n')
                .append("期望到店时间：").append(appointment.getExpectedTime()).append('\n')
                .append("问题描述：").append(appointment.getProblemDescription()).append('\n');
        if (StringUtils.hasText(appointment.getRejectReason())) {
            content.append("驳回原因：").append(appointment.getRejectReason()).append('\n');
        }
        content.append("事件时间：").append(LocalDateTime.now().format(DATE_TIME));
        dispatch(BIZ_APPOINTMENT, appointment.getId(), subject, content.toString());
    }

    private void dispatch(String bizType, Long bizId, String subject, String content) {
        List<String> recipients = parseRecipients();
        NotificationMail record = new NotificationMail();
        record.setBizType(bizType);
        record.setBizId(bizId);
        record.setRecipient(String.join(",", recipients));
        record.setSubject(subject);
        record.setContent(content);

        JavaMailSender mailSender = mailSenderProvider.getIfAvailable();
        if (!enabled || mailSender == null || recipients.isEmpty()) {
            record.setStatus(MailStatus.SKIPPED.name());
            notificationMailMapper.insert(record);
            log.info("邮件提醒未发送（enabled={}，收件人数={}）：{}", enabled, recipients.size(), subject);
            return;
        }
        try {
            SimpleMailMessage message = new SimpleMailMessage();
            message.setFrom(from);
            message.setTo(recipients.toArray(new String[0]));
            message.setSubject(subject);
            message.setText(content);
            mailSender.send(message);
            record.setStatus(MailStatus.SENT.name());
            record.setSentAt(LocalDateTime.now());
        } catch (RuntimeException ex) {
            record.setStatus(MailStatus.FAILED.name());
            record.setErrorMessage(truncate(ex.getMessage()));
            log.warn("邮件提醒发送失败：{}，原因：{}", subject, ex.getMessage());
        }
        notificationMailMapper.insert(record);
    }

    private List<String> parseRecipients() {
        if (!StringUtils.hasText(notifyTo)) {
            return List.of();
        }
        List<String> recipients = new ArrayList<>();
        Arrays.stream(notifyTo.split("[,;\\s]+"))
                .map(String::trim)
                .filter(StringUtils::hasText)
                .forEach(recipients::add);
        return recipients;
    }

    private String truncate(String message) {
        if (message == null) {
            return null;
        }
        return message.length() > 500 ? message.substring(0, 500) : message;
    }
}
