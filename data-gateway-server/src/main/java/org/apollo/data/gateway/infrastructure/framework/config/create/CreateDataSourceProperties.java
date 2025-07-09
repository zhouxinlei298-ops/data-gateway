package org.apollo.data.gateway.infrastructure.framework.config.create;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

import java.io.Serializable;

/**
 * description:
 *
 * @author zhouxinlei
 * @since 2025-07-09 17:32:23
 */
@Data
@Component
@ConfigurationProperties(prefix = "spring.datasource.migration")
public class CreateDataSourceProperties implements Serializable {

    /**
     * Fully qualified name of the JDBC driver. Auto-detected based on the URL by default.
     */
    private String driverClassName;

    /**
     * JDBC URL of the database.
     */
    private String url;

    /**
     * Login username of the database.
     */
    private String username;

    /**
     * Login password of the database.
     */
    private String password;

}
