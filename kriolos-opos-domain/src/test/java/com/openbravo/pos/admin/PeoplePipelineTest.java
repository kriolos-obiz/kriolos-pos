package com.openbravo.pos.admin;

import com.openbravo.data.loader.Session;
import com.openbravo.data.loader.TableDefinition;
import com.openbravo.data.user.SaveProvider;
import com.openbravo.pos.data.AbstractLiquibaseDatabaseTest;
import java.awt.image.BufferedImage;
import java.nio.charset.StandardCharsets;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Integration test suite verifying type-safe CRUD operations for PeopleInfo.
 *
 * @author KriolOS
 */
@DisplayName("People Type-Safe Persistence Pipeline Test Suite")
class PeoplePipelineTest extends AbstractLiquibaseDatabaseTest {

    @Test
    @DisplayName("Should execute type-safe CRUD operations for PeopleInfo via TableDefinition and DefaultSaveProvider")
    void shouldExecuteTypeSafeCrudForPeople() throws Exception {
        Session session = session();
        try {
            DataLogicAdmin dataLogic = new DataLogicAdmin();
            dataLogic.init(session);

            TableDefinition<PeopleInfo> tablePeople = dataLogic.getTablePeople();
            assertNotNull(tablePeople);

            SaveProvider<PeopleInfo> saveProvider = dataLogic.getPeopleSaveProvider();
            assertTrue(saveProvider.canInsert());
            assertTrue(saveProvider.canUpdate());
            assertTrue(saveProvider.canDelete());

            // 1. Insert Role prerequisite and Person
            RoleInfo role = new RoleInfo("role-cashier", "Cashier", "<permissions/>".getBytes(StandardCharsets.UTF_8));
            dataLogic.getTableRoles().getInsertSentence().exec(role);

            BufferedImage testImage = new BufferedImage(8, 8, BufferedImage.TYPE_INT_ARGB);
            PeopleInfo person = new PeopleInfo("user-001", "Alice Admin", "sha1:hash123", "role-cashier", true, "1234567890123456", testImage);
            assertEquals(1, saveProvider.insertData(person));

            // 2. Query TableDefinition (7 columns)
            List<PeopleInfo> list = tablePeople.getListSentence().list();
            assertEquals(1, list.size());
            PeopleInfo loaded = list.get(0);
            assertEquals("user-001", loaded.getId());
            assertEquals("Alice Admin", loaded.getName());
            assertEquals("sha1:hash123", loaded.getAppPassword());
            assertEquals("sha1:hash123", loaded.getPassword());
            assertEquals("role-cashier", loaded.getRole());
            assertTrue(loaded.isVisible());
            assertEquals("1234567890123456", loaded.getCard());
            assertNotNull(loaded.getImage());

            // 2b. Query 2-column SentenceList used for user combo box dropdowns (no column out of bounds)
            List<PeopleInfo> comboList = dataLogic.getPeopleList().list();
            assertEquals(1, comboList.size());
            assertEquals("user-001", comboList.get(0).getId());
            assertEquals("Alice Admin", comboList.get(0).getName());

            // 3. Update
            person.setName("Alice Supervisor");
            person.setAppPassword("sha1:updatedHash");
            person.setCard("6543210987654321");
            person.setVisible(false);
            assertEquals(1, saveProvider.updateData(person));

            List<PeopleInfo> updatedList = tablePeople.getListSentence().list();
            assertEquals(1, updatedList.size());
            PeopleInfo updated = updatedList.get(0);
            assertEquals("Alice Supervisor", updated.getName());
            assertEquals("sha1:updatedHash", updated.getAppPassword());
            assertEquals("6543210987654321", updated.getCard());
            assertFalse(updated.isVisible());

            // 4. Delete
            assertEquals(1, saveProvider.deleteData(person));
            assertTrue(tablePeople.getListSentence().list().isEmpty());
        } finally {
            // Session managed by AbstractLiquibaseDatabaseTest
        }
    }

    @Test
    @DisplayName("Should commit transaction and persist data even when connection autoCommit is disabled")
    void shouldCommitTransactionEvenWhenAutoCommitDisabled() throws Exception {
        Session session = session();
        execSql("INSERT INTO roles (id, name, permissions) VALUES ('role-1', 'Admin', X'')");

        // Simulate driver or Liquibase leaving autoCommit disabled
        session.getConnection().setAutoCommit(false);

        DataLogicAdmin dataLogic = new DataLogicAdmin();
        dataLogic.init(session);

        SaveProvider<PeopleInfo> saveProvider = dataLogic.getPeopleSaveProvider();
        PeopleInfo person = new PeopleInfo("u-tx-1", "Tx User", "hash", "role-1", true, "CARD1", null);

        assertEquals(1, saveProvider.insertData(person));

        // Verify in a separate connection reading the DB that the row was committed
        try (var conn = openConnection();
             var st = conn.createStatement();
             var rs = st.executeQuery("SELECT count(*) FROM people WHERE id = 'u-tx-1'")) {
            assertTrue(rs.next());
            assertEquals(1, rs.getInt(1));
        }
    }
}

