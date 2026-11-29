package com.skillsync.repository;

import com.skillsync.model.Availability;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.jdbc.support.KeyHolder;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.sql.PreparedStatement;
import java.sql.Statement;
import java.util.List;

/**
 * JDBC-backed repository for the `availability` table.
 *
 * Table definition:
 *   CREATE TABLE availability (
 *       availability_id  INT AUTO_INCREMENT PRIMARY KEY,
 *       student_id       INT          NOT NULL,
 *       day_of_week      VARCHAR(15)  NOT NULL,
 *       start_time       TIME         NOT NULL,
 *       end_time         TIME         NOT NULL,
 *       timezone         VARCHAR(20)  NOT NULL DEFAULT 'IST',
 *       FOREIGN KEY (student_id) REFERENCES students(student_id) ON DELETE CASCADE
 *   );
 */
@Repository
public class AvailabilityRepository {

    private final JdbcTemplate jdbcTemplate;

    public AvailabilityRepository(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    private final RowMapper<Availability> rowMapper = (rs, rowNum) -> {
        Availability a = new Availability();
        a.setAvailabilityId(rs.getInt("availability_id"));
        a.setStudentId(rs.getInt("student_id"));
        a.setDayOfWeek(rs.getString("day_of_week"));
        // TIME columns come back as "HH:mm:ss"; normalise to "HH:mm" for the frontend
        String start = rs.getString("start_time");
        String end   = rs.getString("end_time");
        a.setStartTime(start != null && start.length() > 5 ? start.substring(0, 5) : start);
        a.setEndTime(end   != null && end.length()   > 5 ? end.substring(0, 5)   : end);
        a.setTimezone(rs.getString("timezone"));
        return a;
    };

    /**
     * Returns all availability slots for a given student, ordered by day and start time.
     */
    public List<Availability> findByStudentId(Integer studentId) {
        String sql = "SELECT * FROM availability WHERE student_id = ? " +
                     "ORDER BY FIELD(day_of_week,'Monday','Tuesday','Wednesday','Thursday','Friday','Saturday','Sunday'), start_time";
        return jdbcTemplate.query(sql, rowMapper, studentId);
    }

    /**
     * Atomically replaces all availability slots for a student.
     * Deletes the existing slots and inserts the new list in a single transaction.
     */
    @Transactional
    public void replaceStudentAvailability(Integer studentId, List<Availability> slots) {
        // Delete all existing slots for this student
        jdbcTemplate.update("DELETE FROM availability WHERE student_id = ?", studentId);

        if (slots == null || slots.isEmpty()) {
            return;
        }

        String sql = "INSERT INTO availability (student_id, day_of_week, start_time, end_time, timezone) " +
                     "VALUES (?, ?, ?, ?, ?)";

        for (Availability slot : slots) {
            KeyHolder keyHolder = new GeneratedKeyHolder();
            jdbcTemplate.update(connection -> {
                PreparedStatement ps = connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS);
                ps.setInt(1, studentId);
                ps.setString(2, slot.getDayOfWeek());
                ps.setString(3, slot.getStartTime());
                ps.setString(4, slot.getEndTime());
                ps.setString(5, slot.getTimezone() != null ? slot.getTimezone() : "IST");
                return ps;
            }, keyHolder);

            if (keyHolder.getKey() != null) {
                slot.setAvailabilityId(keyHolder.getKey().intValue());
                slot.setStudentId(studentId);
            }
        }
    }
}
