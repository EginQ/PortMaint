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

import java.time.LocalDate;
import java.time.LocalDateTime;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Entity
@Table(name = "maintenance_plan")
public class MaintenancePlan extends BaseEntity {

    @Column(name = "plan_no", nullable = false, unique = true, length = 64)
    private String planNo;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "equip_id", nullable = false)
    private Equipment equipment;

    @Column(name = "plan_type", nullable = false, length = 32)
    private String planType;

    @Column(name = "title", nullable = false, length = 100)
    private String title;

    @Column(name = "content", columnDefinition = "TEXT")
    private String content;

    @Column(name = "start_time")
    private LocalDate startTime;

    @Column(name = "end_time")
    private LocalDate endTime;

    @Column(name = "plan_status", nullable = false, length = 32)
    private String planStatus;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "creator_id", nullable = false)
    private UserAccount creator;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "review_user_id")
    private UserAccount reviewUser;

    @Column(name = "review_result", length = 32)
    private String reviewResult;

    @Column(name = "review_time")
    private LocalDateTime reviewTime;

    @Column(name = "create_time")
    private LocalDateTime createTime;
}
