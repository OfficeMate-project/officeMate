package officemate.chat.quota;

import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.Arrays;
import java.util.UUID;
import java.util.stream.Collectors;
import java.util.stream.LongStream;
import officemate.global.exception.BusinessException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(propagation = Propagation.REQUIRES_NEW)
public class ChatQuotaStore {
    private static final ZoneId SEOUL = ZoneId.of("Asia/Seoul");
    private static final DateTimeFormatter DISPLAY = DateTimeFormatter.ofPattern("MM-dd HH:mm:ss").withZone(SEOUL);
    private final EntityManager em;
    private final int tokens;
    private final int perMinute;
    private final Duration refill;

    public ChatQuotaStore(EntityManager em, @Value("${officemate.chat.quota.tokens}") int tokens,
                          @Value("${officemate.chat.quota.per-minute}") int perMinute,
                          @Value("${officemate.chat.quota.refill}") Duration refill) {
        if (tokens < 1 || perMinute < 1 || perMinute > 100 || refill.toMillis() < 1000) {
            throw new IllegalArgumentException("Invalid chat quota settings");
        }
        this.em = em;
        this.tokens = tokens;
        this.perMinute = perMinute;
        this.refill = refill;
    }

    // 인증된 직원의 대화 키로 한 행만 생성한다. 동시에 첫 요청이 들어와도 중복되지 않는다.
    public void countQuestion(String key) {
        em.createNativeQuery("""
                INSERT INTO chat_quota (employee_key, reset_at, used_tokens, request_times, lease_until)
                VALUES (:key, 0, 0, '', 0) ON DUPLICATE KEY UPDATE employee_key = employee_key
                """).setParameter("key", key).executeUpdate();
        var row = lock(key);
        long now = System.currentTimeMillis();
        var recent = Arrays.stream(row.requestTimes.split(",")).filter(s -> !s.isEmpty())
                .mapToLong(Long::parseLong).filter(t -> t > now - 60_000).toArray();
        if (recent.length >= perMinute) {
            throw new BusinessException(ChatLimit.CHAT_RATE_LIMIT, ChatLimit.CHAT_RATE_LIMIT.getMessage()
                    + " " + DISPLAY.format(Instant.ofEpochMilli(recent[0] + 60_000)) + " (KST)부터 다시 질문할 수 있습니다.");
        }
        row.requestTimes = LongStream.concat(Arrays.stream(recent), LongStream.of(now))
                .mapToObj(Long::toString).collect(Collectors.joining(","));
    }

    public record Reservation(String key, String id, long reserved, long resetAt) {}

    public Reservation reserve(String key) {
        var row = lock(key);
        long now = System.currentTimeMillis();
        if (row.leaseUntil > now) throw new BusinessException(ChatLimit.CHAT_IN_PROGRESS);
        if (now >= row.resetAt) {
            row.usedTokens = 0;
            row.resetAt = nextReset(now, refill);
        }
        long remaining = tokens - row.usedTokens;
        if (remaining <= 0) {
            throw new BusinessException(ChatLimit.CHAT_TOKEN_LIMIT, "AI 사용량을 모두 소진했습니다. "
                    + DISPLAY.format(Instant.ofEpochMilli(row.resetAt)) + " (KST)에 다시 충전됩니다.");
        }
        long reserved = Math.min(1000, remaining);
        row.usedTokens += reserved;
        row.leaseId = UUID.randomUUID().toString();
        row.leaseUntil = now + Duration.ofMinutes(5).toMillis();
        return new Reservation(key, row.leaseId, reserved, row.resetAt);
    }

    public void settle(Reservation reservation, long actual) {
        var row = lock(reservation.key());
        // 지연된 이전 요청이 새 요청의 잠금을 해제하거나 새 주기의 잔액을 차감하지 않는다.
        if (row.resetAt == reservation.resetAt()) row.usedTokens += actual - reservation.reserved();
        if (reservation.id().equals(row.leaseId)) {
            row.leaseId = null;
            row.leaseUntil = 0;
        }
    }

    static long nextReset(long now, Duration refill) {
        // 한국 자정을 기준으로 고정된 시간 구간을 사용한다.
        long origin = Instant.EPOCH.atZone(SEOUL).toLocalDate().atStartOfDay(SEOUL).toInstant().toEpochMilli();
        return now + refill.toMillis() - Math.floorMod(now - origin, refill.toMillis());
    }

    private ChatQuota lock(String key) {
        return em.find(ChatQuota.class, key, LockModeType.PESSIMISTIC_WRITE);
    }
}
