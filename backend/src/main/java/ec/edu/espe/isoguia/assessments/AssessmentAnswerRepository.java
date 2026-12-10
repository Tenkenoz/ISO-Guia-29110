package ec.edu.espe.isoguia.assessments;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AssessmentAnswerRepository extends JpaRepository<AssessmentAnswer,Long> {
    List<AssessmentAnswer> findAllByAssessmentIdOrderByItemId(Long assessmentId);
    Optional<AssessmentAnswer> findByAssessmentIdAndItemId(Long assessmentId,Long itemId);
}
