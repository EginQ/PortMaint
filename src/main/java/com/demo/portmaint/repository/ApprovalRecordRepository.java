package com.demo.portmaint.repository;

import com.demo.portmaint.model.ApprovalRecord;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ApprovalRecordRepository extends JpaRepository<ApprovalRecord, Long> {
}
