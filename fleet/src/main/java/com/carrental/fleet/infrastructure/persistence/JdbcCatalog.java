package com.carrental.fleet.infrastructure.persistence;

import com.carrental.fleet.domain.Branch;
import com.carrental.fleet.domain.CarType;
import com.carrental.fleet.domain.port.outbound.Catalog;
import com.carrental.platform.NotFound;
import com.carrental.platform.RuleViolation;
import java.time.ZoneId;
import java.util.List;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Component;

@Component
public class JdbcCatalog implements Catalog {

    private static final RowMapper<Branch> BRANCH =
            (rs, row) -> new Branch(rs.getString("code"), rs.getString("name"), ZoneId.of(rs.getString("zone_id")));

    private final JdbcClient jdbc;

    public JdbcCatalog(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public void openBranch(Branch branch) {
        try {
            jdbc.sql("insert into branch (code, name, zone_id) values (:code, :name, :zone)")
                    .param("code", branch.code())
                    .param("name", branch.name())
                    .param("zone", branch.zone().getId())
                    .update();
        } catch (DuplicateKeyException exists) {
            throw new RuleViolation("Branch %s is already open".formatted(branch.code()));
        }
    }

    @Override
    public void addCarType(CarType carType) {
        try {
            jdbc.sql("insert into car_type (code, name) values (:code, :name)")
                    .param("code", carType.code())
                    .param("name", carType.name())
                    .update();
        } catch (DuplicateKeyException exists) {
            throw new RuleViolation("Car type %s already exists".formatted(carType.code()));
        }
    }

    @Override
    public Branch branch(String code) {
        return jdbc.sql("select code, name, zone_id from branch where code = :code")
                .param("code", code)
                .query(BRANCH)
                .optional()
                .orElseThrow(() -> new NotFound("Branch %s does not exist".formatted(code)));
    }

    @Override
    public CarType carType(String code) {
        return jdbc.sql("select code, name from car_type where code = :code")
                .param("code", code)
                .query(CarType.class)
                .optional()
                .orElseThrow(() -> new NotFound("Car type %s does not exist".formatted(code)));
    }

    @Override
    public List<Branch> branches() {
        return jdbc.sql("select code, name, zone_id from branch order by code")
                .query(BRANCH)
                .list();
    }

    @Override
    public List<CarType> carTypes() {
        return jdbc.sql("select code, name from car_type order by code").query(CarType.class).list();
    }
}
