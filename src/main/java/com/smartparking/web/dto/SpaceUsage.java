package com.smartparking.web.dto;

import java.math.BigDecimal;

public record SpaceUsage(String spaceCode, long sessions, BigDecimal revenue) {
}
