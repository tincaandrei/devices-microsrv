package com.energy.monitoringservice.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.util.UUID;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "devices")
@Getter
@Setter
@NoArgsConstructor
public class DeviceRecord {

    @Id
    private UUID id;

    @Column(nullable = false)
    private String name;

    @Column
    private BigDecimal maximumConsumption;

    @Column
    private BigDecimal powerConsumption;
}
