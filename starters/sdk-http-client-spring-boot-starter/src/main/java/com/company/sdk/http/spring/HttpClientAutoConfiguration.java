package com.company.sdk.http.spring;

import com.company.sdk.http.ApacheHttpClient;
import com.company.sdk.http.HttpClient;
import com.company.sdk.http.HttpClientConfig;
import com.company.sdk.http.HttpInterceptor;
import com.company.sdk.http.JacksonJsonCodec;
import com.company.sdk.http.JsonCodec;
import com.company.sdk.http.LoggingInterceptor;
import java.util.ArrayList;
import java.util.List;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import tools.jackson.databind.ObjectMapper;

/** Wires {@link HttpClient}. Every bean backs off to a user-defined one ({@code @ConditionalOnMissingBean}). */
@AutoConfiguration
@ConditionalOnProperty(prefix = "company.sdk.http-client", name = "enabled", matchIfMissing = true)
@EnableConfigurationProperties(HttpClientProperties.class)
public class HttpClientAutoConfiguration {

    @Bean
    @ConditionalOnMissingBean(JsonCodec.class)
    public JsonCodec sdkHttpJsonCodec(ObjectProvider<ObjectMapper> objectMapper) {
        ObjectMapper mapper = objectMapper.getIfAvailable();
        return mapper != null ? new JacksonJsonCodec(mapper) : new JacksonJsonCodec();
    }

    @Bean
    @ConditionalOnMissingBean(HttpClient.class)
    public HttpClient sdkHttpClient(
            HttpClientProperties p, JsonCodec codec, ObjectProvider<HttpInterceptor> userInterceptors) {
        HttpClientConfig config = new HttpClientConfig(
                p.getConnectTimeout(),
                p.getResponseTimeout(),
                p.getConnectionRequestTimeout(),
                p.getMaxConnections(),
                p.getMaxConnectionsPerRoute(),
                p.getMaxRetries(),
                p.getRetryBackoff());
        List<HttpInterceptor> interceptors = new ArrayList<>();
        if (p.getLogging().isEnabled()) {
            interceptors.add(new LoggingInterceptor(p.getLogging().isRequestBody(), p.getLogging().getMaxBodyLength(), p.getLogging().getMaskFields()));
        }
        userInterceptors.orderedStream().forEach(interceptors::add);
        return new ApacheHttpClient(config, interceptors, codec);
    }
}
