package com.zycus.hackathon.repository;

import com.zycus.hackathon.domain.Appointment;
import com.zycus.hackathon.domain.enums.AppointmentStatus;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface AppointmentRepository extends JpaRepository<Appointment, String> {

    List<Appointment> findAllByStatus(AppointmentStatus status);

    @Query("select a.id from Appointment a where a.provider.id = :providerId and a.status = :status")
    List<String> findIdsByProviderAndStatus(
            @Param("providerId") String providerId,
            @Param("status") AppointmentStatus status);

    Optional<Appointment> findBySlot_Id(String slotId);

    boolean existsBySlot_IdAndIdNot(String slotId, String appointmentId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select a from Appointment a where a.id = :id")
    Optional<Appointment> findByIdForUpdate(@Param("id") String id);
}
