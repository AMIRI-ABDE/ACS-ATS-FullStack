package com.acs.ats.dto.response;

import lombok.Data;

/**
 * KPIs du tableau de bord (EF-4.1).
 */
@Data
public class DashboardResponse {
    private long totalCvReceived;
    private long cvProcessed;
    private long cvPending;
    private long requestsPending;
    private long requestsInProgress;
    private long requestsClosed;
    private long overdueRequests;
    private long candidatesRetained;
}
