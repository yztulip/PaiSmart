package com.yizhaoqi.smartpai.service.eval;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.Reader;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * 解析 JSONL 数据集，每行一个用例：
 * {"id": "可选", "question": "...", "expectedFileMd5s": ["..."], "expectedFileNames": ["..."], "referenceAnswer": "..."}
 * 空行和以 # 或 // 开头的注释行会被跳过；格式错误时报出行号。
 */
public final class EvalDatasetParser {

    private EvalDatasetParser() {
    }

    public static List<EvalCase> parse(Reader reader, ObjectMapper objectMapper, int maxCases) throws IOException {
        List<EvalCase> cases = new ArrayList<>();
        BufferedReader buffered = reader instanceof BufferedReader br ? br : new BufferedReader(reader);
        String line;
        int lineNo = 0;
        while ((line = buffered.readLine()) != null) {
            lineNo++;
            String trimmed = stripBom(line).trim();
            if (trimmed.isEmpty() || trimmed.startsWith("#") || trimmed.startsWith("//")) {
                continue;
            }
            if (cases.size() >= maxCases) {
                throw new IllegalArgumentException("数据集超过单次评测上限 " + maxCases + " 条");
            }
            cases.add(parseLine(trimmed, lineNo, objectMapper));
        }
        if (cases.isEmpty()) {
            throw new IllegalArgumentException("数据集为空");
        }
        return cases;
    }

    static EvalCase parseLine(String line, int lineNo, ObjectMapper objectMapper) {
        JsonNode node;
        try {
            node = objectMapper.readTree(line);
        } catch (JsonProcessingException e) {
            throw new IllegalArgumentException("第 " + lineNo + " 行不是合法 JSON: " + e.getOriginalMessage());
        }
        if (node == null || !node.isObject()) {
            throw new IllegalArgumentException("第 " + lineNo + " 行必须是 JSON 对象");
        }
        String question = text(node, "question");
        String reference = text(node, "referenceAnswer");
        if (question == null) {
            throw new IllegalArgumentException("第 " + lineNo + " 行缺少 question");
        }
        if (reference == null) {
            throw new IllegalArgumentException("第 " + lineNo + " 行缺少 referenceAnswer");
        }
        String id = text(node, "id");
        return new EvalCase(id == null ? "line-" + lineNo : id, question, strings(node, "expectedFileMd5s"),
                strings(node, "expectedFileNames"), reference, evidenceGroups(node, lineNo));
    }

    private static List<EvalCase.EvidenceGroup> evidenceGroups(JsonNode node, int lineNo) {
        JsonNode value = node.get("requiredEvidenceGroups");
        if (value == null || value.isNull()) {
            return List.of();
        }
        String error = "第 " + lineNo + " 行 requiredEvidenceGroups";
        if (!value.isArray()) {
            throw new IllegalArgumentException(error + " 必须是数组");
        }
        List<EvalCase.EvidenceGroup> groups = new ArrayList<>();
        Set<String> keys = new HashSet<>();
        for (JsonNode group : value) {
            String key = text(group, "key");
            String md5 = text(group, "fileMd5");
            String name = text(group, "fileName");
            JsonNode phrases = group.path("allPhrases");
            if (key == null || !keys.add(key) || (md5 == null && name == null) || !phrases.isArray() || phrases.isEmpty()) {
                throw new IllegalArgumentException(error + " 的每组都需要唯一 key、文件标识和非空 allPhrases");
            }
            List<String> segments = new ArrayList<>();
            for (JsonNode phrase : phrases) {
                if (!phrase.isTextual() || RetrievalMetrics.normalizeEvidence(phrase.asText()).isEmpty()) {
                    throw new IllegalArgumentException(error + " 的 allPhrases 只能包含非空字符串");
                }
                segments.add(phrase.asText());
            }
            groups.add(new EvalCase.EvidenceGroup(key, md5, name, segments));
        }
        return groups;
    }

    private static String text(JsonNode node, String field) {
        JsonNode value = node.get(field);
        if (value == null || value.isNull()) {
            return null;
        }
        String text = value.asText("").trim();
        return text.isEmpty() ? null : text;
    }

    private static List<String> strings(JsonNode node, String field) {
        JsonNode value = node.get(field);
        if (value == null || value.isNull()) {
            return List.of();
        }
        if (value.isTextual()) {
            return value.asText().isBlank() ? List.of() : List.of(value.asText().trim());
        }
        List<String> out = new ArrayList<>();
        for (JsonNode item : value) {
            String text = item.asText("").trim();
            if (!text.isEmpty()) {
                out.add(text);
            }
        }
        return out;
    }

    private static String stripBom(String line) {
        return line.startsWith("\uFEFF") ? line.substring(1) : line;
    }
}
