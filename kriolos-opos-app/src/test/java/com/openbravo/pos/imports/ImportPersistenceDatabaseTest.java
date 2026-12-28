/*
 * Copyright (C) 2026 KriolOS POS
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program.  If not, see <http://www.gnu.org/licenses/>.
 */
package com.openbravo.pos.imports;

import com.openbravo.pos.data.AbstractLiquibaseDatabaseTest;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.util.ServiceLoader;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

@DisplayName("Import persistence database contract")
public class ImportPersistenceDatabaseTest extends AbstractLiquibaseDatabaseTest {

    @Test
    @DisplayName("Print all registered JDBC drivers and ServiceLoader providers")
    void printAvailableJdbcDrivers() {
        System.out.println("=== DRIVERS REGISTERED WITH DriverManager ===");
        DriverManager.getDrivers().asIterator().forEachRemaining(driver -> {
            System.out.printf("  -> %s (v%d.%d, jdbcCompliant=%b)%n",
                    driver.getClass().getName(),
                    driver.getMajorVersion(),
                    driver.getMinorVersion(),
                    driver.jdbcCompliant());
        });

        System.out.println("=== DRIVERS DISCOVERED VIA ServiceLoader ===");
        ServiceLoader.load(java.sql.Driver.class).forEach(driver -> {
            System.out.printf("  -> %s%n", driver.getClass().getName());
        });
    }

    @Test
    @DisplayName("customer import persists fields on Liquibase-migrated schema")
    void customerImportPersistsFieldsOnLiquibaseSchema() throws Exception {
        DataLogicImport service = new DataLogicImport();
        service.init(session());
        service.execCustomerAddCSVEntry(new CustomerCsvImportEntry(
                "row-2", "27", "new", "CUST-027", "Customer 27"));

        try (PreparedStatement query = session().getConnection().prepareStatement(
                "SELECT ID, ROWNUMBER, CSVERROR, SEARCHKEY, NAME FROM csvimport WHERE ID = ?")) {
            query.setString(1, "row-2");
            try (ResultSet result = query.executeQuery()) {
                assertTrue(result.next());
                assertEquals("row-2", result.getString("ID"));
                assertEquals("27", result.getString("ROWNUMBER"));
                assertEquals("new", result.getString("CSVERROR"));
                assertEquals("CUST-027", result.getString("SEARCHKEY"));
                assertEquals("Customer 27", result.getString("NAME"));
                assertFalse(result.next());
            }
        }
    }
}
