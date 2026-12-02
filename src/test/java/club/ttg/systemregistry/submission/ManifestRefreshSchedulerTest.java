package club.ttg.systemregistry.submission;

import club.ttg.systemregistry.manifest.ManifestProperties;
import club.ttg.systemregistry.manifest.UrlPolicyTest;
import org.junit.jupiter.api.Test;
import org.springframework.scheduling.config.ScheduledTaskRegistrar;

import java.time.Duration;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.mock;

class ManifestRefreshSchedulerTest {

    private final SubmissionService service = mock(SubmissionService.class);

    @Test
    void failedPassDoesNotBreakSchedule() {
        given(service.refreshApprovedManifests()).willThrow(new IllegalStateException("база недоступна"));
        ManifestRefreshScheduler scheduler = new ManifestRefreshScheduler(service, UrlPolicyTest.properties());

        assertThatCode(scheduler::refresh).doesNotThrowAnyException();
    }

    @Test
    void zeroIntervalTurnsScheduleOff() {
        ManifestProperties defaults = UrlPolicyTest.properties();
        ManifestProperties off = new ManifestProperties(defaults.allowedHosts(), defaults.redirectHosts(),
                null, null, null, Duration.ZERO, null);
        ScheduledTaskRegistrar registrar = new ScheduledTaskRegistrar();

        new ManifestRefreshScheduler(service, off).configureTasks(registrar);

        assertThat(registrar.getFixedDelayTaskList()).isEmpty();
    }

    @Test
    void scheduleUsesConfiguredInterval() {
        ScheduledTaskRegistrar registrar = new ScheduledTaskRegistrar();

        new ManifestRefreshScheduler(service, UrlPolicyTest.properties()).configureTasks(registrar);

        assertThat(registrar.getFixedDelayTaskList()).singleElement()
                .satisfies(task -> {
                    assertThat(task.getIntervalDuration()).isEqualTo(Duration.ofMinutes(15));
                    assertThat(task.getInitialDelayDuration()).isEqualTo(Duration.ofMinutes(1));
                });
    }
}
