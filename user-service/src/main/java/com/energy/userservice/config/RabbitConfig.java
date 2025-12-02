package com.energy.userservice.config;

import org.springframework.amqp.core.FanoutExchange;
import org.springframework.amqp.rabbit.annotation.EnableRabbit;
import org.springframework.amqp.support.converter.Jackson2JsonMessageConverter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.beans.factory.annotation.Value;

@Configuration
@EnableRabbit
public class RabbitConfig {

    @Value("${messaging.sync-exchange:sync.events}")
    private String syncExchangeName;

    @Bean
    public FanoutExchange syncExchange() {
        return new FanoutExchange(syncExchangeName, true, false);
    }

    @Bean
    public Jackson2JsonMessageConverter jackson2JsonMessageConverter() {
        return new Jackson2JsonMessageConverter();
    }

    public String getSyncExchangeName() {
        return syncExchangeName;
    }
}
