package officemate.regulation.service;

import com.github.benmanes.caffeine.cache.Caffeine;
import java.time.Duration;
import org.springframework.cache.Cache;
import org.springframework.cache.caffeine.CaffeineCache;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

@Component
public class RegulationAnswerCache {
    private volatile Cache current = create();

    private static Cache create() {
        return new CaffeineCache("regulationAnswers", Caffeine.newBuilder()
                .maximumSize(500).expireAfterWrite(Duration.ofMinutes(10)).build());
    }

    public Cache snapshot() {
        return current;
    }

    public void invalidateAfterCommit() {
        if (!TransactionSynchronizationManager.isSynchronizationActive()) {
            current = create();
            return;
        }
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCommit() {
                // 변경 전 시작한 요청이 늦게 끝나도 새 캐시에는 기록하지 못한다.
                current = create();
            }
        });
    }
}
