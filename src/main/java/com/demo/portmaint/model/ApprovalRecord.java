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
@Table(name = "approval_record")
public class ApprovalRecord extends BaseEntity {

    @Column(name = "business_type", nullable = false, length = 32)
    private String businessType;

    @Column(name = "business_id", nullable = false)
    private Long businessId;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "approver_id", nullable = false)
    private UserAccount approver;

    @Column(name = "result", nullable = false, length = 32)
    private String result;

    @Column(name = "comment", length = 255)
    private String comment;

    @Column(name = "approve_time")
    private LocalDateTime approveTime;
}
