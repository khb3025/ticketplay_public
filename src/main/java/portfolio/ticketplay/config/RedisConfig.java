package portfolio.ticketplay.config;

import io.lettuce.core.ReadFrom;
import io.lettuce.core.resource.DefaultClientResources;
import io.netty.resolver.DefaultAddressResolverGroup;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.redis.connection.RedisNode;
import org.springframework.data.redis.connection.RedisSentinelConfiguration;
import org.springframework.data.redis.connection.lettuce.LettuceClientConfiguration;
import org.springframework.data.redis.connection.lettuce.LettuceConnectionFactory;

import java.util.List;

@Configuration
public class RedisConfig {

    @Value("${spring.data.redis.password}")
    private String password;

    @Value("${spring.data.redis.sentinel.master:mymaster}")
    private String masterName;

    @Value("${spring.data.redis.sentinel.nodes}")
    private List<String> sentinelNodes;

    @Bean
    public LettuceConnectionFactory redisConnectionFactory() {
        // 1. Sentinel 구성 설정
        RedisSentinelConfiguration sentinelConfig = new RedisSentinelConfiguration()
                .master(masterName);

        // Sentinel 노드 주소 등록 (host:port 형식)
        for (String node : sentinelNodes) {
            String[] parts = node.split(":");
            sentinelConfig.addSentinel(new RedisNode(parts[0], Integer.parseInt(parts[1])));
        }

        sentinelConfig.setPassword(password);

        // 2. JVM DNS 리졸버 사용 (OS hosts 파일 반영)
        // Netty 기본 DNS는 hosts 파일을 무시하므로 JVM 리졸버로 교체
        DefaultClientResources clientResources = DefaultClientResources.builder()
                .addressResolverGroup(DefaultAddressResolverGroup.INSTANCE)
                .build();

        // 3. 읽기 전략 설정 (복제본 우선, 장애 시 마스터)
        LettuceClientConfiguration clientConfig = LettuceClientConfiguration.builder()
                .readFrom(ReadFrom.REPLICA_PREFERRED)
                .clientResources(clientResources)
                .build();

        return new LettuceConnectionFactory(sentinelConfig, clientConfig);
    }
}
