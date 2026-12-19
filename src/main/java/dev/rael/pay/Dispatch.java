package dev.rael.pay;

import java.time.Duration;
import java.util.concurrent.TimeUnit;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
@ConditionalOnProperty(name="dispatch.enabled", havingValue="true")
public class Dispatch {
    private final JdbcTemplate db;
    private final KafkaTemplate<String,String> kafka;
    private final StringRedisTemplate redis;

    public Dispatch(JdbcTemplate db, KafkaTemplate<String,String> kafka, StringRedisTemplate redis) {
        this.db=db;
        this.kafka=kafka;
        this.redis=redis;
    }

    @Scheduled(fixedDelay=2000)
    public void publish() throws Exception {
        for (String id : db.queryForList("select id from transfer where published=false order by id limit 50", String.class)) {
            if (Boolean.TRUE.equals(redis.opsForValue().setIfAbsent("dispatch:"+id,"1",Duration.ofSeconds(30)))) {
                kafka.send("payments.settled",id,id).get(10,TimeUnit.SECONDS);
                db.update("update transfer set published=true where id=?",id);
            }
        }
    }
}
