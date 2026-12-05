package com.logops.logservice.application.port.in;

import com.logops.logservice.domain.enums.TicketPreparationStatus;
import com.logops.logservice.domain.model.IncidentTicketProposal;
import com.logops.logservice.domain.model.LogAnalysis;
import com.logops.logservice.domain.model.LogEvent;
import com.logops.logservice.domain.model.TicketPublication;

public interface PrepareIncidentTicketPort {
    TicketPreparationResult prepare(LogEvent event, LogAnalysis analysis);

    record TicketPreparationResult(
            TicketPreparationStatus status,
            IncidentTicketProposal proposal,
            TicketPublication publication) {

        public static TicketPreparationResult rejected(TicketPreparationStatus status) {
            return new TicketPreparationResult(status, null, null);
        }

        public static TicketPreparationResult alreadyPublished(TicketPublication publication) {
            return new TicketPreparationResult(
                    TicketPreparationStatus.ALREADY_PUBLISHED, null, publication);
        }

        public static TicketPreparationResult published(
                IncidentTicketProposal proposal, TicketPublication publication) {
            return new TicketPreparationResult(
                    TicketPreparationStatus.PUBLISHED, proposal, publication);
        }
    }
}
