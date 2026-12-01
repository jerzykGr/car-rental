package com.carrental.fleet.domain.port.outbound;

import com.carrental.fleet.domain.Branch;
import com.carrental.fleet.domain.CarType;
import com.carrental.fleet.domain.FleetId;
import java.util.List;

/**
 * Branches and car types. Both are data, so a new car type needs no code change.
 */
public interface Catalog {

    /**
     * @throws com.carrental.platform.RuleViolation when the branch is already open
     */
    void openBranch(Branch branch);

    /**
     * @throws com.carrental.platform.RuleViolation when the car type already exists
     */
    void addCarType(CarType carType);

    /**
     * @throws com.carrental.platform.NotFound when the branch does not exist
     */
    Branch branch(String code);

    /**
     * @throws com.carrental.platform.NotFound when the car type does not exist
     */
    CarType carType(String code);

    List<Branch> branches();

    List<CarType> carTypes();

    default FleetId fleet(String branchCode, String carTypeCode) {
        return new FleetId(branch(branchCode).code(), carType(carTypeCode).code());
    }
}
