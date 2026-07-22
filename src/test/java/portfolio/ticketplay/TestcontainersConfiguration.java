package portfolio.ticketplay;

import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.context.annotation.Bean;
import org.testcontainers.containers.MariaDBContainer;
import org.testcontainers.utility.DockerImageName;

@TestConfiguration(proxyBeanMethods = false)
public class TestcontainersConfiguration {

    @Bean
    @ServiceConnection
    MariaDBContainer<?> mariaDBContainer() {
        MariaDBContainer<?> container = new MariaDBContainer<>(DockerImageName.parse("mariadb:11.4"))
                .withReuse(true)
                .withLabel("reuse.id", "ticketplay-test-mariadb");

        // 컨테이너 정보 출력
        container.start();
        System.out.println("\n========================================");
        System.out.println("MariaDB Testcontainer 접속 정보");
        System.out.println("========================================");
        System.out.println("Host: " + container.getHost());
        System.out.println("Port: " + container.getFirstMappedPort());
        System.out.println("Database: " + container.getDatabaseName());
        System.out.println("Username: " + container.getUsername());
        System.out.println("Password: " + container.getPassword());
        System.out.println("JDBC URL: " + container.getJdbcUrl());
        System.out.println("========================================\n");

        return container;
    }
}
