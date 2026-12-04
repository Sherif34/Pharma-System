package acceptance;

import com.pharma.accesscontrol.PermissionEnforcementService;
import com.pharma.accesscontrol.Role;
import com.pharma.accesscontrol.RoleAssignmentRepository;
import java.util.List;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class PermissionDecisionUnitTest {
    @Test void TC18_unit_deniesPriceApprovalAtPermissionDecision() {
        RoleAssignmentRepository roles = mock(RoleAssignmentRepository.class);
        when(roles.getUserRoles("S-01")).thenReturn(List.of(new Role("R-01", "STAFF")));
        when(roles.getUserRoles("owner")).thenReturn(List.of(new Role("R-02", "PHARMACY_OWNER")));

        PermissionEnforcementService permissions = new PermissionEnforcementService(roles);
        assertTrue(permissions.hasPermission("owner", "MANAGE_ROLES"));
        assertFalse(permissions.hasPermission("S-01", "PRICE_APPROVE"));
    }
}
