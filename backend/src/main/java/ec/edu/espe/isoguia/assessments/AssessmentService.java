package ec.edu.espe.isoguia.assessments;

import ec.edu.espe.isoguia.auth.model.Rol;
import ec.edu.espe.isoguia.auth.model.Usuario;
import ec.edu.espe.isoguia.auth.repository.UsuarioRepository;
import ec.edu.espe.isoguia.auth.security.AuthenticatedUser;
import ec.edu.espe.isoguia.organizations.Organization;
import ec.edu.espe.isoguia.organizations.OrganizationRepository;
import ec.edu.espe.isoguia.reporting.ReportingDtos;
import ec.edu.espe.isoguia.reporting.ReportingService;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.OffsetDateTime;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class AssessmentService {
    private final JdbcTemplate db;
    private final AssessmentRepository assessments;
    private final AssessmentAnswerRepository answers;
    private final OrganizationRepository organizations;
    private final UsuarioRepository users;
    private final ReportingService reporting;
    public AssessmentService(JdbcTemplate db, AssessmentRepository assessments, AssessmentAnswerRepository answers,
            OrganizationRepository organizations, UsuarioRepository users, ReportingService reporting) {
        this.db=db; this.assessments=assessments; this.answers=answers; this.organizations=organizations; this.users=users;
        this.reporting=reporting;
    }

    private AssessmentController.AssessmentRecord record(ResultSet r, int row) throws SQLException {
        return new AssessmentController.AssessmentRecord(r.getLong("id"),r.getLong("organizacion_id"),r.getString("organizacion"),
                r.getLong("norma_id"),r.getString("codigo"),r.getString("titulo"),r.getLong("evaluador_id"),r.getString("evaluador"),
                r.getObject("iniciada_en",OffsetDateTime.class),
                r.getObject("cerrada_en",OffsetDateTime.class)==null?"EN_PROGRESO":"FINALIZADA",
                r.getObject("cerrada_en",OffsetDateTime.class));
    }
    private static final String SELECT = "SELECT e.id,e.organizacion_id,o.nombre organizacion,e.norma_id,n.codigo,n.titulo,e.evaluador_id,u.nombre evaluador,e.iniciada_en,e.cerrada_en FROM evaluacion e JOIN organizacion o ON o.id=e.organizacion_id JOIN norma n ON n.id=e.norma_id JOIN usuario u ON u.id=e.evaluador_id";
    private boolean admin(AuthenticatedUser u) { return u.getRol()==Rol.ADMINISTRADOR; }
    private void access(long evaluatorId, AuthenticatedUser user) {
        if (!admin(user) && evaluatorId!=user.getId()) throw new ResponseStatusException(HttpStatus.FORBIDDEN,"No puede consultar esta evaluación");
    }
    @Transactional
    public AssessmentController.AssessmentRecord create(long organizationId,long standardId,AuthenticatedUser user) {
        Organization organization=organizations.findByIdAndActiveTrue(organizationId)
                .orElseThrow(()->new ResponseStatusException(HttpStatus.NOT_FOUND,"Organización no encontrada o inactiva"));
        if (db.queryForObject("SELECT COUNT(*) FROM norma WHERE id=? AND activo=TRUE",Integer.class,standardId)==0)
            throw new ResponseStatusException(HttpStatus.NOT_FOUND,"Norma no encontrada");
        if (db.queryForObject("SELECT COUNT(*) FROM item_verificacion i JOIN apartado a ON a.id=i.apartado_id WHERE a.norma_id=? AND a.activo=TRUE AND i.activo=TRUE",Integer.class,standardId)==0)
            throw new ResponseStatusException(HttpStatus.CONFLICT,"La norma no tiene ítems de checklist disponibles");
        Usuario evaluator=users.findById(user.getId()).orElseThrow(()->new ResponseStatusException(HttpStatus.UNAUTHORIZED,"Usuario autenticado no disponible"));
        Assessment assessment=assessments.saveAndFlush(new Assessment(organization,standardId,evaluator));
        Long id=assessment.getId();
        return db.queryForObject(SELECT+" WHERE e.id=?",this::record,id);
    }
    public List<AssessmentController.AssessmentRecord> list(AuthenticatedUser user) {
        String sql=SELECT+(admin(user)?" ORDER BY e.iniciada_en DESC,e.id DESC":" WHERE e.evaluador_id=? ORDER BY e.iniciada_en DESC,e.id DESC");
        return admin(user)?db.query(sql,this::record):db.query(sql,this::record,user.getId());
    }
    public AssessmentController.AssessmentDetail get(long id,AuthenticatedUser user) {
        AssessmentController.AssessmentRecord assessment=find(id); access(assessment.evaluatorId(),user);
        return detail(assessment);
    }
    @Transactional
    public AssessmentController.AssessmentDetail save(long id,long itemId,AssessmentController.AnswerRequest body,AuthenticatedUser user) {
        Assessment a=assessments.findByIdForUpdate(id)
                .orElseThrow(()->new ResponseStatusException(HttpStatus.NOT_FOUND,"Evaluación no encontrada"));
        access(a.getEvaluatorId(),user);
        if(a.isFinalized())
            throw new ResponseStatusException(HttpStatus.CONFLICT,"La evaluación está finalizada y no admite cambios");
        if(db.queryForObject("SELECT COUNT(*) FROM item_verificacion i JOIN apartado p ON p.id=i.apartado_id WHERE i.id=? AND p.norma_id=? AND i.activo=TRUE AND p.activo=TRUE",Integer.class,itemId,a.getStandardId())==0)
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"El ítem no pertenece al checklist de esta evaluación");
        Usuario responsible=users.findById(user.getId()).orElseThrow(()->new ResponseStatusException(HttpStatus.UNAUTHORIZED,"Usuario autenticado no disponible"));
        AssessmentAnswer answer=answers.findByAssessmentIdAndItemId(id,itemId)
                .orElseGet(()->new AssessmentAnswer(a,itemId,body.value(),body.observation(),responsible));
        answer.update(body.value(),body.observation(),responsible);
        answers.saveAndFlush(answer);
        return detail(find(id));
    }
    /**
     * Finaliza la evaluación y congela su resultado global con el cálculo central de métricas.
     * Después, el historial, el tablero y los reportes usan ese resultado aunque cambie el checklist.
     */
    @Transactional
    public AssessmentController.AssessmentRecord finalizeAssessment(long id,AuthenticatedUser user) {
        Assessment a=assessments.findByIdForUpdate(id)
                .orElseThrow(()->new ResponseStatusException(HttpStatus.NOT_FOUND,"Evaluación no encontrada"));
        access(a.getEvaluatorId(),user);
        if(a.isFinalized())
            throw new ResponseStatusException(HttpStatus.CONFLICT,"La evaluación ya está finalizada");
        ReportingDtos.MetricsResponse metrics=reporting.liveMetrics(id,a.getStandardId());
        ReportingDtos.Counts counts=metrics.counts();
        int pending=counts.totalItems()-counts.answeredItems();
        if(counts.totalItems()==0)
            throw new ResponseStatusException(HttpStatus.CONFLICT,"La norma no tiene ítems activos para evaluar");
        if(pending>0)
            throw new ResponseStatusException(HttpStatus.CONFLICT,pending==1
                    ? "Falta 1 ítem por responder antes de finalizar"
                    : "Faltan "+pending+" ítems por responder antes de finalizar");
        db.update("""
                UPDATE evaluacion SET cerrada_en=CURRENT_TIMESTAMP,porcentaje=?,estado=?,total_items=?,cumple=?,
                       parcial=?,no_cumple=?,no_aplica=?,actualizado_en=CURRENT_TIMESTAMP
                WHERE id=? AND cerrada_en IS NULL
                """,metrics.percentage()==null?null:java.math.BigDecimal.valueOf(metrics.percentage())
                        .setScale(2,java.math.RoundingMode.HALF_UP),
                ReportingService.estadoPersistido(metrics.state()),counts.totalItems(),counts.c(),counts.p(),
                counts.nc(),counts.na(),id);
        // Membresía exacta del cierre: permite que el desglose y el informe no cambien si luego
        // se desactiva cualquiera de los ítems que sí integraron este resultado congelado.
        db.update("DELETE FROM evaluacion_item_congelado WHERE evaluacion_id=?",id);
        db.update("""
                INSERT INTO evaluacion_item_congelado(evaluacion_id,item_id)
                SELECT e.id,i.id
                FROM evaluacion e
                JOIN apartado s ON s.norma_id=e.norma_id AND s.activo=TRUE
                JOIN item_verificacion i ON i.apartado_id=s.id AND i.activo=TRUE
                WHERE e.id=?
                """,id);
        return find(id);
    }
    /**
     * Reapertura auditada (REQ-01 RN-08): el administrador o el evaluador propietario reabre una
     * evaluación finalizada indicando el motivo. Antes de limpiar el resultado congelado se copia a
     * {@code evaluacion_reapertura} con quién, cuándo y por qué; al volver a finalizar se congela de nuevo.
     */
    @Transactional
    public AssessmentController.AssessmentRecord reopenAssessment(long id,String reason,AuthenticatedUser user) {
        Assessment a=assessments.findByIdForUpdate(id)
                .orElseThrow(()->new ResponseStatusException(HttpStatus.NOT_FOUND,"Evaluación no encontrada"));
        access(a.getEvaluatorId(),user);
        if(!a.isFinalized())
            throw new ResponseStatusException(HttpStatus.CONFLICT,"La evaluación no está finalizada");
        db.update("""
                INSERT INTO evaluacion_reapertura(evaluacion_id,reabierta_por,motivo,cerrada_en_anterior,porcentaje_anterior,
                       estado_anterior,total_items_anterior,cumple_anterior,parcial_anterior,no_cumple_anterior,no_aplica_anterior)
                SELECT id,?,?,cerrada_en,porcentaje,estado,total_items,cumple,parcial,no_cumple,no_aplica
                FROM evaluacion WHERE id=? AND cerrada_en IS NOT NULL
                """,user.getId(),reason,id);
        db.update("""
                UPDATE evaluacion SET cerrada_en=NULL,porcentaje=NULL,estado=NULL,total_items=NULL,cumple=NULL,
                       parcial=NULL,no_cumple=NULL,no_aplica=NULL,actualizado_en=CURRENT_TIMESTAMP
                WHERE id=?
                """,id);
        return find(id);
    }
    private AssessmentController.AssessmentRecord find(long id) {
        return db.query(SELECT+" WHERE e.id=?",this::record,id).stream().findFirst().orElseThrow(()->new ResponseStatusException(HttpStatus.NOT_FOUND,"Evaluación no encontrada"));
    }
    private AssessmentController.AssessmentDetail detail(AssessmentController.AssessmentRecord a) {
        List<AssessmentController.AnswerRecord> answers=db.query("SELECT r.item_id,r.valor,r.observacion,r.responsable_id,u.nombre responsable,r.fecha_respuesta FROM respuesta r LEFT JOIN usuario u ON u.id=r.responsable_id WHERE r.evaluacion_id=? ORDER BY r.item_id",
                (r,n)->new AssessmentController.AnswerRecord(r.getLong("item_id"),r.getString("valor"),r.getString("observacion"),
                        (Long)r.getObject("responsable_id"),r.getString("responsable"),r.getObject("fecha_respuesta",OffsetDateTime.class)),a.id());
        return new AssessmentController.AssessmentDetail(a,answers);
    }
}
