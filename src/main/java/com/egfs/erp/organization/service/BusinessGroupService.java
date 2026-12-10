package com.egfs.erp.organization.service;

import com.egfs.erp.organization.domain.BusinessGroup;
import com.egfs.erp.organization.repository.BusinessGroupRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@Service
public class BusinessGroupService {

    private final BusinessGroupRepository groupRepository;

    public BusinessGroupService(BusinessGroupRepository groupRepository) {
        this.groupRepository = groupRepository;
    }

    @Transactional(readOnly = true)
    public GroupSelection select(Long requestedGroupId) {
        List<BusinessGroup> groups = groupRepository.findAllByOrderByNameAsc();
        BusinessGroup selected = null;
        if (requestedGroupId != null) {
            selected = groups.stream()
                    .filter(group -> group.getId().equals(requestedGroupId))
                    .findFirst()
                    .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Business group not found"));
        } else if (groups.size() == 1) {
            selected = groups.getFirst();
        }
        return new GroupSelection(groups, selected);
    }

    public record GroupSelection(List<BusinessGroup> groups, BusinessGroup selectedGroup) {
    }
}
