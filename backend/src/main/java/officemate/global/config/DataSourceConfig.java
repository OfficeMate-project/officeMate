package officemate.global.config;

import com.zaxxer.hikari.HikariDataSource;
import org.springframework.ai.embedding.EmbeddingModel;
import org.springframework.ai.vectorstore.pgvector.PgVectorStore;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.jdbc.core.JdbcTemplate;

@Configuration(proxyBeanMethods = false)
@ConditionalOnProperty(name = "PG_DATABASE")
public class DataSourceConfig {

    // JPA와 기본 JdbcTemplate은 기존 MariaDB 연결을 사용한다.
    @Bean(defaultCandidate = false, destroyMethod = "close")
    HikariDataSource vectorDataSource(
            @Value("${PG_HOST:127.0.0.1}") String host,
            @Value("${PG_PORT:5432}") int port,
            @Value("${PG_DATABASE}") String database,
            @Value("${PG_USERNAME}") String username,
            @Value("${PG_PASSWORD}") String password) {
        HikariDataSource pool = new HikariDataSource();
        pool.setJdbcUrl("jdbc:postgresql://" + host + ":" + port + "/" + database);
        pool.setUsername(username);
        pool.setPassword(password);
        pool.setPoolName("pgvector");
        return pool;
    }

    @Bean
    PgVectorStore pgVectorStore(@Qualifier("vectorDataSource") HikariDataSource pool,
                                EmbeddingModel embeddingModel,
                                @Value("${spring.ai.vectorstore.pgvector.dimensions}") int dimensions,
                                @Value("${spring.ai.vectorstore.pgvector.initialize-schema}") boolean initialize) {
        return PgVectorStore.builder(new JdbcTemplate(pool), embeddingModel)
                .dimensions(dimensions)
                .initializeSchema(initialize)
                .build();
    }
}
