package club.ttg.systemregistry.submission;

import club.ttg.systemregistry.manifest.ManifestProperties;
import club.ttg.systemregistry.submission.SubmissionService.ManifestRefreshSummary;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.scheduling.annotation.SchedulingConfigurer;
import org.springframework.scheduling.config.FixedDelayTask;
import org.springframework.scheduling.config.ScheduledTaskRegistrar;

/**
 * Перечитывает манифесты систем каталога по расписанию
 * ({@code manifest.refresh-interval}): новый релиз попадает в реестр без
 * кнопки автора. Нулевой интервал выключает перечитывание.
 *
 * Первый проход — через {@code manifest.refresh-initial-delay} после старта,
 * чтобы не нагружать запуск сервиса. Следующий начинается только после
 * окончания предыдущего, поэтому медленный репозиторий проходы не накладывает.
 */
@Configuration
@EnableScheduling
public class ManifestRefreshScheduler implements SchedulingConfigurer {

    private static final Logger log = LoggerFactory.getLogger(ManifestRefreshScheduler.class);

    private final SubmissionService service;
    private final ManifestProperties properties;

    public ManifestRefreshScheduler(SubmissionService service, ManifestProperties properties) {
        this.service = service;
        this.properties = properties;
    }

    @Override
    public void configureTasks(ScheduledTaskRegistrar registrar) {
        if (properties.refreshInterval().isZero()) {
            log.info("Перечитывание манифестов по расписанию выключено");
            return;
        }
        registrar.addFixedDelayTask(new FixedDelayTask(
                this::refresh, properties.refreshInterval(), properties.refreshInitialDelay()));
    }

    /** Один проход по каталогу; ошибка прохода не останавливает расписание. */
    void refresh() {
        try {
            ManifestRefreshSummary summary = service.refreshApprovedManifests();
            if (summary.updated() > 0 || summary.failed() > 0) {
                log.info("Манифесты каталога перечитаны: обновлено {}, без изменений {}, с ошибкой {}",
                        summary.updated(), summary.unchanged(), summary.failed());
            }
        } catch (RuntimeException exception) {
            log.error("Проход перечитывания манифестов сорвался", exception);
        }
    }
}
