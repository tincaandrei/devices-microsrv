package com.energy.monitoringservice.config;

import org.springframework.amqp.core.Binding;
import org.springframework.amqp.core.BindingBuilder;
import org.springframework.amqp.core.FanoutExchange;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.rabbit.annotation.EnableRabbit;
import org.springframework.amqp.support.converter.Jackson2JsonMessageConverter;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
@EnableRabbit
public class RabbitConfig {

    @Value("${messaging.sync-queue:sync.events.monitoring-service}")
    private String syncQueueName;

    @Value("${messaging.measurements-queue:device.measurements}")
    private String measurementsQueueName;

    @Value("${messaging.overconsumption-queue:overconsumption.notifications}")
    private String overconsumptionQueueName;

    @Value("${messaging.sync-exchange:sync.events}")
    private String syncExchangeName;

    @Bean
    public Queue syncQueue() {
        return new Queue(syncQueueName, true);
    }

    @Bean
    public Queue measurementsQueue() {
        return new Queue(measurementsQueueName, true);
    }

    @Bean
    public Queue overconsumptionQueue() {
        return new Queue(overconsumptionQueueName, true);
    }

    @Bean
    public FanoutExchange syncExchange() {
        return new FanoutExchange(syncExchangeName, true, false);
    }

    @Bean
    public Binding syncBinding() {
        return BindingBuilder.bind(syncQueue()).to(syncExchange());
    }

    @Bean
    public Jackson2JsonMessageConverter jackson2JsonMessageConverter() {
        return new Jackson2JsonMessageConverter();
    }

    public String getMeasurementsQueueName() {
        return measurementsQueueName;
    }

    public String getSyncExchangeName() {
        return syncExchangeName;
    }

    public String getOverconsumptionQueueName() {
        return overconsumptionQueueName;
    }
}
