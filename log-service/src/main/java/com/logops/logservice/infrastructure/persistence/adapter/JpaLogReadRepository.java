package com.logops.logservice.infrastructure.persistence.adapter;

import com.logops.logservice.application.model.LogReadModels.Analysis;
import com.logops.logservice.application.model.LogReadModels.Detail;
import com.logops.logservice.application.model.LogReadModels.Event;
import com.logops.logservice.application.model.LogReadModels.Page;
import com.logops.logservice.application.model.LogReadModels.Proposal;
import com.logops.logservice.application.model.LogReadModels.Scope;
import com.logops.logservice.application.port.out.LogReadRepositoryPort;
import com.logops.logservice.infrastructure.persistence.repository.LogReadJpaRepository;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;
import java.util.UUID;

@Repository
@Transactional(readOnly = true)
public class JpaLogReadRepository implements LogReadRepositoryPort {
    private final LogReadJpaRepository events;
    public JpaLogReadRepository(LogReadJpaRepository events) {
        this.events = events;
    }

    @Override
    public Page list(Scope scope, int page, int size) {
        var result = events.listAllowed(scope.environments().contains("*"), scope.environments(),
                scope.services().contains("*"), scope.services(), PageRequest.of(page, size));
        return new Page(result.getContent().stream().map(JpaLogReadRepository::event).toList(),
                page, size, result.getTotalElements());
    }

    @Override
    public Optional<Detail> detail(Scope scope, UUID id) {
        return events.findAllowed(id, scope.environments().contains("*"), scope.environments(),
                scope.services().contains("*"), scope.services()).map(view -> {
                    var analysis = view.getAnalysisLevel() == null ? null : new Analysis(
                            view.getAnalysisLevel(), view.getAnalysisFamily(), view.getAnalysisSeverity());
                    var proposal = view.getProposalId() == null ? null : new Proposal(
                            view.getProposalId(), view.getProposalCreatedAt(), view.getProposalFamily(),
                            view.getProposalSeverity(), view.getProposalStatus());
                    return new Detail(event(view), analysis, proposal);
                });
    }

    private static Event event(LogReadJpaRepository.EventView view) {
        return new Event(view.getId(), view.getOccurredAt(), view.getLevel());
    }
}
