package dev.jbaby.shadwick.examples;

import org.junit.jupiter.api.Test;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class StudioWorkspaceTest {
    /** Fern & Field's website, half done: tasks 13 and 14 are still open. */
    private static final long WEBSITE = 1;
    private static final long UNPAID_INVOICE = 2;

    private static StudioWorkspace workspace() {
        return new StudioWorkspace(LocalDate.of(2026, 11, 6));
    }

    /** A workspace whose website has every task done. */
    private static StudioWorkspace withACompletedWebsite() {
        StudioWorkspace workspace = workspace();
        workspace.completeTask(WEBSITE, 13, false);
        workspace.completeTask(WEBSITE, 14, false);
        return workspace;
    }

    /** The archive's entries by name, in order. */
    private static Map<String, String> entries(byte[] zip) throws IOException {
        Map<String, String> entries = new LinkedHashMap<>();
        try (var in = new ZipInputStream(new ByteArrayInputStream(zip))) {
            for (ZipEntry entry = in.getNextEntry(); entry != null; entry = in.getNextEntry()) {
                entries.put(entry.getName(), new String(in.readAllBytes(), StandardCharsets.UTF_8));
            }
        }
        return entries;
    }

    private static StudioWorkspace serialized(StudioWorkspace workspace) throws Exception {
        var bytes = new ByteArrayOutputStream();
        try (var out = new ObjectOutputStream(bytes)) {
            out.writeObject(workspace);
        }
        try (var in = new ObjectInputStream(new ByteArrayInputStream(bytes.toByteArray()))) {
            return (StudioWorkspace) in.readObject();
        }
    }

    @Test
    void whenANewWorkspaceIsCreated_thenTheWebsiteIsHalfDone() {
        // when
        StudioWorkspace workspace = workspace();

        // then
        assertThat(workspace.project(WEBSITE).progress()).isEqualTo(50);
    }

    @Test
    void givenOpenTasks_whenTheProjectIsHandedOff_thenItIsRefused() {
        // given
        StudioWorkspace workspace = workspace();

        // when / then
        assertThatThrownBy(() -> workspace.handoff(WEBSITE)).hasMessageContaining("Complete every task");
    }

    @Test
    void givenTwoOpenTasks_whenBothAreCompleted_thenTheProjectIsDone() {
        // given
        StudioWorkspace workspace = workspace();

        // when
        workspace.completeTask(WEBSITE, 13, false);
        workspace.completeTask(WEBSITE, 14, false);

        // then
        assertThat(workspace.project(WEBSITE).progress()).isEqualTo(100);
    }

    @Test
    void givenACompletedProject_whenItIsHandedOff_thenItIsDeliveredAndNoLongerActive() {
        // given
        StudioWorkspace workspace = withACompletedWebsite();

        // when
        workspace.handoff(WEBSITE);

        // then
        assertThat(workspace.project(WEBSITE).status()).isEqualTo("Delivered");
        assertThat(workspace.active()).isEqualTo(2);
    }

    @Test
    void givenADeliveredProject_whenATaskIsReopened_thenItIsRefused() {
        // given
        StudioWorkspace workspace = withACompletedWebsite();
        workspace.handoff(WEBSITE);

        // when / then
        assertThatThrownBy(() -> workspace.completeTask(WEBSITE, 13, true)).hasMessageContaining("no longer open");
    }

    @Test
    void givenADeliveredProject_whenItsHandoffArchiveIsMade_thenItStartsWithTheReadmeAndTheCompletedWork() throws Exception {
        // given
        StudioWorkspace workspace = withACompletedWebsite();
        workspace.handoff(WEBSITE);

        // when
        Map<String, String> entries = entries(workspace.handoffZip(WEBSITE));

        // then
        assertThat(List.copyOf(entries.keySet())).startsWith("README.md", "completed-work.md");
        assertThat(entries.get("README.md")).contains("Fern & Field", "50 estimated hours");
        assertThat(entries.get("completed-work.md")).contains("[x] Review the mobile experience");
    }

    @Test
    void givenAProjectThatIsNotDelivered_whenItsHandoffArchiveIsMade_thenItIsRefused() {
        // given
        StudioWorkspace workspace = workspace();

        // when / then
        assertThatThrownBy(() -> workspace.handoffZip(2)).hasMessageContaining("Prepare");
    }

    @Test
    void givenAnUnpaidInvoice_whenItIsPaid_thenItsAmountMovesFromOutstandingToCollectedToday() {
        // given
        StudioWorkspace workspace = workspace();
        long outstanding = workspace.outstanding();
        long collected = workspace.collected();

        // when
        boolean paid = workspace.pay(UNPAID_INVOICE);

        // then
        assertThat(paid).isTrue();
        assertThat(workspace.outstanding()).isEqualTo(outstanding - 620000);
        assertThat(workspace.collected()).isEqualTo(collected + 620000);
        assertThat(workspace.invoice(UNPAID_INVOICE).paidOn()).isEqualTo(workspace.today);
    }

    @Test
    void givenAPaidInvoice_whenItIsPaidAgain_thenNothingChanges() {
        // given
        StudioWorkspace workspace = workspace();
        workspace.pay(UNPAID_INVOICE);
        long collected = workspace.collected();

        // when
        boolean paid = workspace.pay(UNPAID_INVOICE);

        // then
        assertThat(paid).isFalse();
        assertThat(workspace.collected()).isEqualTo(collected);
    }

    @Test
    void givenATaskCompletedInOneTab_whenAnotherTabCompletesItToo_thenItIsRefused() {
        // given
        StudioWorkspace workspace = workspace();
        workspace.completeTask(WEBSITE, 13, false);

        // when / then
        assertThatThrownBy(() -> workspace.completeTask(WEBSITE, 13, false)).hasMessageContaining("another tab");
    }

    @Test
    void givenAProjectChangedSinceItWasRead_whenTheOldRevisionIsSaved_thenItIsRefusedAndTheNameIsKept() {
        // given
        StudioWorkspace workspace = workspace();
        var read = workspace.project(WEBSITE);
        workspace.completeTask(WEBSITE, 13, false);

        // when / then
        assertThatThrownBy(() -> workspace.saveProject(read.id(), read.revision(), "Changed", read.client(), read.category(),
                read.due(), read.budgetCents())).hasMessageContaining("Refresh");
        assertThat(workspace.project(WEBSITE).name()).isEqualTo(read.name());
    }

    @Test
    void givenAProject_whenATaskIsAddedForAnUnknownOwner_thenItIsRefusedAndTheTasksStayTheSame() {
        // given
        StudioWorkspace workspace = workspace();

        // when / then
        assertThatIllegalArgumentException().isThrownBy(() -> workspace.addTask(WEBSITE, "Task", "Unknown", 4));
        assertThat(workspace.project(WEBSITE).tasks()).hasSize(4);
    }

    @Test
    void givenAWorkspace_whenAProjectWithABlankNameIsSaved_thenItIsRefused() {
        // given
        StudioWorkspace workspace = workspace();

        // when / then
        assertThatIllegalArgumentException().isThrownBy(() -> workspace.saveProject(null, 0, " ", "Client", "Brand",
                workspace.today, 100));
    }

    @Test
    void givenAWorkspace_whenANewProjectIsSaved_thenItsTextIsTrimmedAndItHasNoTasks() {
        // given
        StudioWorkspace workspace = workspace();

        // when
        var project = workspace.saveProject(null, 0, " New identity ", " Client ", " Brand ", workspace.today.plusDays(30), 500000);

        // then
        assertThat(project.name()).isEqualTo("New identity");
        assertThat(project.tasks()).isEmpty();
    }

    @Test
    void givenANewProject_whenATaskIsAddedToIt_thenOnlyItsHoursGrow() {
        // given
        StudioWorkspace workspace = workspace();
        var project = workspace.saveProject(null, 0, "New identity", "Client", "Brand", workspace.today.plusDays(30), 500000);

        // when
        workspace.addTask(project.id(), "Design it", "Nora", 8);

        // then
        assertThat(workspace.project(project.id()).hours()).isEqualTo(8);
        assertThat(workspace.project(WEBSITE).hours()).isEqualTo(50);
    }

    @Test
    void givenAListOfProjectsReadEarlier_whenANewProjectIsSaved_thenOnlyTheNextListHoldsIt() {
        // given
        StudioWorkspace workspace = workspace();
        var earlier = workspace.projects();

        // when
        workspace.saveProject(null, 0, "New identity", "Client", "Brand", workspace.today.plusDays(30), 500000);

        // then
        assertThat(earlier).hasSize(4);
        assertThat(workspace.projects()).hasSize(5);
    }

    @Test
    void givenTheProjects_whenTheirListIsCleared_thenItIsRefused() {
        // given
        var projects = workspace().projects();

        // when / then
        assertThatThrownBy(projects::clear).isInstanceOf(UnsupportedOperationException.class);
    }

    @Test
    void givenAProject_whenItsTaskListIsCleared_thenItIsRefused() {
        // given
        var tasks = workspace().project(WEBSITE).tasks();

        // when / then
        assertThatThrownBy(tasks::clear).isInstanceOf(UnsupportedOperationException.class);
    }

    @Test
    void givenAPaidInvoiceAndACompletedTask_whenTheWorkspaceIsSerialized_thenTheRestoredOneHasTheSameState() throws Exception {
        // given
        StudioWorkspace workspace = workspace();
        workspace.pay(UNPAID_INVOICE);
        workspace.completeTask(WEBSITE, 13, false);

        // when
        StudioWorkspace restored = serialized(workspace);

        // then
        assertThat(restored.generation).isEqualTo(workspace.generation);
        assertThat(restored.project(WEBSITE).progress()).isEqualTo(75);
        assertThat(restored.invoice(UNPAID_INVOICE).paid()).isTrue();
        assertThat(restored.activity()).containsExactlyElementsOf(workspace.activity());
    }
}
