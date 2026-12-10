package com.egfs.erp.legacy.group;

import com.egfs.erp.organization.domain.BusinessGroup;
import org.springframework.stereotype.Service;

@Service
public class GroupInfoCompatibilityService {

    public GroupInfoView synchronizeFromGroupInfo(BusinessGroup group) {
        return new GroupInfoView(
                group.getLegacyGroupId(),
                group.getName(),
                group.getSubName(),
                group.getAddress1(),
                group.getAddress2(),
                group.getPoBox());
    }

    public record GroupInfoView(Long legacyGroupId, String name, String subName,
                                String address1, String address2, String poBox) {
    }
}
