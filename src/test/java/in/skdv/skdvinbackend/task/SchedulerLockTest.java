package in.skdv.skdvinbackend.task;

import in.skdv.skdvinbackend.AbstractSkdvinTest;
import in.skdv.skdvinbackend.model.entity.EmailType;
import in.skdv.skdvinbackend.model.entity.OutgoingMail;
import in.skdv.skdvinbackend.model.entity.Status;
import in.skdv.skdvinbackend.repository.EmailOutboxRepository;
import in.skdv.skdvinbackend.service.IEmailService;
import net.javacrumbs.shedlock.core.LockConfiguration;
import net.javacrumbs.shedlock.core.LockProvider;
import net.javacrumbs.shedlock.core.SimpleLock;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import java.time.Duration;
import java.time.Instant;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.verifyNoInteractions;

/**
 * With scheduling enabled, a task whose lock is held elsewhere (another instance) is skipped.
 */
@SpringBootTest
@TestPropertySource(properties = "skdvin.scheduling.enabled=true")
class SchedulerLockTest extends AbstractSkdvinTest {

    @Autowired
    private MailScheduler scheduler;
    @Autowired
    private EmailOutboxRepository emailOutboxRepository;
    @Autowired
    private LockProvider lockProvider;
    @MockitoBean
    private IEmailService emailService;

    @Test
    void send_isSkippedWhileAnotherInstanceHoldsTheLock() {
        emailOutboxRepository.deleteAll();
        // APPOINTMENT_DELETED carries its appointment, so no jumpday is needed
        emailOutboxRepository.save(new OutgoingMail(EmailType.APPOINTMENT_DELETED, 1));

        Optional<SimpleLock> otherInstance = lockProvider.lock(new LockConfiguration(
                Instant.now(), "MailScheduler.send", Duration.ofMinutes(1), Duration.ZERO));
        assertTrue(otherInstance.isPresent());
        try {
            scheduler.send();

            assertEquals(1, emailOutboxRepository.findByStatus(Status.OPEN).size());
            verifyNoInteractions(emailService);
        } finally {
            otherInstance.get().unlock();
        }

        scheduler.send();

        assertEquals(0, emailOutboxRepository.findByStatus(Status.OPEN).size());
        assertEquals(1, emailOutboxRepository.findByStatus(Status.SENT).size());
    }
}
