package com.tasks.taskservice.assignment;

import org.apache.kafka.clients.admin.NewTopic;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.kafka.config.TopicBuilder;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import java.util.concurrent.TimeUnit;

@Component
public class AssignmentPublisher {
    private final JdbcTemplate jdbc;
    private final KafkaTemplate<String, String> kafka;
    private final String topic;

    public AssignmentPublisher(JdbcTemplate jdbc, KafkaTemplate<String, String> kafka,
                            @Value("${tasks.topic}") String topic) {
        this.jdbc = jdbc;
        this.kafka = kafka;
        this.topic = topic;
    }

    @Bean
    NewTopic assignmentTopic() {
        return TopicBuilder.name(topic).partitions(1).replicas(1).build();
    }

    // Сеть используется только в фоновом потоке, после завершения запроса клиента.
    @Scheduled(fixedDelayString = "${tasks.publish-ms:500}")
    @Transactional(rollbackFor = Exception.class)
    public void publish() throws Exception {
        var pending = jdbc.queryForList("""
                SELECT seq, assignment_id, payload FROM assignment_outbox
                WHERE published_at IS NULL ORDER BY seq LIMIT 25 FOR UPDATE SKIP LOCKED
                """);
        for (var row : pending) {
            kafka.send(topic, row.get("assignment_id").toString(), (String) row.get("payload"))
                    .get(8, TimeUnit.SECONDS);
            jdbc.update("UPDATE assignment_outbox SET published_at = now() WHERE seq = ?", row.get("seq"));
        }
    }
}
