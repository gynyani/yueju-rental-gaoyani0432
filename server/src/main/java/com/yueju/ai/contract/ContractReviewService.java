/*
 * 姓名：高亚妮 | 学号：24001010432 | 时间：2026-11-25
 * 租赁合同风险审查：条款切分 + 本地规则初筛 + 大模型复核 + 风险评分
 */
package com.yueju.ai.contract;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.yueju.ai.client.LlmClient;
import com.yueju.ai.client.LlmException;
import com.yueju.ai.client.LlmMessage;
import com.yueju.ai.client.LlmResult;
import com.yueju.ai.guard.AiGuard;
import com.yueju.ai.prompt.PromptLibrary;
import com.yueju.ai.rag.KnowledgeRetriever;
import com.yueju.common.BusinessException;
import com.yueju.config.LlmProperties;
import com.yueju.repository.AdminRepository;
import com.yueju.service.AiRunService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Service
public class ContractReviewService {

    private static final Logger log = LoggerFactory.getLogger(ContractReviewService.class);

    private static final List<Rule> RULES = Arrays.asList(
            new Rule("押金.{0,14}(不退|不予退还|概不退还|不返还)", "high", "押金退还",
                    "押金一律不退的表述把全部风险转嫁给承租方，缺少验收与扣减标准。",
                    "改为：退租验收后 7 个工作日内退还押金，仅在承租方人为损坏或欠费时按实际金额扣减，并提供明细。"),
            new Rule("(提前|中途).{0,12}(退租|解约|解除).{0,40}(违约金|押金)", "high", "提前解约",
                    "提前解约责任与房东实际损失不挂钩，容易造成不对等。",
                    "约定违约金上限为一个月租金，并要求房东在重新出租后按实际空置天数计算。"),
            new Rule("(违约金|赔偿).{0,15}(两个月|2个月|200%|两倍|双倍)", "high", "违约金比例",
                    "违约金超过两个月租金，明显高于常见市场水平。",
                    "把违约金调整为一个月租金，并写明双方对等违约情形。"),
            new Rule("(维修|修缮).{0,20}(全部|均由|自行承担).{0,12}(承租|乙方|租客)", "high", "维修责任",
                    "把主体结构与自然损耗的维修责任也转给承租方，不符合常规租赁逻辑。",
                    "区分自然损耗与人为损坏：主体结构、管道老化由出租方负责，人为损坏由承租方负责。"),
            new Rule("(随时|任意|无需通知).{0,12}(进入|入户|带看|检查)", "high", "居住安宁",
                    "房东可随时进入会侵犯承租方居住安宁与隐私。",
                    "改为提前 24 小时书面通知并征得同意，紧急情况除外。"),
            new Rule("(二房东|转租人|受托人).{0,20}(出租|签约)", "high", "转租授权",
                    "二房东签约必须核验原房东授权与权属证明，否则可能无法继续居住。",
                    "要求出示不动产权证、原租赁合同及房东同意转租的书面授权，并作为合同附件。"),
            new Rule("(租金|房租).{0,12}(调整|上涨|涨幅)", "medium", "租金调整",
                    "租金调整机制不清晰，可能在续租时被动接受涨幅。",
                    "写明租期内租金固定，续租涨幅不超过 5%，并约定提前 30 天协商。"),
            new Rule("(物业费|取暖费|采暖费|水电费|燃气费).{0,25}(自理|另计|不包含|由乙方|由承租)", "medium", "费用承担",
                    "费用承担与计价方式不明确，入住后容易产生争议。",
                    "逐项列明水、电、燃气、物业、取暖、网络的计价单位与承担方，并附入住表底数。"),
            new Rule("(转租|分租).{0,20}(不得|禁止|未经|擅自)", "medium", "转租限制",
                    "转租限制过严且没有例外，工作变动时可能无法转手。",
                    "允许在提前 30 天书面申请并审核租客资质后转租，或约定合理的解约替代方案。"),
            new Rule("(定金|订金).{0,20}(不退|没收|不予)", "medium", "定金条款",
                    "定金与订金法律效果不同，没收条款需要明确适用情形。",
                    "写明定金金额、抵扣方式与双方违约时的处理，避免与押金混同。"),
            new Rule("(清洁费|折旧费|损耗费|保洁费)", "medium", "附加费用",
                    "退租时的附加费用缺少标准，容易成为变相扣押金的理由。",
                    "删除无标准的清洁费/折旧费，或约定固定金额并写明仅在实际发生时收取。"),
            new Rule("(租期|租赁期限).{0,8}(未定|待定|另行)", "medium", "租期约定",
                    "租期不明确会影响押金退还、涨租与解约责任。",
                    "写明起租日、到期日与续租方式，租期建议不少于 6 个月。"),
            new Rule("(不可抗力|拆迁|征收)", "low", "特殊情形",
                    "不可抗力与征收条款需要明确通知义务与费用结算。",
                    "约定提前通知期限、剩余租金与押金的结算方式。")
    );

    private final LlmClient llmClient;
    private final LlmProperties llmProperties;
    private final PromptLibrary promptLibrary;
    private final KnowledgeRetriever knowledgeRetriever;
    private final AiGuard aiGuard;
    private final AiRunService aiRunService;
    private final AdminRepository adminRepository;
    private final ObjectMapper objectMapper;

    public ContractReviewService(LlmClient llmClient, LlmProperties llmProperties, PromptLibrary promptLibrary,
                                 KnowledgeRetriever knowledgeRetriever, AiGuard aiGuard,
                                 AiRunService aiRunService, AdminRepository adminRepository, ObjectMapper objectMapper) {
        this.llmClient = llmClient;
        this.llmProperties = llmProperties;
        this.promptLibrary = promptLibrary;
        this.knowledgeRetriever = knowledgeRetriever;
        this.aiGuard = aiGuard;
        this.aiRunService = aiRunService;
        this.adminRepository = adminRepository;
        this.objectMapper = objectMapper;
    }

    public Map<String, Object> review(String rawText, String filename, Long userId) {
        long start = System.currentTimeMillis();
        String text = aiGuard.checkUserInput(rawText, 9000);
        if (text.length() < 80) {
            throw new BusinessException("合同内容太短，至少粘贴 80 个字");
        }
        List<String> clauses = splitClauses(text);
        List<Map<String, Object>> ruleFindings = ruleFindings(clauses);
        Set<String> missing = missingClauses(text);

        PromptLibrary.Prompt prompt = promptLibrary.get("contract-review-v1");
        List<KnowledgeRetriever.Hit> hits = knowledgeRetriever.retrieve(
                "押金 退还 违约金 维修 转租 合同 物业 取暖", 3);
        List<Map<String, Object>> knowledge = new ArrayList<>();
        for (int i = 0; i < hits.size(); i++) {
            KnowledgeRetriever.Hit hit = hits.get(i);
            hit.setCitationId("K" + (i + 1));
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("id", hit.getCitationId());
            item.put("section", hit.getChunk().getSection());
            item.put("excerpt", aiGuard.truncate(hit.getChunk().getContent(), 180));
            knowledge.add(item);
        }

        JsonNode llmJson = null;
        LlmResult llmResult = null;
        boolean fallback = !llmClient.available();
        if (llmClient.available()) {
            try {
                StringBuilder user = new StringBuilder();
                user.append("文件名：").append(filename == null ? "未命名合同" : filename).append("\n\n合同条款：\n");
                for (int i = 0; i < clauses.size(); i++) {
                    user.append("[").append(i + 1).append("] ").append(clauses.get(i)).append("\n");
                }
                user.append("\n本地规则初筛：\n").append(objectMapper.writeValueAsString(ruleFindings)).append("\n");
                user.append("\n可参考的本地知识：\n");
                for (Map<String, Object> item : knowledge) {
                    user.append("[").append(item.get("id")).append("] ").append(item.get("section"))
                            .append("：").append(item.get("excerpt")).append("\n");
                }
                llmResult = llmClient.chat(Arrays.asList(
                        LlmMessage.system(prompt.getContent()),
                        LlmMessage.user(user.toString())), 0.15, 1600);
                llmJson = aiGuard.extractJson(llmResult.getContent());
                fallback = false;
            } catch (Exception ex) {
                log.warn("合同审查大模型失败，使用规则引擎：{}", ex.getMessage());
                fallback = true;
            }
        }

        List<Map<String, Object>> findings = mergeFindings(llmJson, ruleFindings, clauses);
        String summary = llmJson == null ? fallbackSummary(ruleFindings, missing) : textOf(llmJson, "summary",
                fallbackSummary(ruleFindings, missing));
        int score = llmJson == null ? computeScore(findings) : llmJson.path("riskScore").asInt(computeScore(findings));
        score = Math.min(96, Math.max(8, Math.max(score, computeScore(findings))));
        Set<String> missingAll = new LinkedHashSet<>(missing);
        if (llmJson != null) {
            for (JsonNode node : llmJson.path("missingClauses")) {
                if (node.asText().length() > 1) {
                    missingAll.add(node.asText());
                }
            }
        }
        List<String> tips = new ArrayList<>();
        if (llmJson != null) {
            for (JsonNode node : llmJson.path("negotiationTips")) {
                if (node.asText().length() > 2) {
                    tips.add(node.asText());
                }
            }
        }
        if (tips.isEmpty()) {
            tips.add("签约前要求房东出示不动产权证与身份证，二房东必须提供原房东书面授权。");
            tips.add("把押金退还时限、维修责任、提前解约违约金写进补充协议。");
            tips.add("入住当天拍下水、电、燃气表底数与家电状态，双方签字确认。");
            tips.add("所有费用走银行转账并备注用途，避免现金交易。");
        }

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("filename", filename);
        result.put("riskScore", score);
        result.put("riskLevel", score >= 70 ? "high" : score >= 40 ? "medium" : "low");
        result.put("summary", summary);
        result.put("findings", findings);
        result.put("missingClauses", new ArrayList<>(missingAll));
        result.put("negotiationTips", tips);
        result.put("knowledge", knowledge);
        result.put("clauses", clauses);
        Map<String, Object> meta = new LinkedHashMap<>();
        meta.put("model", fallback ? "local-fallback" : llmProperties.getModel());
        meta.put("promptVersion", prompt.getVersion());
        meta.put("fallback", fallback);
        meta.put("latencyMs", System.currentTimeMillis() - start);
        meta.put("tokens", llmResult == null ? 0 : llmResult.getTotalTokens());
        result.put("meta", meta);

        try {
            String json = objectMapper.writeValueAsString(result);
            Long reviewId = adminRepository.insertContractReview(userId, filename, score, findings.size(), summary, json);
            result.put("reviewId", reviewId);
        } catch (Exception ignored) {
        }
        Long runId = aiRunService.save("contract", prompt.getVersion(), text, summary, llmResult,
                fallback ? "fallback" : "success", mapOf("findings", findings.size(), "score", score));
        result.put("runId", runId);
        return result;
    }

    private List<String> splitClauses(String text) {
        String normalized = text.replace("\r", "");
        String[] raw = normalized.split("(?=第[一二三四五六七八九十百]+条)|\\n{2,}");
        List<String> clauses = new ArrayList<>();
        for (String item : raw) {
            String clause = item.trim();
            if (clause.length() < 6) {
                continue;
            }
            clauses.add(aiGuard.truncate(clause, 420));
            if (clauses.size() >= 32) {
                break;
            }
        }
        if (clauses.isEmpty()) {
            clauses.add(aiGuard.truncate(normalized, 900));
        }
        return clauses;
    }

    private List<Map<String, Object>> ruleFindings(List<String> clauses) {
        List<Map<String, Object>> findings = new ArrayList<>();
        for (Rule rule : RULES) {
            for (int i = 0; i < clauses.size(); i++) {
                Matcher matcher = rule.pattern.matcher(clauses.get(i));
                if (matcher.find()) {
                    Map<String, Object> finding = new LinkedHashMap<>();
                    finding.put("clauseIndex", i + 1);
                    finding.put("level", rule.level);
                    finding.put("type", rule.type);
                    finding.put("title", rule.type);
                    finding.put("quote", aiGuard.truncate(clauses.get(i), 70));
                    finding.put("reason", rule.reason);
                    finding.put("suggestion", rule.suggestion);
                    finding.put("source", "rule");
                    findings.add(finding);
                    break;
                }
            }
        }
        return findings;
    }

    private Set<String> missingClauses(String text) {
        Set<String> missing = new LinkedHashSet<>();
        String[][] checks = {
                {"押金", "押金条款"},
                {"维修", "维修责任条款"},
                {"违约", "违约金与解约条款"},
                {"转租", "转租条件"},
                {"物业", "物业费承担"},
                {"取暖", "取暖费承担"},
                {"权属", "房屋权属证明"},
                {"退还", "押金退还时限"}
        };
        for (String[] check : checks) {
            if (!text.contains(check[0])) {
                missing.add(check[1]);
            }
        }
        return missing;
    }

    private List<Map<String, Object>> mergeFindings(JsonNode llmJson, List<Map<String, Object>> ruleFindings,
                                                    List<String> clauses) {
        List<Map<String, Object>> merged = new ArrayList<>();
        Set<String> keys = new LinkedHashSet<>();
        if (llmJson != null) {
            for (JsonNode node : llmJson.path("findings")) {
                String type = node.path("type").asText("其他风险");
                String level = node.path("level").asText("low");
                if (!Arrays.asList("high", "medium", "low").contains(level)) {
                    level = "medium";
                }
                int index = node.path("clauseIndex").asInt(1);
                if (index < 1 || index > clauses.size()) {
                    index = 1;
                }
                Map<String, Object> finding = new LinkedHashMap<>();
                finding.put("clauseIndex", index);
                finding.put("level", level);
                finding.put("type", type);
                finding.put("title", type);
                finding.put("quote", aiGuard.truncate(node.path("quote").asText(clauses.get(index - 1)), 70));
                finding.put("reason", node.path("reason").asText("该条款表述不清晰，建议签约前核实。"));
                finding.put("suggestion", node.path("suggestion").asText("补充书面约定，明确双方责任。"));
                finding.put("source", "llm");
                String key = type + "|" + finding.get("quote");
                if (keys.add(key)) {
                    merged.add(finding);
                }
            }
        }
        for (Map<String, Object> finding : ruleFindings) {
            String quote = String.valueOf(finding.get("quote"));
            String key = finding.get("type") + "|" + (quote.length() > 12 ? quote.substring(0, 12) : quote);
            boolean duplicate = false;
            for (Map<String, Object> existing : merged) {
                if (existing.get("type").equals(finding.get("type"))) {
                    duplicate = true;
                    existing.put("source", "rule+llm");
                    break;
                }
            }
            if (!duplicate && keys.add(key)) {
                merged.add(finding);
            }
        }
        merged.sort((a, b) -> levelWeight((String) b.get("level")) - levelWeight((String) a.get("level")));
        return merged;
    }

    private int levelWeight(String level) {
        return "high".equals(level) ? 3 : "medium".equals(level) ? 2 : 1;
    }

    private int computeScore(List<Map<String, Object>> findings) {
        int high = 0;
        int medium = 0;
        int low = 0;
        for (Map<String, Object> finding : findings) {
            String level = String.valueOf(finding.get("level"));
            if ("high".equals(level)) {
                high++;
            } else if ("medium".equals(level)) {
                medium++;
            } else {
                low++;
            }
        }
        return Math.max(10, Math.min(95, 96 - high * 11 - medium * 5 - low * 2));
    }

    private String fallbackSummary(List<Map<String, Object>> findings, Set<String> missing) {
        int high = 0;
        for (Map<String, Object> finding : findings) {
            if ("high".equals(finding.get("level"))) {
                high++;
            }
        }
        return "共识别 " + findings.size() + " 处风险，其中 " + high + " 处高风险；建议重点处理"
                + (missing.isEmpty() ? "押金退还与维修责任" : String.join("、", new ArrayList<>(missing).subList(0, Math.min(3, missing.size()))))
                + "后再签约。";
    }

    private String textOf(JsonNode node, String field, String defaultValue) {
        String value = node.path(field).asText("");
        return value.isBlank() ? defaultValue : value;
    }

    private Map<String, Object> mapOf(Object... values) {
        Map<String, Object> map = new LinkedHashMap<>();
        for (int i = 0; i + 1 < values.length; i += 2) {
            map.put(String.valueOf(values[i]), values[i + 1]);
        }
        return map;
    }

    private static class Rule {
        private final Pattern pattern;
        private final String level;
        private final String type;
        private final String reason;
        private final String suggestion;

        private Rule(String regex, String level, String type, String reason, String suggestion) {
            this.pattern = Pattern.compile(regex);
            this.level = level;
            this.type = type;
            this.reason = reason;
            this.suggestion = suggestion;
        }
    }
}
