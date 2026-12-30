package com.occasio.backend.dto.organizer;

import com.occasio.backend.enums.VerificationStatus;
import java.util.List;

public record VerificationResponse(
    long id, VerificationStatus status, String note, List<Long> fileIds) {}
