
package com.skillsync.repository;

import com.skillsync.model.Session;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.jdbc.support.KeyHolder;
import org.springframework.stereotype.Repository;

import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.Statement;
import java.sql.Timestamp;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;
import java.util.Optional;

@Repository
public class SessionRepository {

    private final JdbcTemplate jdbcTemplate;

    public SessionRepository(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    private final RowMapper<Session> sessionRowMapper = (rs, rowNum) -> {
        Session s = new Session();

        s.setSessionId(rs.getInt("session_id"));
        s.setLearnerId(rs.getInt("requester_id"));
        s.setTeacherId(rs.getInt("recipient_id"));
        s.setSkillId(rs.getInt("skill_id"));

        Timestamp proposedAt = rs.getTimestamp("proposed_at");

        if (proposedAt != null) {
            LocalDateTime dateTime = proposedAt.toLocalDateTime();
            s.setSessionDate(dateTime.toLocalDate());
            s.setStartTime(dateTime.toLocalTime());
        }

        s.setDurationMinutes(rs.getInt("duration_minutes"));
        s.setFormat(rs.getString("format"));
        s.setLearningObjective(rs.getString("message"));
        s.setStatus(rs.getString("status"));

        Timestamp created = rs.getTimestamp("created_at");
        if (created != null) {
            s.setCreatedAt(created.toLocalDateTime());
        }

        Timestamp updated = rs.getTimestamp("updated_at");
        if (updated != null) {
            s.setUpdatedAt(updated.toLocalDateTime());
        }

        s.setLearnerName(rs.getString("learner_name"));
        s.setTeacherName(rs.getString("teacher_name"));
        s.setSkillName(rs.getString("skill_name"));

        return s;
    };

    private final String BASE_SELECT_SQL =
        "SELECT s.*, " +
        "l.full_name AS learner_name, " +
        "t.full_name AS teacher_name, " +
        "sk.skill_name " +
        "FROM sessions s " +
        "JOIN students l ON s.requester_id = l.student_id " +
        "JOIN students t ON s.recipient_id = t.student_id " +
        "JOIN skills sk ON s.skill_id = sk.skill_id ";

    public Optional<Session> findById(Integer sessionId) {
        String sql = BASE_SELECT_SQL +
            "WHERE s.session_id = ?";

        List<Session> results =
            jdbcTemplate.query(sql, sessionRowMapper, sessionId);

        return results.stream().findFirst();
    }

    public List<Session> findIncomingByTeacherId(Integer teacherId) {
        String sql = BASE_SELECT_SQL +
            "WHERE s.recipient_id = ? " +
            "AND s.status = 'PENDING' " +
            "ORDER BY s.proposed_at ASC";

        return jdbcTemplate.query(sql, sessionRowMapper, teacherId);
    }

    public List<Session> findOutgoingByLearnerId(Integer learnerId) {
        String sql = BASE_SELECT_SQL +
            "WHERE s.requester_id = ? " +
            "AND s.status = 'PENDING' " +
            "ORDER BY s.proposed_at ASC";

        return jdbcTemplate.query(sql, sessionRowMapper, learnerId);
    }

    public List<Session> findUpcomingByStudentId(Integer studentId) {
        String sql = BASE_SELECT_SQL +
            "WHERE (s.requester_id = ? OR s.recipient_id = ?) " +
            "AND s.status = 'ACCEPTED' " +
            "ORDER BY s.proposed_at ASC";

        return jdbcTemplate.query(
            sql, sessionRowMapper, studentId, studentId
        );
    }

    public List<Session> findCompletedByStudentId(Integer studentId) {
        String sql = BASE_SELECT_SQL +
            "WHERE (s.requester_id = ? OR s.recipient_id = ?) " +
            "AND s.status = 'COMPLETED' " +
            "ORDER BY s.proposed_at DESC";

        return jdbcTemplate.query(
            sql, sessionRowMapper, studentId, studentId
        );
    }

    public List<Session> findHistoryByStudentId(Integer studentId) {
        String sql = BASE_SELECT_SQL +
            "WHERE (s.requester_id = ? OR s.recipient_id = ?) " +
            "ORDER BY s.proposed_at DESC";

        return jdbcTemplate.query(
            sql, sessionRowMapper, studentId, studentId
        );
    }

    public boolean hasOverlappingAcceptedSession(
        Integer teacherId,
        LocalDate date,
        LocalTime startTime,
        Integer durationMinutes
    ) {
        LocalDateTime requestedStart =
            LocalDateTime.of(date, startTime);

        int requestedDuration =
            durationMinutes != null ? durationMinutes : 60;

        String sql =
            "SELECT COUNT(*) FROM sessions " +
            "WHERE recipient_id = ? " +
            "AND status = 'ACCEPTED' " +
            "AND proposed_at < TIMESTAMPADD(MINUTE, ?, ?) " +
            "AND TIMESTAMPADD(MINUTE, duration_minutes, proposed_at) > ?";

        Integer count = jdbcTemplate.queryForObject(
            sql,
            Integer.class,
            teacherId,
            requestedDuration,
            Timestamp.valueOf(requestedStart),
            Timestamp.valueOf(requestedStart)
        );

        return count != null && count > 0;
    }

    public Session save(Session s) {

        if (s.getSessionId() == null) {

            String sql =
                "INSERT INTO sessions " +
                "(requester_id, recipient_id, skill_id, proposed_at, " +
                "message, duration_minutes, format, status) " +
                "VALUES (?, ?, ?, ?, ?, ?, ?, ?)";

            KeyHolder keyHolder = new GeneratedKeyHolder();

            jdbcTemplate.update(connection -> {

                PreparedStatement ps = connection.prepareStatement(
                    sql,
                    Statement.RETURN_GENERATED_KEYS
                );

                LocalDateTime proposedAt = LocalDateTime.of(
                    s.getSessionDate(),
                    s.getStartTime()
                );

                ps.setInt(1, s.getLearnerId());
                ps.setInt(2, s.getTeacherId());
                ps.setInt(3, s.getSkillId());
                ps.setTimestamp(4, Timestamp.valueOf(proposedAt));
                ps.setString(5, s.getLearningObjective());

                ps.setInt(
                    6,
                    s.getDurationMinutes() != null
                        ? s.getDurationMinutes()
                        : 60
                );

                ps.setString(
                    7,
                    s.getFormat() != null
                        ? s.getFormat()
                        : "ONLINE"
                );

                ps.setString(
                    8,
                    s.getStatus() != null
                        ? s.getStatus()
                        : "PENDING"
                );

                return ps;

            }, keyHolder);

            if (keyHolder.getKey() != null) {
                s.setSessionId(keyHolder.getKey().intValue());
            }

            return s;

        } else {

            updateStatus(s.getSessionId(), s.getStatus());
            return s;
        }
    }

    public void updateStatus(Integer sessionId, String status) {
        jdbcTemplate.update(
            "UPDATE sessions SET status = ? WHERE session_id = ?",
            status,
            sessionId
        );
    }

    public Integer countCompletedByStudentId(Integer studentId) {
        String sql =
            "SELECT COUNT(*) FROM sessions " +
            "WHERE (requester_id = ? OR recipient_id = ?) " +
            "AND status = 'COMPLETED'";

        Integer count = jdbcTemplate.queryForObject(
            sql, Integer.class, studentId, studentId
        );

        return count != null ? count : 0;
    }

    public Integer countTotalSessions() {
        Integer count = jdbcTemplate.queryForObject(
            "SELECT COUNT(*) FROM sessions",
            Integer.class
        );

        return count != null ? count : 0;
    }
}
