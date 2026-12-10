package com.egfs.erp.legacy.group;

import com.egfs.erp.legacy.group.GroupInfoCompatibilityService.GroupInfoView;
import com.egfs.erp.organization.domain.BusinessGroup;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class GroupInfoCompatibilityServiceTest {

    private final GroupInfoCompatibilityService service = new GroupInfoCompatibilityService();

    @Test
    void synchronizesOnlyRecoveredMainFormFieldsWithoutDefaults() {
        BusinessGroup group = new BusinessGroup("CODE", "Recovered name", null);
        group.setLegacyGroupId(42L);
        group.setSubName("Recovered secondary name");
        group.setAddress1("First address");
        group.setAddress2("Second address");
        group.setPoBox("12345678");
        group.setPeriodDescription("Not part of the six-field synchronization");

        GroupInfoView result = service.synchronizeFromGroupInfo(group);

        assertThat(result.legacyGroupId()).isEqualTo(42L);
        assertThat(result.name()).isEqualTo("Recovered name");
        assertThat(result.subName()).isEqualTo("Recovered secondary name");
        assertThat(result.address1()).isEqualTo("First address");
        assertThat(result.address2()).isEqualTo("Second address");
        assertThat(result.poBox()).isEqualTo("12345678");
    }

    @Test
    void preservesMissingValues() {
        BusinessGroup group = new BusinessGroup("CODE", "Recovered name", null);

        GroupInfoView result = service.synchronizeFromGroupInfo(group);

        assertThat(result.legacyGroupId()).isNull();
        assertThat(result.name()).isEqualTo("Recovered name");
        assertThat(result.subName()).isNull();
        assertThat(result.address1()).isNull();
        assertThat(result.address2()).isNull();
        assertThat(result.poBox()).isNull();
    }
}
