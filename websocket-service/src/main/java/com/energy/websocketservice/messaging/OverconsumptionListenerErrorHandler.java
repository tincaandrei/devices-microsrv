package com.energy.websocketservice.messaging;

import com.rabbitmq.client.Channel;
import java.nio.charset.StandardCharsets;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.rabbit.listener.api.RabbitListenerErrorHandler;
import org.springframework.amqp.rabbit.support.ListenerExecutionFailedException;
import org.springframework.messaging.converter.MessageConversionException;
import org.springframework.stereotype.Component;

@Component
@Slf4j
public class OverconsumptionListenerErrorHandler implements RabbitListenerErrorHandler {

    @Override
    public Object handleError(
            Message amqpMessage,
            Channel channel,
            org.springframework.messaging.Message<?> message,
            ListenerExecutionFailedException exception) throws Exception {
        if (isConversionFailure(exception.getCause())) {
            String payload = extractPayload(amqpMessage);
            log.warn("Failed to convert overconsumption message payload: {}", payload);
        }
        throw exception;
    }

    private boolean isConversionFailure(Throwable cause) {
        if (cause == null) {
            return false;
        }
        if (cause instanceof MessageConversionException) {
            return true;
        }
        return isConversionFailure(cause.getCause());
    }

    private String extractPayload(Message amqpMessage) {
        if (amqpMessage == null || amqpMessage.getBody() == null) {
            return "<empty>";
        }
        String payload = new String(amqpMessage.getBody(), StandardCharsets.UTF_8);
        if (payload.length() > 2000) {
            return payload.substring(0, 2000) + "...";
        }
        return payload;
    }
}
