package com.energy.devicesimulator.config;

import java.io.IOException;
import java.io.InputStream;
import java.util.Optional;
import java.util.Properties;

public class SimulatorConfig {

    private final String initialDeviceId;
    private final String host;
    private final int port;
    private final String username;
    private final String password;
    private final String measurementsQueue;
    private final int intervalSeconds;

    public SimulatorConfig(
            String initialDeviceId,
            String host,
            int port,
            String username,
            String password,
            String measurementsQueue,
            int intervalSeconds
    ) {
        this.initialDeviceId = initialDeviceId;
        this.host = host;
        this.port = port;
        this.username = username;
        this.password = password;
        this.measurementsQueue = measurementsQueue;
        this.intervalSeconds = intervalSeconds;
    }

    public static SimulatorConfig load() {
        Properties props = new Properties();
        try (InputStream in = SimulatorConfig.class.getClassLoader().getResourceAsStream("simulator.properties")) {
            if (in != null) {
                props.load(in);
            }
        } catch (IOException ignored) {
        }
        String deviceId = envOrProp("SIM_DEVICE_ID", props, "simulator.deviceId", "");
        String host = envOrProp("SIM_RABBIT_HOST", props, "simulator.rabbit.host", "localhost");
        int port = Integer.parseInt(envOrProp("SIM_RABBIT_PORT", props, "simulator.rabbit.port", "5672"));
        String user = envOrProp("SIM_RABBIT_USER", props, "simulator.rabbit.user", "ems");
        String pass = envOrProp("SIM_RABBIT_PASSWORD", props, "simulator.rabbit.password", "ems");
        String measurementsQueue = envOrProp("SIM_QUEUE", props, "simulator.queue", "device.measurements");
        int interval = Integer.parseInt(envOrProp("SIM_INTERVAL_SECONDS", props, "simulator.intervalSeconds", "5"));
        return new SimulatorConfig(deviceId, host, port, user, pass, measurementsQueue, interval);
    }

    private static String envOrProp(String envKey, Properties props, String propKey, String defaultValue) {
        return Optional.ofNullable(System.getenv(envKey))
                .orElseGet(() -> props.getProperty(propKey, defaultValue));
    }

    public String getInitialDeviceId() {
        return initialDeviceId;
    }

    public String getHost() {
        return host;
    }

    public int getPort() {
        return port;
    }

    public String getUsername() {
        return username;
    }

    public String getPassword() {
        return password;
    }

    public String getMeasurementsQueue() {
        return measurementsQueue;
    }

    public int getIntervalSeconds() {
        return intervalSeconds;
    }
}
