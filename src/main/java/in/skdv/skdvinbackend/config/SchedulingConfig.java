package in.skdv.skdvinbackend.config;

import net.javacrumbs.shedlock.core.LockProvider;
import net.javacrumbs.shedlock.provider.mongo.MongoLockProvider;
import net.javacrumbs.shedlock.spring.annotation.EnableSchedulerLock;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.mongodb.MongoDatabaseFactory;
import org.springframework.scheduling.annotation.EnableScheduling;

/**
 * Runs the {@code @Scheduled} tasks, each guarded by a ShedLock lock in the {@code shedLock} collection, so
 * that only one instance runs a task at a time even while two instances overlap (zero-downtime deploys,
 * host cutover). A run that finds the lock held is skipped, not delayed.
 * <p>
 * {@code skdvin.scheduling.enabled=false} turns scheduling off completely, e.g. for a standby instance
 * or in tests.
 */
@Configuration
@EnableScheduling
@EnableSchedulerLock(defaultLockAtMostFor = "PT10M")
@ConditionalOnProperty(value = "skdvin.scheduling.enabled", havingValue = "true", matchIfMissing = true)
public class SchedulingConfig {

    @Bean
    public LockProvider lockProvider(MongoDatabaseFactory mongoDatabaseFactory) {
        // true: lock times use the MongoDB server clock, so clock drift between instances doesn't matter
        return MongoLockProvider.create(mongoDatabaseFactory.getMongoDatabase(), true);
    }
}
