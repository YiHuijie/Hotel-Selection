package edu.polyu.comp5511.hotelselection.agent;

import java.net.SocketTimeoutException;
import java.time.Duration;

import org.springframework.ai.model.openai.autoconfigure.OpenAiChatProperties;
import org.springframework.ai.model.openai.autoconfigure.OpenAiConnectionProperties;
import org.springframework.ai.model.openai.autoconfigure.OpenAIAutoConfigurationUtil;
import org.springframework.ai.openai.api.OpenAiApi;
import org.springframework.ai.retry.autoconfigure.SpringAiRetryAutoConfiguration;
import org.springframework.ai.retry.autoconfigure.SpringAiRetryProperties;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.retry.RetryCallback;
import org.springframework.retry.RetryContext;
import org.springframework.retry.RetryListener;
import org.springframework.retry.support.RetryTemplate;
import org.springframework.web.client.ResponseErrorHandler;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.reactive.function.client.WebClient;

@Configuration(proxyBeanMethods = false)
class ModelHttpConfiguration {
    @Bean
    @ConditionalOnProperty(name = "spring.ai.model.chat", havingValue = "openai", matchIfMissing = true)
    OpenAiApi openAiApi(OpenAiConnectionProperties connection, OpenAiChatProperties chat,
            ObjectProvider<RestClient.Builder> restClients, ObjectProvider<WebClient.Builder> webClients,
            ResponseErrorHandler errorHandler,
            @Value("${hotel.llm.connect-timeout:10s}") Duration connectTimeout,
            @Value("${hotel.llm.read-timeout:60s}") Duration readTimeout) {
        requireTimeout(connectTimeout, "hotel.llm.connect-timeout");
        requireTimeout(readTimeout, "hotel.llm.read-timeout");
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(connectTimeout);
        factory.setReadTimeout(readTimeout);
        RestClient.Builder restClient = restClients.getIfAvailable(RestClient::builder).clone()
                .requestFactory(factory);
        var resolved = OpenAIAutoConfigurationUtil.resolveConnectionProperties(connection, chat, "chat");
        return OpenAiApi.builder()
                .baseUrl(resolved.baseUrl())
                .apiKey(resolved.apiKey())
                .headers(resolved.headers())
                .completionsPath(chat.getCompletionsPath())
                .embeddingsPath("/v1/embeddings")
                .restClientBuilder(restClient)
                .webClientBuilder(webClients.getIfAvailable(WebClient::builder))
                .responseErrorHandler(errorHandler)
                .build();
    }

    @Bean
    RetryTemplate retryTemplate(SpringAiRetryProperties properties) {
        RetryTemplate retry = new SpringAiRetryAutoConfiguration().retryTemplate(properties);
        retry.registerListener(new RetryListener() {
            @Override
            public <T, E extends Throwable> void onError(
                    RetryContext context, RetryCallback<T, E> callback, Throwable error) {
                if (error instanceof RestClientException access
                        && access.contains(SocketTimeoutException.class)) {
                    context.setExhaustedOnly();
                }
            }
        });
        return retry;
    }

    private static void requireTimeout(Duration timeout, String name) {
        if (timeout.isNegative() || timeout.toMillis() == 0 || timeout.toMillis() > Integer.MAX_VALUE) {
            throw new IllegalArgumentException(name + " must be between 1 ms and " + Integer.MAX_VALUE + " ms");
        }
    }
}
