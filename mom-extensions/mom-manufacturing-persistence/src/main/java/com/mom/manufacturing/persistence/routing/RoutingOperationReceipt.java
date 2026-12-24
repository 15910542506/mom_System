package com.mom.manufacturing.persistence.routing;

import java.math.BigDecimal;

public record RoutingOperationReceipt(long id, int operationNo, String operationCode, String operationName,
                                      String workCenterCode, BigDecimal standardSetupMinutes,
                                      BigDecimal standardRunMinutes, boolean outsource) { }
