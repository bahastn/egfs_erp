package com.egfs.erp;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

import static org.assertj.core.api.Assertions.assertThat;

class TraceabilityMatrixTest {

    @Test
    void reconstructionTrackingSeparatesImplementationFromVerification() throws Exception {
        String tracking = Files.readString(Path.of("docs/traceability/reconstruction_tracking.csv"));
        Matcher matcher = Pattern.compile(",(INVENTORIED|INVESTIGATION_REQUIRED|PARTIALLY_UNDERSTOOD|IMPLEMENTATION_IN_PROGRESS|IMPLEMENTED|VERIFIED|BLOCKED),")
                .matcher(tracking);
        Set<String> statuses = matcher.results().map(match -> match.group(1)).collect(Collectors.toSet());

        assertThat(tracking.lines()).hasSizeGreaterThan(407);
        assertThat(statuses).contains("INVESTIGATION_REQUIRED", "PARTIALLY_UNDERSTOOD", "IMPLEMENTED", "BLOCKED");
        assertThat(tracking).contains("legacy_runtime_parity").contains("RUNTIME-STARTUP")
                .contains("GROUPINFO-CONFIGURATION").contains("METHOD-933ad4")
                .contains("Target tests passed; original runtime parity not observed");
        JsonNode graph = new ObjectMapper().readTree(Path.of("docs/traceability/reconstruction_dependencies.json").toFile());
        assertThat(graph.get("counts").get("nodes").asInt()).isGreaterThan(407);
        assertThat(graph.get("counts").get("edges").asInt()).isGreaterThan(407);
    }

    @Test
    void completeInventoryCardinalitiesArePreserved() throws Exception {
        JsonNode counts = new ObjectMapper().readTree(Path.of("docs/traceability/evidence_manifest.json").toFile())
                .get("counts");

        assertThat(counts.get("forms").asInt()).isEqualTo(407);
        assertThat(counts.get("methods").asInt()).isEqualTo(24283);
        assertThat(counts.get("physical_tables").asInt()).isEqualTo(123);
        assertThat(counts.get("reports").asInt()).isEqualTo(589);
    }

    @Test
    void v7EvidencePreservesRecoveryBoundariesAndSelectorSlice() throws Exception {
        JsonNode manifest = new ObjectMapper().readTree(Path.of("docs/traceability/evidence_manifest.json").toFile());
        JsonNode observations = manifest.get("v7_observations");
        assertThat(observations.get("beforepost_shared_callee_count").asInt()).isEqualTo(8);
        assertThat(observations.get("beforepost_handler_count").asInt()).isEqualTo(3);
        assertThat(observations.get("beforepost_handlers_with_recovered_pseudocode").asInt()).isZero();
        assertThat(observations.get("empty_group_logical_file_count").asInt()).isEqualTo(34);
        assertThat(observations.get("empty_group_sidecar_count").asInt()).isEqualTo(161);
        assertThat(observations.get("empty_group_nonempty_source_tables").asInt()).isZero();
        JsonNode sources = manifest.get("source_sha256");
        assertThat(sources.has("evidence/group_lifecycle_review.json")).isTrue();
        assertThat(sources.has("evidence/group_settings_validation_review.json")).isTrue();
        assertThat(sources.has("evidence/new_group_emptydatafiles.json")).isTrue();
        assertThat(sources.has("evidence/incremental_group_operation_details.json")).isTrue();

        String methods = Files.readString(Path.of("docs/traceability/methods.csv"));
        assertThat(methods).contains("0x8eddc0").contains("com.egfs.erp.organization.web.BusinessGroupController")
                .contains("filesystem paths, cache/discovery and sort/tree behavior are unverified");
    }

    @Test
    void v8EvidenceKeepsRuntimeBlockedAndCompatibilitySliceBounded() throws Exception {
        JsonNode manifest = new ObjectMapper().readTree(Path.of("docs/traceability/evidence_manifest.json").toFile());
        JsonNode observations = manifest.get("v7_observations");
        assertThat(observations.get("mainform_startup_copy_count").asInt()).isEqualTo(7);
        assertThat(observations.get("mainform_startup_sidecar_count").asInt()).isEqualTo(14);
        assertThat(observations.get("mainform_startup_nonempty_source_tables").asInt()).isZero();
        assertThat(observations.get("mainform_formshow_recovery_status").asText())
                .isEqualTo("pseudocode-recovered-partial-control-flow");
        JsonNode sources = manifest.get("source_sha256");
        assertThat(sources.has("evidence/runtime_vm_feasibility_v8.json")).isTrue();
        assertThat(sources.has("evidence/mainform_startup_inventory_v8.json")).isTrue();
        assertThat(sources.has("evidence/startup_lifecycle_review_v8.json")).isTrue();
        assertThat(sources.has("evidence/incremental_mainform_startup_v8.json")).isTrue();
        assertThat(sources.has("evidence/incremental_startup_login_v8.json")).isTrue();
        assertThat(sources.has("evidence/incremental_startup_login_dependencies_v8.json")).isTrue();

        String methods = Files.readString(Path.of("docs/traceability/methods.csv"));
        assertThat(methods).contains("0x9e8ee4").contains("com.egfs.erp.legacy.group.GroupInfoCompatibilityService")
                .contains("synchronizeFromGroupInfo");
        String forms = Files.readString(Path.of("docs/traceability/forms.csv"));
        assertThat(forms).contains("TMainForm").contains("groupinfo-main-window-synchronization-slice-implemented")
                .contains("truncated FormShow branch");
    }
}
