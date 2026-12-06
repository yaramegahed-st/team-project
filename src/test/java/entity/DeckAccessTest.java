package entity;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class DeckAccessTest {

    @Test
    void constructor_storesIdsAndRole() {
        AccessRole role = AccessRole.EDITOR;
        DeckAccess access = new DeckAccess(1, 2, role);
        assertEquals(1, access.getDeckId());
        assertEquals(2, access.getUserId());
        assertSame(role, access.getRole());
    }

    @Test
    void constructor_requiresRole() {
        assertThrows(NullPointerException.class, () -> new DeckAccess(1, 2, null));
    }

    @Test
    void changeRole_replacesRole() {
        DeckAccess access = new DeckAccess(1, 2, AccessRole.OWNER);
        AccessRole other = AccessRole.MEMBER;
        access.changeRole(other);
        assertSame(other, access.getRole());
    }

    @Test
    void changeRole_requiresRole() {
        DeckAccess access = new DeckAccess(1, 2, AccessRole.OWNER);
        assertThrows(NullPointerException.class, () -> access.changeRole(null));
    }
}
