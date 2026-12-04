package acceptance;

import com.pharma.accesscontrol.*;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class ImplementedAccessControlTest {
    private static final String OWNER = "owner";
    private static final String STAFF = "S-01";
    private static final String ROLE = "R-01";
    private final RoleAssignmentRepository repository = mock(RoleAssignmentRepository.class);
    private final PermissionEnforcementService permissions = new PermissionEnforcementService(repository);
    private final AccessControlService service = new AccessControlService(
        permissions, new RoleManagementService(repository));

    private void seedOwner() {
        when(repository.getUserRoles(OWNER)).thenReturn(List.of(new Role("R-OWNER", "PHARMACY_OWNER")));
    }

    private void seedNonOwner() {
        when(repository.getUserRoles(STAFF)).thenReturn(List.of(new Role(ROLE, "STAFF")));
    }

    @Test void RTC11_grantsRoleManagementToPharmacyOwner() {
        seedOwner();

        assertTrue(permissions.hasPermission(OWNER, "MANAGE_ROLES"));
    }

    @Test void RTC12_deniesRoleAssignmentByNonOwner() {
        seedNonOwner();

        assertThrows(SecurityException.class, () -> service.assignRoleToUser(STAFF, "S-02", ROLE));
        verify(repository).getUserRoles(STAFF);
        verifyNoMoreInteractions(repository);
    }

    @Test void RTC13_deniesRoleLookupByNonOwner() {
        seedNonOwner();

        assertThrows(SecurityException.class, () -> service.getRolesForUser(STAFF, "S-02"));
        verify(repository).getUserRoles(STAFF);
        verifyNoMoreInteractions(repository);
    }

    @Test void RTC14_rejectsAssignmentOfUnknownRole() {
        seedOwner();
        when(repository.findUserById(STAFF)).thenReturn(Optional.of(new User(STAFF, "staff-1")));
        when(repository.findRoleById("R-MISSING")).thenReturn(Optional.empty());

        assertThrows(IllegalArgumentException.class, () -> service.assignRoleToUser(OWNER, STAFF, "R-MISSING"));
        verify(repository).findRoleById("R-MISSING");
        verify(repository, never()).save(any());
    }

    @Test void RTC15_savesValidStaffRoleAssignment() {
        seedOwner();
        when(repository.findUserById(STAFF)).thenReturn(Optional.of(new User(STAFF, "staff-1")));
        when(repository.findRoleById(ROLE)).thenReturn(Optional.of(new Role(ROLE, "STAFF")));
        RoleAssignment expected = new RoleAssignment(STAFF, ROLE);
        when(repository.save(expected)).thenReturn(expected);

        assertEquals(expected, service.assignRoleToUser(OWNER, STAFF, ROLE));
        verify(repository).save(expected);
    }

    @Test void RTC16_returnsAssignmentsForSelectedStaff() {
        seedOwner();
        RoleAssignment first = new RoleAssignment(STAFF, ROLE);
        RoleAssignment second = new RoleAssignment("S-02", "R-02");
        when(repository.findByUserId(STAFF)).thenReturn(List.of(first));
        when(repository.findByUserId("S-02")).thenReturn(List.of(second));

        assertEquals(List.of(first), service.getRolesForUser(OWNER, STAFF));
        verify(repository, never()).findByUserId("S-02");
    }

    @Test void RTC17_rejectsRoleAssignmentForUnknownStaff() {
        seedOwner();
        when(repository.findUserById("S-MISSING")).thenReturn(Optional.empty());

        assertThrows(IllegalArgumentException.class, () -> service.assignRoleToUser(OWNER, "S-MISSING", ROLE));
        verify(repository, never()).findRoleById(anyString());
        verify(repository, never()).save(any());
    }

    @Test void RTC18_deniesUnsupportedPermission() {
        seedOwner();

        assertTrue(permissions.hasPermission(OWNER, "MANAGE_ROLES"));
        assertFalse(permissions.hasPermission(OWNER, "EXPORT_ROLES"));
    }
}
