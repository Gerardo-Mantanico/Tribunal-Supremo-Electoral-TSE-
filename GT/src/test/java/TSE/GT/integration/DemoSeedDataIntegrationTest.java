package TSE.GT.integration;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import static org.junit.jupiter.api.Assertions.assertEquals;

@Testcontainers
@ActiveProfiles("demo")
@SpringBootTest(properties = "files.storage.type=local")
class DemoSeedDataIntegrationTest {
    private static final String PUBLISHED = "'70000000-0000-0000-0000-000000000001'";

    @Container
    static final PostgreSQLContainer<?> POSTGRES = new PostgreSQLContainer<>("postgres:17");

    @DynamicPropertySource
    static void datasource(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", POSTGRES::getJdbcUrl);
        registry.add("spring.datasource.username", POSTGRES::getUsername);
        registry.add("spring.datasource.password", POSTGRES::getPassword);
    }

    @Autowired JdbcTemplate jdbc;

    @Test
    void demoProfileContainsRequiredMinimumCounts() {
        assertEquals(3, count("SELECT count(*) FROM parties.party WHERE status = 'APROBADO' AND election_id = " + PUBLISHED));
        assertEquals(2, count("SELECT count(*) FROM renap.department"));
        assertEquals(3, count("SELECT count(*) FROM renap.municipality"));
        assertEquals(6, count("SELECT count(*) FROM venues.center WHERE election_id = " + PUBLISHED));
        assertEquals(12, count("SELECT count(*) FROM venues.table_occupancy WHERE election_id = " + PUBLISHED));
        assertEquals(50, count("SELECT sum(occupied) FROM venues.table_occupancy WHERE election_id = " + PUBLISHED));
        assertEquals(1, count("SELECT count(*) FROM elections.election WHERE state = 'PROGRAMADA'"));
        assertEquals(54, count("SELECT count(*) FROM identity.account WHERE role = 'CITIZEN'"));
        assertHasAllReviewStates("parties.party");
        assertHasAllReviewStates("candidacies.candidacy");
    }

    private void assertHasAllReviewStates(String table) {
        for (String status : new String[]{"PENDIENTE", "OBSERVADO", "RECHAZADO"}) {
            assertEquals(1, count("SELECT count(*) FROM " + table + " WHERE status = '" + status + "'"),
                    table + " has one " + status + " request");
        }
    }

    private int count(String sql) {
        return jdbc.queryForObject(sql, Integer.class);
    }
}
