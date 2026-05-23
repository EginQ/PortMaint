package com.demo.portmaint.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Entity
@Table(name = "maintenance_record")
public class MaintenanceRecord extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "plan_id")
    private MaintenancePlan plan;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "defect_id")
    private Defect defect;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "equip_id", nullable = false)
    private Equipment equipment;

    @Column(name = "record_type", nullable = false, length = 32)
    private String recordType;

    @Column(name = "maintenance_time", nullable = false)
    private LocalDateTime maintenanceTime;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "maintenance_user", nullable = false)
    private UserAccount maintenanceUser;

    @Column(name = "maintenance_desc", columnDefinition = "TEXT")
    private String maintenanceDesc;

    @Column(name = "result", length = 255)
    private String result;

    @Column(name = "create_time")
    private LocalDateTime createTime;
}
