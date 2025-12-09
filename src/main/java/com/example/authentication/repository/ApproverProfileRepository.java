package com.example.authentication.repository;
import java.util.List;
import java.util.Optional;
import java.math.BigDecimal;
import com.example.authentication.model.ApproverProfile;
import com.example.authentication.model.ApproverProfile.Stage;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ApproverProfileRepository extends JpaRepository<ApproverProfile, Long> {
    Optional<ApproverProfile> findByUserId(Long userId);
    List<ApproverProfile> findByStage(Stage stage);
    List<ApproverProfile> findByStageAndUserId(Stage stage, Long userId);
    List<ApproverProfile> findByStageAndLimitAmountGreaterThan(Stage stage, BigDecimal limitAmount);
    List<ApproverProfile> findByStageAndLimitAmountLessThan(Stage stage, BigDecimal limitAmount);
    List<ApproverProfile> findByStageAndLimitAmountGreaterThanAndLimitAmountLessThan(Stage stage, BigDecimal limitAmount, BigDecimal limitAmount2);
}
