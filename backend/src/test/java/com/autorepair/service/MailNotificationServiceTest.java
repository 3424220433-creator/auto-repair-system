package com.autorepair.service;

import com.autorepair.entity.Appointment;
import com.autorepair.entity.NotificationMail;
import com.autorepair.mapper.NotificationMailMapper;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.mail.MailSendException;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;

import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.mockito.Mockito.doThrow;

@ExtendWith(MockitoExtension.class)
class MailNotificationServiceTest {

    @Mock
    private NotificationMailMapper notificationMailMapper;

    @Mock
    private JavaMailSender mailSender;

    @Mock
    private ObjectProvider<JavaMailSender> mailSenderProvider;

    @Test
    void sendsMailAndRecordsSentStatusWhenEnabled() {
        when(mailSenderProvider.getIfAvailable()).thenReturn(mailSender);
        MailNotificationService service = service(true, "desk@example.com,manager@example.com");

        service.notifyAppointmentEvent(appointment(), "已受理");

        ArgumentCaptor<SimpleMailMessage> captor = ArgumentCaptor.forClass(SimpleMailMessage.class);
        verify(mailSender).send(captor.capture());
        SimpleMailMessage sent = captor.getValue();
        assertThat(sent.getSubject()).contains("已受理", "APPT-TEST-001");
        assertThat(sent.getTo()).containsExactly("desk@example.com", "manager@example.com");
        assertThat(sent.getFrom()).isEqualTo("no-reply@test.local");

        NotificationMail record = insertedRecord();
        assertThat(record.getStatus()).isEqualTo("SENT");
        assertThat(record.getSentAt()).isNotNull();
        assertThat(record.getRecipient()).isEqualTo("desk@example.com,manager@example.com");
    }

    @Test
    void skipsSendingWhenDisabledButStillWritesRecord() {
        lenient().when(mailSenderProvider.getIfAvailable()).thenReturn(mailSender);
        MailNotificationService service = service(false, "desk@example.com");

        service.notifyAppointmentEvent(appointment(), "待受理");

        verifyNoInteractions(mailSender);
        assertThat(insertedRecord().getStatus()).isEqualTo("SKIPPED");
    }

    @Test
    void skipsSendingWhenNoRecipientConfigured() {
        MailNotificationService service = service(true, " ");

        service.notifyAppointmentEvent(appointment(), "待受理");

        verifyNoInteractions(mailSender);
        assertThat(insertedRecord().getStatus()).isEqualTo("SKIPPED");
    }

    @Test
    void recordsFailureWithoutBreakingBusinessFlow() {
        when(mailSenderProvider.getIfAvailable()).thenReturn(mailSender);
        doThrow(new MailSendException("smtp down")).when(mailSender).send(any(SimpleMailMessage.class));
        MailNotificationService service = service(true, "desk@example.com");

        assertThatCode(() -> service.notifyAppointmentEvent(appointment(), "已驳回"))
                .doesNotThrowAnyException();

        NotificationMail record = insertedRecord();
        assertThat(record.getStatus()).isEqualTo("FAILED");
        assertThat(record.getErrorMessage()).contains("smtp down");
    }

    private MailNotificationService service(boolean enabled, String notifyTo) {
        return new MailNotificationService(notificationMailMapper, mailSenderProvider, enabled,
                "no-reply@test.local", "[测试]", notifyTo);
    }

    private Appointment appointment() {
        Appointment appointment = new Appointment();
        appointment.setId(11L);
        appointment.setAppointmentNo("APPT-TEST-001");
        appointment.setOwnerId(2L);
        appointment.setVehicleId(1L);
        appointment.setExpectedTime(LocalDateTime.of(2026, 12, 20, 9, 30));
        appointment.setProblemDescription("制动异响");
        appointment.setStatus("ACCEPTED");
        return appointment;
    }

    private NotificationMail insertedRecord() {
        ArgumentCaptor<NotificationMail> captor = ArgumentCaptor.forClass(NotificationMail.class);
        verify(notificationMailMapper).insert(captor.capture());
        return captor.getValue();
    }
}
