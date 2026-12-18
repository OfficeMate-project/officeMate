package officemate.chat.quota;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "chat_quota")
class ChatQuota {
    @Id
    @Column(name = "employee_key", length = 64)
    String employeeKey;

    @Column(name = "reset_at")
    long resetAt;

    @Column(name = "used_tokens")
    long usedTokens;

    @Column(name = "request_times", length = 2048)
    String requestTimes;

    @Column(name = "lease_until")
    long leaseUntil;

    @Column(name = "lease_id")
    String leaseId;

    protected ChatQuota() {}
}
