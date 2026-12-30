package com.occasio.backend.dto.attendance;

import com.occasio.backend.enums.AttendanceStatus;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

public record ManualAttendanceRequest(
    @Positive long attendanceId,
    @NotNull AttendanceStatus status,
    @NotBlank @Size(max = 500) String reason) {}
