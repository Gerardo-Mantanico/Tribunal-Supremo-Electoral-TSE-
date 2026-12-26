package TSE.empadronamiento.infrastructure.persistence;

import TSE.empadronamiento.core.port.out.SagaRepository;
import TSE.empadronamiento.domain.Cui;
import TSE.empadronamiento.domain.MunicipalityCode;
import TSE.empadronamiento.domain.RegistrationSaga;
import TSE.empadronamiento.domain.RegistrationSaga.Snapshot;
import TSE.empadronamiento.domain.SagaFailure;
import TSE.empadronamiento.domain.SagaState;
import TSE.empadronamiento.domain.SagaStep;
import TSE.empadronamiento.domain.Seat;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.json.JsonMapper;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/** La SAGA se guarda en una fila con su historial de pasos en JSON: siempre se lee y se escribe completa. */
@Repository
public class JdbcSagaRepository implements SagaRepository {
    private static final String FILTER = """
            \swhere (cast(:election as uuid) is null or election_id = :election)
              and (cast(:cui as varchar) is null or citizen_cui = :cui)
              and (cast(:state as varchar) is null or state = :state)""";

    private final JdbcClient jdbc;
    private final JsonMapper json;

    public JdbcSagaRepository(JdbcClient jdbc, JsonMapper json) {
        this.jdbc = jdbc;
        this.json = json;
    }

    @Override
    public void add(RegistrationSaga saga) {
        jdbc.sql("""
                        insert into registration.saga
                            (id, election_id, citizen_cui, state, email, municipality_code, table_id, table_code,
                             center_id, center_code, department_code, failure_code, failure_reason, steps,
                             started_at, updated_at, version)
                        values (:id, :election, :cui, :state, :email, :municipality, :table, :tableCode, :center,
                                :centerCode, :department, :failureCode, :failureReason, cast(:steps as jsonb),
                                :startedAt, :updatedAt, 0)""")
                .params(parameters(saga.snapshot())).update();
    }

    @Override
    @Transactional
    public RegistrationSaga update(RegistrationSaga saga) {
        int updated = jdbc.sql("""
                        update registration.saga set state = :state, email = :email,
                            municipality_code = :municipality, table_id = :table, table_code = :tableCode,
                            center_id = :center, center_code = :centerCode, department_code = :department,
                            failure_code = :failureCode, failure_reason = :failureReason,
                            steps = cast(:steps as jsonb), updated_at = :updatedAt, version = version + 1
                        where id = :id and version = :version""")
                .params(parameters(saga.snapshot())).update();
        if (updated == 0) {
            throw new OptimisticLockingFailureException("Registration saga " + saga.id() + " was modified");
        }
        return findById(saga.id()).orElseThrow();
    }

    @Override
    public Optional<RegistrationSaga> findById(UUID id) {
        return jdbc.sql("select * from registration.saga where id = :id").param("id", id)
                .query((rs, n) -> toSaga(rs)).optional();
    }

    @Override
    public Optional<RegistrationSaga> findActive(UUID electionId, Cui citizen) {
        return jdbc.sql("""
                        select * from registration.saga where election_id = :election and citizen_cui = :cui
                          and state not in ('COMPLETADA', 'COMPENSADA', 'FALLIDA')""")
                .param("election", electionId).param("cui", citizen.value())
                .query((rs, n) -> toSaga(rs)).optional();
    }

    @Override
    public List<RegistrationSaga> search(UUID electionId, Cui citizen, SagaState state, int page, int size) {
        return jdbc.sql("select * from registration.saga" + FILTER
                        + " order by started_at desc, id limit :size offset :offset")
                .params(filters(electionId, citizen, state)).param("size", size).param("offset", (long) page * size)
                .query((rs, n) -> toSaga(rs)).list();
    }

    @Override
    public long count(UUID electionId, Cui citizen, SagaState state) {
        return jdbc.sql("select count(*) from registration.saga" + FILTER)
                .params(filters(electionId, citizen, state)).query(Long.class).single();
    }

    @Override
    public List<UUID> findStalled(Instant updatedBefore, int limit) {
        return jdbc.sql("""
                        select id from registration.saga
                        where state not in ('COMPLETADA', 'COMPENSADA', 'FALLIDA') and updated_at < :before
                        order by updated_at limit :limit""")
                .param("before", Timestamp.from(updatedBefore)).param("limit", limit).query(UUID.class).list();
    }

    private static Map<String, Object> filters(UUID electionId, Cui citizen, SagaState state) {
        Map<String, Object> values = new HashMap<>();
        values.put("election", electionId);
        values.put("cui", citizen == null ? null : citizen.value());
        values.put("state", state == null ? null : state.name());
        return values;
    }

    private Map<String, Object> parameters(Snapshot saga) {
        Seat seat = saga.seat();
        SagaFailure failure = saga.failure();
        Map<String, Object> values = new HashMap<>();
        values.put("id", saga.id());
        values.put("election", saga.electionId());
        values.put("cui", saga.citizen().value());
        values.put("state", saga.state().name());
        values.put("email", saga.email());
        values.put("municipality", saga.municipality() == null ? null : saga.municipality().value());
        values.put("table", seat == null ? null : seat.tableId());
        values.put("tableCode", seat == null ? null : seat.tableCode());
        values.put("center", seat == null ? null : seat.centerId());
        values.put("centerCode", seat == null ? null : seat.centerCode());
        values.put("department", seat == null ? null : seat.departmentCode());
        values.put("failureCode", failure == null ? null : failure.code().name());
        values.put("failureReason", failure == null ? null : failure.reason());
        values.put("steps", json.writeValueAsString(saga.steps()));
        values.put("startedAt", Timestamp.from(saga.startedAt()));
        values.put("updatedAt", Timestamp.from(saga.updatedAt()));
        values.put("version", saga.version());
        return values;
    }

    private RegistrationSaga toSaga(ResultSet rs) throws SQLException {
        String municipality = rs.getString("municipality_code");
        UUID table = rs.getObject("table_id", UUID.class);
        String failureCode = rs.getString("failure_code");
        MunicipalityCode municipalityCode = municipality == null ? null : new MunicipalityCode(municipality);
        return RegistrationSaga.restore(new Snapshot(rs.getObject("id", UUID.class),
                rs.getObject("election_id", UUID.class), new Cui(rs.getString("citizen_cui")),
                SagaState.valueOf(rs.getString("state")), rs.getString("email"), municipalityCode,
                table == null ? null : new Seat(table, rs.getString("table_code"),
                        rs.getObject("center_id", UUID.class), rs.getString("center_code"),
                        rs.getString("department_code"), municipalityCode),
                failureCode == null ? null
                        : new SagaFailure(SagaFailure.Code.valueOf(failureCode), rs.getString("failure_reason")),
                List.of(json.readValue(rs.getString("steps"), SagaStep[].class)),
                rs.getTimestamp("started_at").toInstant(), rs.getTimestamp("updated_at").toInstant(),
                rs.getLong("version")));
    }
}
