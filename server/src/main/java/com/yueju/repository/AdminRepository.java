/*
 * 姓名：高亚妮 | 学号：24001010432 | 时间：2026-11-25
 * 后台数据访问：操作日志、AI 审计、知识库分片、趋势统计
 */
package com.yueju.repository;

import com.yueju.common.PageResult;
import com.yueju.model.AiRun;
import com.yueju.model.KnowledgeChunk;
import com.yueju.model.OperationLog;
import com.yueju.util.JdbcKeyUtil;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.jdbc.core.BeanPropertyRowMapper;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.jdbc.support.KeyHolder;
import org.springframework.stereotype.Repository;

import java.sql.PreparedStatement;
import java.sql.Statement;
import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Repository
public class AdminRepository {

    private static final RowMapper<OperationLog> LOG_MAPPER = new BeanPropertyRowMapper<>(OperationLog.class);
    private static final RowMapper<AiRun> AI_RUN_MAPPER = new BeanPropertyRowMapper<>(AiRun.class);
    private static final RowMapper<KnowledgeChunk> CHUNK_MAPPER = new BeanPropertyRowMapper<>(KnowledgeChunk.class);

    private final JdbcTemplate jdbc;
    private final NamedParameterJdbcTemplate namedJdbc;

    public AdminRepository(JdbcTemplate jdbc, NamedParameterJdbcTemplate namedJdbc) {
        this.jdbc = jdbc;
        this.namedJdbc = namedJdbc;
    }

    public void insertLog(OperationLog log) {
        jdbc.update("INSERT INTO operation_log (admin_id,module,action,target_id,detail,client_ip) VALUES (?,?,?,?,?,?)",
                log.getAdminId(), log.getModule(), log.getAction(), log.getTargetId(), log.getDetail(), log.getClientIp());
    }

    public PageResult<OperationLog> pageLogs(String keyword, long pageNum, long pageSize) {
        StringBuilder where = new StringBuilder(" WHERE 1=1 ");
        Map<String, Object> params = new LinkedHashMap<>();
        if (keyword != null && !keyword.isBlank()) {
            where.append(" AND (module LIKE :kw OR action LIKE :kw OR detail LIKE :kw) ");
            params.put("kw", "%" + keyword.trim() + "%");
        }
        Long total = namedJdbc.queryForObject("SELECT COUNT(1) FROM operation_log" + where, params, Long.class);
        params.put("limit", (int) Math.min(pageSize, 100));
        params.put("offset", (int) Math.max(0, (pageNum - 1) * pageSize));
        List<OperationLog> list = namedJdbc.query("SELECT * FROM operation_log" + where
                + " ORDER BY id DESC LIMIT :limit OFFSET :offset", params, LOG_MAPPER);
        return new PageResult<>(total, pageNum, pageSize, list);
    }

    public Long insertAiRun(AiRun run) {
        KeyHolder keyHolder = new GeneratedKeyHolder();
        jdbc.update(connection -> {
            PreparedStatement ps = connection.prepareStatement(
                    "INSERT INTO ai_run (feature,model,prompt_version,input_digest,output_digest,prompt_tokens,"
                            + "completion_tokens,total_tokens,latency_ms,status,trace_json) VALUES (?,?,?,?,?,?,?,?,?,?,?)",
                    Statement.RETURN_GENERATED_KEYS);
            ps.setString(1, run.getFeature());
            ps.setString(2, run.getModel());
            ps.setString(3, run.getPromptVersion());
            ps.setString(4, run.getInputDigest());
            ps.setString(5, run.getOutputDigest());
            ps.setInt(6, run.getPromptTokens() == null ? 0 : run.getPromptTokens());
            ps.setInt(7, run.getCompletionTokens() == null ? 0 : run.getCompletionTokens());
            ps.setInt(8, run.getTotalTokens() == null ? 0 : run.getTotalTokens());
            ps.setInt(9, run.getLatencyMs() == null ? 0 : run.getLatencyMs());
            ps.setString(10, run.getStatus());
            ps.setString(11, run.getTraceJson());
            return ps;
        }, keyHolder);
        return JdbcKeyUtil.id(keyHolder);
    }

    public PageResult<AiRun> pageAiRuns(String keyword, long pageNum, long pageSize) {
        StringBuilder where = new StringBuilder(" WHERE 1=1 ");
        Map<String, Object> params = new LinkedHashMap<>();
        if (keyword != null && !keyword.isBlank()) {
            where.append(" AND (feature LIKE :kw OR model LIKE :kw OR status LIKE :kw) ");
            params.put("kw", "%" + keyword.trim() + "%");
        }
        Long total = namedJdbc.queryForObject("SELECT COUNT(1) FROM ai_run" + where, params, Long.class);
        params.put("limit", (int) Math.min(pageSize, 100));
        params.put("offset", (int) Math.max(0, (pageNum - 1) * pageSize));
        List<AiRun> list = namedJdbc.query("SELECT * FROM ai_run" + where
                + " ORDER BY id DESC LIMIT :limit OFFSET :offset", params, AI_RUN_MAPPER);
        return new PageResult<>(total, pageNum, pageSize, list);
    }

    public List<Map<String, Object>> aiUsage() {
        return jdbc.queryForList("SELECT feature AS name, COUNT(1) AS runs, COALESCE(SUM(total_tokens),0) AS tokens,"
                + " ROUND(AVG(latency_ms)) AS avgLatency FROM ai_run GROUP BY feature ORDER BY runs DESC");
    }

    public void clearKnowledge() {
        jdbc.update("DELETE FROM ai_knowledge_chunk");
    }

    public void insertChunk(KnowledgeChunk chunk) {
        jdbc.update("INSERT INTO ai_knowledge_chunk (doc_title,section,content,keywords,token_count) VALUES (?,?,?,?,?)",
                chunk.getDocTitle(), chunk.getSection(), chunk.getContent(), chunk.getKeywords(), chunk.getTokenCount());
    }

    public List<KnowledgeChunk> listChunks() {
        return jdbc.query("SELECT * FROM ai_knowledge_chunk ORDER BY id ASC", CHUNK_MAPPER);
    }

    public long countChunks() {
        Long value = jdbc.queryForObject("SELECT COUNT(1) FROM ai_knowledge_chunk", Long.class);
        return value == null ? 0 : value;
    }

    public List<Map<String, Object>> orderTrend() {
        return jdbc.queryForList("SELECT CAST(create_time AS DATE) AS day, COUNT(1) AS orders,"
                + " COALESCE(SUM(total_amount),0) AS amount FROM rent_order"
                + " WHERE create_time >= ?"
                + " GROUP BY CAST(create_time AS DATE) ORDER BY day ASC",
                java.sql.Date.valueOf(LocalDate.now().minusDays(13)));
    }

    public List<Map<String, Object>> viewingTrend() {
        return jdbc.queryForList("SELECT CAST(create_time AS DATE) AS day, COUNT(1) AS viewings"
                + " FROM viewing_appointment WHERE create_time >= ?"
                + " GROUP BY CAST(create_time AS DATE) ORDER BY day ASC",
                java.sql.Date.valueOf(LocalDate.now().minusDays(13)));
    }

    public List<Map<String, Object>> orderStatusDistribution() {
        return jdbc.queryForList("SELECT status AS name, COUNT(1) AS value FROM rent_order GROUP BY status ORDER BY status ASC");
    }

    public Long insertContractReview(Long userId, String filename, int riskScore, int findingCount,
                                     String summary, String resultJson) {
        KeyHolder keyHolder = new GeneratedKeyHolder();
        jdbc.update(connection -> {
            PreparedStatement ps = connection.prepareStatement(
                    "INSERT INTO ai_contract_review (user_id,filename,risk_score,finding_count,summary,result_json)"
                            + " VALUES (?,?,?,?,?,?)", Statement.RETURN_GENERATED_KEYS);
            ps.setLong(1, userId == null ? 0 : userId);
            ps.setString(2, filename);
            ps.setInt(3, riskScore);
            ps.setInt(4, findingCount);
            ps.setString(5, summary);
            ps.setString(6, resultJson);
            return ps;
        }, keyHolder);
        return JdbcKeyUtil.id(keyHolder);
    }

    public List<Map<String, Object>> topHouses() {
        return jdbc.queryForList("SELECT h.id, h.title, h.monthly_rent, h.cover_img AS coverImg, h.district,"
                + " COUNT(f.id) AS favorites FROM house h LEFT JOIN favorite f ON f.house_id = h.id"
                + " GROUP BY h.id, h.title, h.monthly_rent, h.cover_img, h.district"
                + " ORDER BY favorites DESC, h.id ASC LIMIT 5");
    }
}
