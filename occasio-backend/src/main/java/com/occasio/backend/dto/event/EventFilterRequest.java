package com.occasio.backend.dto.event;

import com.occasio.backend.enums.EventType;

public record EventFilterRequest(EventType type, String city) {}
