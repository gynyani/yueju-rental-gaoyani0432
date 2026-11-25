/*
 * 姓名：高亚妮 | 学号：24001010432 | 时间：2026-11-25
 * RAG 知识检索：启动时把 Markdown 知识库切片入库，查询时用字符二元组 TF-IDF 召回
 */
package com.yueju.ai.rag;

import com.yueju.model.KnowledgeChunk;
import com.yueju.repository.AdminRepository;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Service;

import javax.annotation.PostConstruct;
import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

@Service
public class KnowledgeRetriever {

    private static final Set<String> STOP = new HashSet<>(Arrays.asList(
            "的", "了", "和", "是", "在", "有", "就", "也", "都", "而", "及", "与", "着", "或", "一个", "可以"));

    private final AdminRepository adminRepository;
    private final List<ChunkVector> vectors = new ArrayList<>();
    private final Map<String, Double> idf = new HashMap<>();

    public KnowledgeRetriever(AdminRepository adminRepository) {
        this.adminRepository = adminRepository;
    }

    @PostConstruct
    public void init() {
        seedIfEmpty();
        List<KnowledgeChunk> chunks = adminRepository.listChunks();
        for (KnowledgeChunk chunk : chunks) {
            ChunkVector vector = new ChunkVector(chunk, termFrequency(chunk.getSection() + " " + chunk.getContent()));
            vectors.add(vector);
            for (String term : vector.tf.keySet()) {
                idf.merge(term, 1.0, Double::sum);
            }
        }
        int total = vectors.size();
        for (Map.Entry<String, Double> entry : idf.entrySet()) {
            double df = entry.getValue();
            entry.setValue(Math.log((total + 1.0) / (df + 1.0)) + 1.0);
        }
    }

    private void seedIfEmpty() {
        if (adminRepository.countChunks() > 0) {
            return;
        }
        try {
            ClassPathResource resource = new ClassPathResource("knowledge/dalian-rental-faq.md");
            StringBuilder all = new StringBuilder();
            try (BufferedReader reader = new BufferedReader(
                    new InputStreamReader(resource.getInputStream(), StandardCharsets.UTF_8))) {
                String line;
                while ((line = reader.readLine()) != null) {
                    all.append(line).append('\n');
                }
            }
            String[] blocks = all.toString().split("\n## ");
            for (String block : blocks) {
                String trimmed = block.trim();
                if (trimmed.isEmpty() || trimmed.startsWith("# ")) {
                    continue;
                }
                String[] lines = trimmed.split("\n", 2);
                String section = lines[0].trim();
                String content = lines.length > 1 ? lines[1].trim() : "";
                if (content.length() < 20) {
                    continue;
                }
                KnowledgeChunk chunk = new KnowledgeChunk();
                chunk.setDocTitle("大连租房本地知识库");
                chunk.setSection(section);
                chunk.setContent(content);
                chunk.setKeywords(keywords(content));
                chunk.setTokenCount(content.length());
                adminRepository.insertChunk(chunk);
            }
        } catch (Exception ignored) {
            // 知识库加载失败时 RAG 返回空结果，不影响主流程
        }
    }

    private String keywords(String content) {
        String[] candidates = {"押金", "违约金", "维修", "中介费", "地铁", "通勤", "海景", "二房东", "转租", "合同", "预算", "物业"};
        StringBuilder builder = new StringBuilder();
        for (String candidate : candidates) {
            if (content.contains(candidate)) {
                builder.append(candidate).append(',');
            }
        }
        return builder.toString();
    }

    public List<Hit> retrieve(String query, int topK) {
        List<Hit> hits = new ArrayList<>();
        if (vectors.isEmpty() || query == null || query.isBlank()) {
            return hits;
        }
        Map<String, Double> queryTf = termFrequency(query);
        Map<String, Double> queryVector = tfidf(queryTf);
        for (ChunkVector chunk : vectors) {
            Map<String, Double> chunkVector = tfidf(chunk.tf);
            double score = cosine(queryVector, chunkVector);
            if (score > 0.02) {
                hits.add(new Hit(chunk.chunk, score));
            }
        }
        hits.sort((a, b) -> Double.compare(b.score, a.score));
        return hits.size() > topK ? hits.subList(0, topK) : hits;
    }

    public long count() {
        return adminRepository.countChunks();
    }

    private Map<String, Double> tfidf(Map<String, Double> tf) {
        Map<String, Double> result = new HashMap<>();
        for (Map.Entry<String, Double> entry : tf.entrySet()) {
            double weight = entry.getValue() * idf.getOrDefault(entry.getKey(), 1.0);
            result.put(entry.getKey(), weight);
        }
        normalize(result);
        return result;
    }

    private void normalize(Map<String, Double> vector) {
        double norm = 0;
        for (double value : vector.values()) {
            norm += value * value;
        }
        norm = Math.sqrt(norm);
        if (norm == 0) {
            return;
        }
        for (Map.Entry<String, Double> entry : vector.entrySet()) {
            entry.setValue(entry.getValue() / norm);
        }
    }

    private double cosine(Map<String, Double> a, Map<String, Double> b) {
        double dot = 0;
        Map<String, Double> small = a.size() < b.size() ? a : b;
        Map<String, Double> large = a.size() < b.size() ? b : a;
        for (Map.Entry<String, Double> entry : small.entrySet()) {
            Double other = large.get(entry.getKey());
            if (other != null) {
                dot += entry.getValue() * other;
            }
        }
        return dot;
    }

    /**
     * 中文无分词器时使用字符二元组 + 英文/数字词，兼顾召回与准确度。
     */
    private Map<String, Double> termFrequency(String text) {
        Map<String, Double> tf = new LinkedHashMap<>();
        if (text == null) {
            return tf;
        }
        String cleaned = text.replaceAll("[\\p{Punct}\\s]+", " ").toLowerCase();
        String[] words = cleaned.split(" ");
        for (String word : words) {
            if (word.isEmpty() || STOP.contains(word)) {
                continue;
            }
            if (word.matches("^[a-z0-9]+$")) {
                tf.merge(word, 1.0, Double::sum);
            } else {
                for (int i = 0; i + 1 < word.length(); i++) {
                    String gram = word.substring(i, i + 2);
                    if (!STOP.contains(gram)) {
                        tf.merge(gram, 1.0, Double::sum);
                    }
                }
            }
        }
        return tf;
    }

    private static class ChunkVector {
        private final KnowledgeChunk chunk;
        private final Map<String, Double> tf;

        private ChunkVector(KnowledgeChunk chunk, Map<String, Double> tf) {
            this.chunk = chunk;
            this.tf = tf;
        }
    }

    public static class Hit {
        private final KnowledgeChunk chunk;
        private final double score;
        private String citationId;

        public Hit(KnowledgeChunk chunk, double score) {
            this.chunk = chunk;
            this.score = score;
        }

        public KnowledgeChunk getChunk() {
            return chunk;
        }

        public double getScore() {
            return score;
        }

        public String getCitationId() {
            return citationId;
        }

        public void setCitationId(String citationId) {
            this.citationId = citationId;
        }
    }
}
