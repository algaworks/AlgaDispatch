package com.algaworks.algadispatch.quote.infrastructure.provider;

import java.net.http.HttpClient;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.support.RestClientAdapter;
import org.springframework.web.service.invoker.HttpServiceProxyFactory;

@Configuration(proxyBeanMethods = false)
@ConditionalOnProperty(
    name = "lab.quote.provider.mode",
    havingValue = "http",
    matchIfMissing = true)
@EnableConfigurationProperties(QuoteProviderIntegrationProperties.class)
public class QuoteProviderApiClientConfig {

  @Bean
  QuoteProviderApiClient quoteProviderApiClient(
      RestClient.Builder builder, QuoteProviderIntegrationProperties properties) {
    var factory =
        new JdkClientHttpRequestFactory(
            HttpClient.newBuilder()
                .version(HttpClient.Version.HTTP_1_1)
                .connectTimeout(properties.timeout())
                .build());
    factory.setReadTimeout(properties.timeout());
    var client =
        builder.clone().baseUrl(properties.url().toString()).requestFactory(factory).build();
    return HttpServiceProxyFactory.builderFor(RestClientAdapter.create(client))
        .build()
        .createClient(QuoteProviderApiClient.class);
  }
}
