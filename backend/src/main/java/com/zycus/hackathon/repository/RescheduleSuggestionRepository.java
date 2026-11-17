package com.zycus.hackathon.repository;

import com.zycus.hackathon.domain.RescheduleSuggestion;
import com.zycus.hackathon.domain.enums.SuggestionStatus;
import com.zycus.hackathon.domain.enums.TriggerReason;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;
import java.util.List;

public interface RescheduleSuggestionRepository extends JpaRepository<RescheduleSuggestion, String> {

    List<RescheduleSuggestion> findAllByAppointment_IdOrderByIdAsc(String appointmentId);

    boolean existsByAppointment_IdAndTriggerReasonAndStatus(
            String appointmentId,
            TriggerReason triggerReason,
            SuggestionStatus status);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select s from RescheduleSuggestion s where s.id = :id")
    Optional<RescheduleSuggestion> findByIdForUpdate(@Param("id") String id);
}
