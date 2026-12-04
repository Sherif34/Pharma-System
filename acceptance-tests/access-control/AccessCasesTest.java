package acceptance;

import com.pharma.accesscontrol.*;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class AccessCasesTest {
    private final RoleAssignmentRepository repo = mock(RoleAssignmentRepository.class);
    private final AccessControlService roles = new AccessControlService(
        new PermissionEnforcementService(repo), new RoleManagementService(repo));

    private void seedAuthorizedOwner() {
        when(repo.getUserRoles("owner")).thenReturn(List.of(new Role("owner-id", "PHARMACY_OWNER")));
    }

    @Test void TC15_assignStaffRole() {
        seedAuthorizedOwner();
        when(repo.findUserById("S-01")).thenReturn(Optional.of(new User("S-01", "staff-1")));
        when(repo.findRoleById("R-01")).thenReturn(Optional.of(new Role("R-01", "STAFF")));
        RoleAssignment expected = new RoleAssignment("S-01", "R-01");
        when(repo.save(expected)).thenReturn(expected);
        assertEquals(expected, roles.assignRoleToUser("owner", "S-01", "R-01"));
        verify(repo).save(expected);
    }

    @Test void TC16_retrieveSelectedStaffRole() {
        seedAuthorizedOwner();
        RoleAssignment first = new RoleAssignment("S-01", "R-01");
        RoleAssignment second = new RoleAssignment("S-02", "R-02");
        when(repo.findByUserId("S-01")).thenReturn(List.of(first));
        when(repo.findByUserId("S-02")).thenReturn(List.of(second));
        assertEquals(List.of(first), roles.getRolesForUser("owner", "S-01"));
        verify(repo).findByUserId("S-01");
    }

    public interface StaffActions {
        void seedStaffWithGrants(String staff, Set<String> actions);
        Set<String> navigation(String staff);
        void seedPendingPriceUpdate(String id);
        boolean requestPriceApproval(String staff, String id);
        String priceUpdateStatus(String id);
    }

    private static final Set<String> GRANTS = Set.of("View Stock", "Record Counts");

    @Test void TC17_showOnlyPermittedNavigation() {
        StaffActions app = TestBinding.require(StaffActions.class, "No role-filtered navigation entry point.");
        app.seedStaffWithGrants("S-01", GRANTS);
        assertEquals(GRANTS, app.navigation("S-01"));
    }

    @Test void TC18_denyDirectPriceApproval() {
        StaffActions app = TestBinding.require(StaffActions.class, "No role-aware price-approval operation linked to a pending update.");
        app.seedStaffWithGrants("S-01", GRANTS);
        app.seedPendingPriceUpdate("PU-104");
        assertFalse(app.requestPriceApproval("S-01", "PU-104"));
        assertEquals("PENDING_APPROVAL", app.priceUpdateStatus("PU-104"));
    }
}
