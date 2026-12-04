package kr.system.reselling.shoes.service.catalog.domain;

import org.jspecify.annotations.Nullable;
import org.jspecify.annotations.NonNull;

import kr.system.reselling.shoes.domain.pagination.PageQuery;
import kr.system.reselling.shoes.domain.pagination.PageResult;
import kr.system.reselling.shoes.service.catalog.domain.exception.CatalogNotFoundException;
import kr.system.reselling.shoes.service.catalog.domain.mapper.ResolutionGroupDataMapper;
import kr.system.reselling.shoes.service.catalog.domain.ports.input.service.CatalogApplicationService.*;
import kr.system.reselling.shoes.service.catalog.domain.ports.input.service.CatalogApplicationService.ResolutionQueryType;
import kr.system.reselling.shoes.service.catalog.domain.ports.input.service.CatalogApplicationService.ResolutionGroupDetailResult;
import kr.system.reselling.shoes.service.catalog.domain.ports.input.service.CatalogApplicationService.ResolutionGroupSummaryResult;
import kr.system.reselling.shoes.service.catalog.domain.ports.output.repository.ResolutionGroupRepository;
import kr.system.reselling.shoes.service.catalog.domain.ports.output.repository.ResolutionGroupRepository.ResolutionGroupDetailRow;
import kr.system.reselling.shoes.service.catalog.domain.ports.output.repository.ResolutionGroupRepository.ResolutionGroupSummaryRow;
import kr.system.reselling.shoes.service.catalog.domain.valueobject.ResolutionGroupStatus;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.validation.annotation.Validated;

import java.util.List;
import java.util.UUID;

@Service
@Validated
@RequiredArgsConstructor
public class ResolutionGroupApplicationServiceImpl {

    private final ResolutionGroupRepository resolutionGroupRepository;
    private final ResolutionGroupDataMapper resolutionGroupDataMapper;

    @Transactional(readOnly = true)
    public @NonNull PageResult<? extends ResolutionGroupSummaryResult> findResolutionGroups(
            final @Nullable ResolutionQueryType type,
            final @Nullable ResolutionGroupStatus status,
            final @NonNull PageQuery pageQuery) {
        final String repositoryType = type == null || type == ResolutionQueryType.ALL
                ? null
                : type.name();
        final PageResult<ResolutionGroupSummaryRow> page =
                resolutionGroupRepository.findResolutionGroups(
                        repositoryType,
                        status,
                        pageQuery);
        final List<ResolutionGroupSummaryResult> content = page.content().stream()
                .map(resolutionGroupDataMapper::toSummary)
                .toList();
        return new PageResult<>(
                content,
                page.page(),
                page.size(),
                page.totalElements(),
                page.totalPages());
    }

    @Transactional(readOnly = true)
    public @NonNull ResolutionGroupDetailResult findResolutionGroup(final @NonNull UUID resolutionGroupId) {
        final ResolutionGroupDetailRow row = resolutionGroupRepository
                .findResolutionGroup(resolutionGroupId)
                .orElseThrow(() -> new CatalogNotFoundException(
                        "ResolutionGroup not found: " + resolutionGroupId));
        return resolutionGroupDataMapper.toDetail(row);
    }
}
