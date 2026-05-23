package com.demo.portmaint.repository;

import com.demo.portmaint.model.Defect;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface DefectRepository extends JpaRepository<Defect, Long> {

    long countByStatusIgnoreCase(String status);

    @Query("select count(d) from Defect d where lower(d.status) <> lower(:status)")
    long countByStatusNot(@Param("status") String status);

    @Query("""
            select count(d) from Defect d
            where lower(coalesce(d.reviewResult, '')) = lower(:reviewResult)
              and lower(d.status) <> lower(:status)
            """)
    long countApprovedOpenDefects(@Param("reviewResult") String reviewResult,
                                  @Param("status") String status);

    @EntityGraph(attributePaths = {"equipment", "inspection", "patrolUser", "reviewUser", "repairUser"})
    List<Defect> findTop10ByOrderByReportTimeDesc();

    @Override
    @EntityGraph(attributePaths = {"equipment", "inspection", "patrolUser", "reviewUser", "repairUser"})
    List<Defect> findAll();

    @Override
    @EntityGraph(attributePaths = {"equipment", "inspection", "patrolUser", "reviewUser", "repairUser"})
    Optional<Defect> findById(Long id);

    @Query("""
            select d from Defect d
            where lower(d.status) <> lower(:status)
            order by d.reportTime desc
            """)
    @EntityGraph(attributePaths = {"equipment", "inspection", "patrolUser", "reviewUser", "repairUser"})
    List<Defect> findOpenDefects(@Param("status") String status);

    @Query("""
            select d from Defect d
            where lower(coalesce(d.reviewResult, '')) = lower(:reviewResult)
              and lower(d.status) <> lower(:status)
            order by d.reportTime desc
            """)
    @EntityGraph(attributePaths = {"equipment", "inspection", "patrolUser", "reviewUser", "repairUser"})
    List<Defect> findApprovedOpenDefects(@Param("reviewResult") String reviewResult,
                                         @Param("status") String status);

    @EntityGraph(attributePaths = {"equipment", "inspection", "patrolUser", "reviewUser", "repairUser"})
    List<Defect> findTop20ByEquipmentIdOrderByReportTimeDesc(Long equipmentId);
}
