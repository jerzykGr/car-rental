package com.carrental.customers.domain.port.inbound;

import com.carrental.platform.CustomerId;
import org.apache.commons.lang3.StringUtils;

public interface RegisterCustomer {

    /**
     * @return the customer id, which is the login name
     * @throws com.carrental.customers.domain.UsernameTaken when another account has the username
     */
    CustomerId register(Command command);

    record Command(String username, String password) {

        public Command {
            if (StringUtils.isAnyBlank(username, password)) {
                throw new IllegalArgumentException("A customer needs a username and a password");
            }
        }

        @Override
        public String toString() {
            return "Command[username=%s]".formatted(username);
        }
    }
}
