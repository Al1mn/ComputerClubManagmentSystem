package floopy.dev.cybercore.dao;

import java.time.Instant;
import java.util.List;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

@Repository
public class ChatDao {
    private final JdbcClient db;

    public ChatDao(JdbcClient db) {
        this.db = db;
    }

    public record Message(long id, String body, boolean admin, Instant sentAt, boolean seen) {}
    public record ThreadPreview(long id, String name, String email, String snippet, boolean admin, long unread) {}

    public List<ThreadPreview> inbox() {
        return db.sql("""
                SELECT u.id, u.name, u.email, left(m.body, 100) AS snippet, m.sender_id <> u.id AS admin,
                       (SELECT count(*) FROM chat_message c WHERE c.customer_id = u.id
                        AND c.sender_id = u.id AND c.read_at IS NULL) AS unread
                FROM club_user u
                JOIN LATERAL (SELECT id, body, sender_id FROM chat_message
                              WHERE customer_id = u.id ORDER BY id DESC LIMIT 1) m ON true
                WHERE u.deleted_at IS NULL AND u.role = 'CUSTOMER'
                ORDER BY m.id DESC
                """).query(ThreadPreview.class).list();
    }

    public long unread(long viewer, boolean admin) {
        String incoming = admin ? "sender_id = customer_id" : "customer_id = :viewer AND sender_id <> customer_id";
        var query = db.sql("SELECT count(*) FROM chat_message WHERE read_at IS NULL AND " + incoming);
        return (admin ? query : query.param("viewer", viewer)).query(Long.class).single();
    }

    public List<Message> history(long customer, long before, int limit) {
        return db.sql("""
                SELECT id, body, sender_id <> customer_id AS admin, sent_at, read_at IS NOT NULL AS seen
                FROM chat_message WHERE customer_id = ? AND id < ? ORDER BY id DESC LIMIT ?
                """).params(customer, before, limit).query(Message.class).list();
    }

    public void send(long customer, long actor, String body) {
        db.sql("INSERT INTO chat_message(customer_id, sender_id, body) VALUES (?, ?, ?)")
                .params(customer, actor, body).update();
    }

    public void markRead(long customer, boolean admin, long through) {
        db.sql("""
                UPDATE chat_message SET read_at = now()
                WHERE customer_id = ? AND (sender_id = customer_id) = ? AND id <= ? AND read_at IS NULL
                """).params(customer, admin, through).update();
    }

    public void clear(long customer) {
        db.sql("DELETE FROM chat_message WHERE customer_id = ?").param(customer).update();
    }
}
