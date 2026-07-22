package portfolio.ticketplay;

import com.querydsl.jpa.impl.JPAQueryFactory;
import jakarta.persistence.EntityManager;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.boot.flyway.autoconfigure.FlywayMigrationStrategy;
import org.springframework.context.annotation.Bean;

import java.nio.file.Files;
import java.nio.file.Paths;
import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.util.Base64;

@SpringBootApplication
@EnableScheduling
public class ProjectApplication {

	public static void main(String[] args) throws Exception {
		generateRsaKeysIfAbsent();  // 키 생성 → Spring 컨텍스트 시작 전에 실행
		SpringApplication.run(ProjectApplication.class, args);
    }

	private static void generateRsaKeysIfAbsent() throws Exception {
		String privateKeyPath = "src/main/resources/keys/private_key.pem";
		String publicKeyPath  = "src/main/resources/keys/public_key.pem";

		if (Files.exists(Paths.get(privateKeyPath))) {
			return;
		}

		Files.createDirectories(Paths.get("src/main/resources/keys"));

		KeyPairGenerator keyPairGenerator = KeyPairGenerator.getInstance("RSA");
		keyPairGenerator.initialize(2048);
		KeyPair keyPair = keyPairGenerator.generateKeyPair();

		String privateKey = Base64.getEncoder().encodeToString(keyPair.getPrivate().getEncoded());
		String publicKey  = Base64.getEncoder().encodeToString(keyPair.getPublic().getEncoded());

		Files.writeString(Paths.get(privateKeyPath),
				"-----BEGIN PRIVATE KEY-----\n" + privateKey + "\n-----END PRIVATE KEY-----");
		Files.writeString(Paths.get(publicKeyPath),
				"-----BEGIN PUBLIC KEY-----\n" + publicKey + "\n-----END PUBLIC KEY-----");

		System.out.println("RSA 키 생성 완료! 경로: src/main/resources/keys/");
	}

	@Bean
	public FlywayMigrationStrategy flywayMigrationStrategy() {
		return flyway -> {
			flyway.repair();
			flyway.migrate();
		};
	}

	@Bean
	public JPAQueryFactory jpaQueryFactory(EntityManager em) {
		return new JPAQueryFactory(em);
	}

}
