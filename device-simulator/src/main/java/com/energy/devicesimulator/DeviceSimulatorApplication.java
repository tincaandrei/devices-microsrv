package com.energy.devicesimulator;

import com.energy.devicesimulator.config.SimulatorConfig;
import com.energy.devicesimulator.model.MeasurementPayload;
import com.energy.devicesimulator.model.SyncEventPayload;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.rabbitmq.client.BuiltinExchangeType;
import com.rabbitmq.client.Channel;
import com.rabbitmq.client.Connection;
import com.rabbitmq.client.ConnectionFactory;
import com.rabbitmq.client.DeliverCallback;
import com.rabbitmq.client.MessageProperties;
import java.io.IOException;
import java.time.LocalTime;
import java.time.OffsetDateTime;
import java.util.Map;
import java.util.Random;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class DeviceSimulatorApplication {

    private static final Logger log = LoggerFactory.getLogger(DeviceSimulatorApplication.class);
    private static final String EVENT_DEVICE_ASSIGNED = "DEVICE_ASSIGNED";
    private static final String EVENT_DEVICE_UNASSIGNED = "DEVICE_UNASSIGNED";

    public static void main(String[] args) throws Exception {
        SimulatorConfig config = SimulatorConfig.load();
        log.info("Starting device simulator listener -> {}:{}", config.getHost(), config.getPort());

        ObjectMapper objectMapper = new ObjectMapper().findAndRegisterModules();
        ConnectionFactory factory = new ConnectionFactory();
        factory.setHost(config.getHost());
        factory.setPort(config.getPort());
        factory.setUsername(config.getUsername());
        factory.setPassword(config.getPassword());

        AtomicBoolean running = new AtomicBoolean(true);
        try (Connection connection = factory.newConnection();
             Channel syncChannel = connection.createChannel()) {

            SimulationManager simulationManager = new SimulationManager(connection, config, objectMapper);
            Runtime.getRuntime().addShutdownHook(new Thread(() -> {
                running.set(false);
                simulationManager.stopAll();
                log.info("Shutting down simulator...");
            }));

            syncChannel.exchangeDeclare(config.getSyncExchange(), BuiltinExchangeType.FANOUT, true);
            syncChannel.queueDeclare(config.getSyncQueue(), true, false, false, null);
            syncChannel.queueBind(config.getSyncQueue(), config.getSyncExchange(), "");

            startInitialSimulation(config, simulationManager);

            DeliverCallback deliverCallback = (consumerTag, message) -> handleSyncMessage(objectMapper, simulationManager, message.getBody());
            syncChannel.basicConsume(config.getSyncQueue(), true, deliverCallback, consumerTag -> { });

            log.info("Listening for sync events on exchange={} queue={}", config.getSyncExchange(), config.getSyncQueue());
            while (running.get()) {
                TimeUnit.SECONDS.sleep(1);
            }
        }
    }

    private static void startInitialSimulation(SimulatorConfig config, SimulationManager simulationManager) {
        if (hasDeviceId(config.getInitialDeviceId())) {
            simulationManager.startSimulationIfAbsent(config.getInitialDeviceId());
        }
    }

    private static void handleSyncMessage(ObjectMapper mapper, SimulationManager simulationManager, byte[] body) {
        try {
            SyncEventPayload payload = mapper.readValue(body, SyncEventPayload.class);
            if (payload == null || payload.getEventType() == null) {
                return;
            }
            String eventType = payload.getEventType().toUpperCase();
            if (EVENT_DEVICE_ASSIGNED.equals(eventType)) {
                simulationManager.startSimulationIfAbsent(payload.getDeviceId());
            } else if (EVENT_DEVICE_UNASSIGNED.equals(eventType)) {
                simulationManager.stopSimulation(payload.getDeviceId());
            }
        } catch (Exception ex) {
            log.warn("Failed to process sync event: {}", ex.getMessage());
        }
    }

    private static boolean hasDeviceId(String deviceId) {
        if (deviceId == null || deviceId.isBlank()) {
            return false;
        }
        try {
            UUID.fromString(deviceId);
            return true;
        } catch (IllegalArgumentException ex) {
            log.warn("Ignoring invalid device id: {}", deviceId);
            return false;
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

    private static class SimulationManager {

        private final Map<String, SimulationWorker> activeSimulations = new ConcurrentHashMap<>();
        private final Connection connection;
        private final SimulatorConfig config;
        private final ObjectMapper objectMapper;

        SimulationManager(Connection connection, SimulatorConfig config, ObjectMapper objectMapper) {
            this.connection = connection;
            this.config = config;
            this.objectMapper = objectMapper;
        }

        void startSimulationIfAbsent(String deviceId) {
            if (!hasDeviceId(deviceId)) {
                return;
            }
            activeSimulations.computeIfAbsent(deviceId, id -> {
                SimulationWorker worker = new SimulationWorker(id, connection, config, objectMapper);
                worker.start();
                log.info("Started measurement simulator for device {}", id);
                return worker;
            });
        }

        void stopSimulation(String deviceId) {
            if (deviceId == null || deviceId.isBlank()) {
                return;
            }
            SimulationWorker worker = activeSimulations.remove(deviceId);
            if (worker != null) {
                worker.stop();
                log.info("Stopped measurement simulator for device {}", deviceId);
            }
        }

        void stopAll() {
            activeSimulations.values().forEach(SimulationWorker::stop);
            activeSimulations.clear();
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
