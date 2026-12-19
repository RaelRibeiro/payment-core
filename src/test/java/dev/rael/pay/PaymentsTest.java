package dev.rael.pay;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.server.ResponseStatusException;
import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
class PaymentsTest {
    @Autowired Payments service;
    @Autowired JdbcTemplate db;

    @Test void settleOnceAndRollback() throws Exception {
        db.update("insert into account values('a',100),('b',0)");
        var transfer = new Payments.Transfer("a","b",75);
        try (var executor = java.util.concurrent.Executors.newFixedThreadPool(8)) {
            var tasks = java.util.stream.IntStream.range(0,32)
                .mapToObj(i -> executor.submit(() -> service.submit("same",transfer))).toList();
            for (var task : tasks) assertEquals("same",task.get().get("receipt"));
        }
        assertThrows(ResponseStatusException.class, () -> service.submit("same",new Payments.Transfer("a","b",1)));
        assertThrows(ResponseStatusException.class, () -> service.submit("other",transfer));
        assertEquals(1,db.queryForObject("select count(*) from transfer",Integer.class));
        assertEquals(25,db.queryForObject("select cents from account where id='a'",Integer.class));
        assertEquals(100,db.queryForObject("select sum(cents) from account",Integer.class));
    }
}
