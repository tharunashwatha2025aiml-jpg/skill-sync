package com.skillsync.model;

import java.time.LocalTime;

/**
 * Represents a weekly recurring availability slot for a student.
 *
 * Maps to the `availability` table:
 *   availability_id, student_id, day_of_week, start_time, end_time, timezone
 */
public class Availability {

    private Integer availabilityId;
    private Integer studentId;
    private String  dayOfWeek;    // e.g. "Monday", "Tuesday" ...
    private String  startTime;    // stored as VARCHAR "HH:mm" in mock, TIME in DB
    private String  endTime;
    private String  timezone;     // e.g. "IST"

    public Availability() {}

    public Availability(Integer studentId, String dayOfWeek, String startTime, String endTime, String timezone) {
        this.studentId   = studentId;
        this.dayOfWeek   = dayOfWeek;
        this.startTime   = startTime;
        this.endTime     = endTime;
        this.timezone    = timezone;
    }

    // ── Getters & Setters ────────────────────────────────────────────────────

    public Integer getAvailabilityId() { return availabilityId; }
    public void    setAvailabilityId(Integer availabilityId) { this.availabilityId = availabilityId; }

    public Integer getStudentId() { return studentId; }
    public void    setStudentId(Integer studentId) { this.studentId = studentId; }

    public String getDayOfWeek() { return dayOfWeek; }
    public void   setDayOfWeek(String dayOfWeek) { this.dayOfWeek = dayOfWeek; }

    public String getStartTime() { return startTime; }
    public void   setStartTime(String startTime) { this.startTime = startTime; }

    public String getEndTime() { return endTime; }
    public void   setEndTime(String endTime) { this.endTime = endTime; }

    public String getTimezone() { return timezone; }
    public void   setTimezone(String timezone) { this.timezone = timezone; }
}
