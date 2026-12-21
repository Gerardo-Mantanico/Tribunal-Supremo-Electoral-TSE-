package TSE.GT.electorado.infrastructure.renap;

import TSE.GT.electorado.core.moduleapi.RenapException;
import TSE.GT.electorado.core.moduleapi.TerritoryQueryApi;
import TSE.GT.electorado.core.port.out.TerritoryCatalog;
import TSE.GT.electorado.domain.Department;
import TSE.GT.electorado.domain.Municipality;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClientException;

import java.sql.Timestamp;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Optional;

/**
 * Estrategia híbrida para catálogos (ADR-005): se consulta primero la copia local en el esquema
 * {@code renap}; si no existe o venció su vigencia ({@code renap.catalog.ttl-hours}) se consulta RENAP
 * y se actualiza con upsert por código (sin duplicados). Si RENAP falla y existe copia local, se usa la
 * copia porque los catálogos territoriales cambian muy poco; si no existe copia, el error se propaga.
 */
@Component
public class RenapTerritoryCatalog implements TerritoryCatalog, TerritoryQueryApi {
    private static final Logger log = LoggerFactory.getLogger(RenapTerritoryCatalog.class);
    private final JdbcClient jdbc;
    private final RenapCitizenRegistryAdapter renap;
    private final Clock clock;
    private final Duration ttl;

    public RenapTerritoryCatalog(JdbcClient jdbc, RenapCitizenRegistryAdapter renap, Clock clock,
                                 @Value("${renap.catalog.ttl-hours:24}") long ttlHours) {
        this.jdbc = jdbc;
        this.renap = renap;
        this.clock = clock;
        this.ttl = Duration.ofHours(ttlHours);
    }

    @Override
    public boolean municipalityBelongsToDepartment(String municipalityCode, String departmentCode) {
        return findMunicipality(municipalityCode)
                .map(m -> m.departmentCode().equals(departmentCode))
                .orElse(false);
    }

    @Override
    public Optional<Municipality> findMunicipality(String code) {
        Optional<Cached> local = jdbc.sql("""
                        select code, name, department_code, synced_at from renap.municipality where code = :code""")
                .param("code", code)
                .query((rs, n) -> new Cached(new Municipality(rs.getString("code"), rs.getString("name"),
                        rs.getString("department_code")), rs.getTimestamp("synced_at").toInstant()))
                .optional();
        if (local.isPresent() && local.get().syncedAt().plus(ttl).isAfter(clock.instant())) {
            return local.map(Cached::municipality);
        }
        try {
            Optional<RenapCitizenRegistryAdapter.RemoteMunicipality> remote = renap.fetchMunicipality(code);
            if (remote.isEmpty()) {
                return Optional.empty();
            }
            store(remote.get());
            return remote.map(r -> new Municipality(r.code(), r.name(), r.departmentCode()));
        } catch (RenapException | RestClientException ex) {
            if (local.isPresent()) {
                log.warn("RENAP catalog unavailable, using local copy of municipality {}", code);
                return local.map(Cached::municipality);
            }
            throw ex;
        }
    }

    private void store(RenapCitizenRegistryAdapter.RemoteMunicipality municipality) {
        Timestamp now = Timestamp.from(clock.instant());
        boolean departmentKnown = jdbc.sql("select count(*) from renap.department where code = :code")
                .param("code", municipality.departmentCode()).query(Long.class).single() > 0;
        if (!departmentKnown) {
            RenapCitizenRegistryAdapter.RemoteDepartment department = renap.fetchDepartment(municipality.departmentCode())
                    .orElseThrow(() -> new IllegalStateException("RENAP returned an unknown department "
                            + municipality.departmentCode()));
            jdbc.sql("""
                            insert into renap.department (code, name, synced_at) values (:code, :name, :at)
                            on conflict (code) do update set name = excluded.name, synced_at = excluded.synced_at""")
                    .param("code", department.code()).param("name", department.name()).param("at", now).update();
        }
        jdbc.sql("""
                        insert into renap.municipality (code, name, department_code, synced_at)
                        values (:code, :name, :department, :at)
                        on conflict (code) do update set name = excluded.name,
                            department_code = excluded.department_code, synced_at = excluded.synced_at""")
                .param("code", municipality.code()).param("name", municipality.name())
                .param("department", municipality.departmentCode()).param("at", now).update();
    }

    @Override
    public void upsertAll(List<Department> departments, List<Municipality> municipalities, Instant syncedAt) {
        Timestamp at = Timestamp.from(syncedAt);
        for (Department d : departments) {
            jdbc.sql("""
                            insert into renap.department (code, name, synced_at) values (:code, :name, :at)
                            on conflict (code) do update set name = excluded.name, synced_at = excluded.synced_at""")
                    .param("code", d.code()).param("name", d.name()).param("at", at).update();
        }
        for (Municipality m : municipalities) {
            jdbc.sql("""
                            insert into renap.municipality (code, name, department_code, synced_at)
                            values (:code, :name, :department, :at)
                            on conflict (code) do update set name = excluded.name,
                                department_code = excluded.department_code, synced_at = excluded.synced_at""")
                    .param("code", m.code()).param("name", m.name())
                    .param("department", m.departmentCode()).param("at", at).update();
        }
    }

    @Override
    public List<Department> departments() {
        return jdbc.sql("select code, name from renap.department order by code")
                .query((rs, n) -> new Department(rs.getString("code"), rs.getString("name")))
                .list();
    }

    @Override
    public List<Municipality> municipalities(String departmentCode) {
        return jdbc.sql("""
                        select code, name, department_code from renap.municipality
                        where (cast(:department as varchar) is null or department_code = :department)
                        order by code""")
                .param("department", departmentCode)
                .query((rs, n) -> new Municipality(rs.getString("code"), rs.getString("name"),
                        rs.getString("department_code")))
                .list();
    }

    private record Cached(Municipality municipality, Instant syncedAt) {
    }
}
