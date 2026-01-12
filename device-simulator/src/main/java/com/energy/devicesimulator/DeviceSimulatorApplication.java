package com.energy.devicesimulator;

import com.energy.devicesimulator.config.SimulatorConfig;
import com.energy.devicesimulator.model.MeasurementPayload;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.rabbitmq.client.Channel;
import com.rabbitmq.client.Connection;
import com.rabbitmq.client.ConnectionFactory;
import java.io.IOException;
import java.time.LocalTime;
import java.time.OffsetDateTime;
import java.util.Random;
import java.util.UUID;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class DeviceSimulatorApplication {

    private static final Logger log = LoggerFactory.getLogger(DeviceSimulatorApplication.class);

    public static void main(String[] args) throws Exception {
        SimulatorConfig config = SimulatorConfig.load();
        log.info("Starting device simulator -> {}:{}", config.getHost(), config.getPort());

        ObjectMapper objectMapper = new ObjectMapper().findAndRegisterModules();
        ConnectionFactory factory = new ConnectionFactory();
        factory.setHost(config.getHost());
        factory.setPort(config.getPort());
        factory.setUsername(config.getUsername());
        factory.setPassword(config.getPassword());

        AtomicBoolean running = new AtomicBoolean(true);
        try (Connection connection = factory.newConnection()) {
            String deviceId = requireValidDeviceId(config.getInitialDeviceId());
            SimulationWorker worker = new SimulationWorker(deviceId, connection, config, objectMapper);
            Runtime.getRuntime().addShutdownHook(new Thread(() -> {
                running.set(false);
                worker.stop();
                log.info("Shutting down simulator...");
            }));

            worker.start();
            log.info("Publishing measurements for device {} to queue {}", deviceId, config.getMeasurementsQueue());

            while (running.get()) {
                TimeUnit.SECONDS.sleep(1);
            }

            worker.stop();
        }
    }

    private static String requireValidDeviceId(String deviceId) {
        if (deviceId == null || deviceId.isBlank()) {
            throw new IllegalArgumentException("SIM_DEVICE_ID is required for the simulator");
        }
        try {
            UUID.fromString(deviceId);
            return deviceId;
        } catch (IllegalArgumentException ex) {
            throw new IllegalArgumentException("SIM_DEVICE_ID must be a valid UUID");
        }
    }

    private static double nextMeasurement(Random random) {
        LocalTime now = LocalTime.now();
        double base;
        if (now.getHour() < 6) {
            base = 0.02;
        } else if (now.getHour() < 12) {
            base = 0.05;
        } else if (now.getHour() < 18) {
            base = 0.08;
        } else {
            base = 0.12;
        }
        double noise = (random.nextDouble() - 0.5) * 0.01;
        return Math.max(0.0, base + noise);
    }

    private static void sleepSeconds(int seconds) {
        try {
            TimeUnit.SECONDS.sleep(seconds);
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
        }
    }

    private static class SimulationWorker implements Runnable {

        private final String deviceId;
        private final Connection connection;
        private final SimulatorConfig config;
        private final ObjectMapper objectMapper;
        private final Random random = new Random();
        private final AtomicBoolean running = new AtomicBoolean(true);
        private final Thread workerThread;
        private Channel channel;

        SimulationWorker(String deviceId, Connection connection, SimulatorConfig config, ObjectMapper objectMapper) {
            this.deviceId = deviceId;
            this.connection = connection;
            this.config = config;
            this.objectMapper = objectMapper;
            this.workerThread = new Thread(this, "simulator-" + deviceId);
        }

        void start() {
            workerThread.start();
        }

        void stop() {
            running.set(false);
            workerThread.interrupt();
            closeChannel();
        }

        @Override
        public void run() {
            try {
                channel = connection.createChannel();
                channel.queueDeclare(config.getMeasurementsQueue(), true, false, false, null);
                while (running.get()) {
                    MeasurementPayload payload = MeasurementPayload.builder()
                            .timestamp(OffsetDateTime.now())
                            .deviceId(deviceId)
                            .measurementValue(nextMeasurement(random))
                            .build();
                    byte[] body = objectMapper.writeValueAsBytes(payload);
                    channel.basicPublish(
                            "",
                            config.getMeasurementsQueue(),
                            new com.rabbitmq.client.AMQP.BasicProperties.Builder()
                                    .contentType("application/json")
                                    .deliveryMode(2)
                                    .build(),
                            body);
                    log.info("Sent measurement for device {}: {}", deviceId, payload.getMeasurementValue());
                    sleepSeconds(config.getIntervalSeconds());
                }
            } catch (IOException ex) {
                log.error("Simulator for device {} stopped after RabbitMQ error: {}", deviceId, ex.getMessage());
            } catch (Exception ex) {
                log.error("Simulator for device {} stopped: {}", deviceId, ex.getMessage());
            } finally {
                closeChannel();
            }
        }

        private void closeChannel() {
            if (channel != null && channel.isOpen()) {
                try {
                    channel.close();
                } catch (Exception ignored) {
                }
            }
        }
    }
}
