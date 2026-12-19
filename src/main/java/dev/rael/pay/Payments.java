package dev.rael.pay;

import java.util.Map;
import java.util.List;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

@SpringBootApplication
@EnableScheduling
@RestController
public class Payments {
    private final JdbcTemplate db;

    public Payments(JdbcTemplate db) {
        this.db = db;
    }

    public static void main(String[] args) {
        SpringApplication.run(Payments.class, args);
    }

    public record Transfer(String debit, String credit, long cents) {}

    private boolean valid(String value) {
        return value != null && value.matches("[a-zA-Z0-9_-]{1,64}");
    }

    @PostMapping("/transfers")
    @Transactional
    public Map<String, String> submit(@RequestHeader("Idempotency-Key") String id, @RequestBody Transfer t) {
        if (!valid(id) || !valid(t.debit()) || !valid(t.credit()) || t.cents() <= 0 || t.debit().equals(t.credit()))
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST);
        var accounts = db.queryForList("select id from account where id in (?,?) order by id for update",
                String.class, t.debit(), t.credit());
        if (accounts.size() != 2) throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        List<Transfer> previous = db.query("select debit, credit, cents from transfer where id=?",
                (r, i) -> new Transfer(r.getString(1), r.getString(2), r.getLong(3)), id);
        if (!previous.isEmpty() && !previous.get(0).equals(t))
            throw new ResponseStatusException(HttpStatus.CONFLICT);
        if (previous.isEmpty()) {
            try {
                db.update("insert into transfer(id,debit,credit,cents) values(?,?,?,?)", id,t.debit(),t.credit(),t.cents());
            } catch (DuplicateKeyException e) {
                throw new ResponseStatusException(HttpStatus.CONFLICT);
            }
            if (db.update("update account set cents=cents-? where id=? and cents>=?", t.cents(),t.debit(),t.cents()) != 1)
                throw new ResponseStatusException(HttpStatus.UNPROCESSABLE_ENTITY);
            db.update("update account set cents=cents+? where id=?", t.cents(),t.credit());
        }
        return Map.of("receipt",id);
    }

    @GetMapping("/reconciliation")
    public Map<String,Object> totals() {
        return db.queryForMap("select sum(cents) as total_cents, (select count(*) from transfer where published=false) as pending from account");
    }
}
