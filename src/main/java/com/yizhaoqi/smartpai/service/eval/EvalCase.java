package com.yizhaoqi.smartpai.service.eval;

import java.util.List;

/**
 * 一条评测用例：问题、期望命中的文档（MD5 或文件名，至少给一种才计算检索指标）、参考答案
 */
public record EvalCase(
        String id,
        String question,
        List<String> expectedFileMd5s,
        List<String> expectedFileNames,
        String referenceAnswer,
        List<EvidenceGroup> requiredEvidenceGroups
) {

    public EvalCase {
        expectedFileMd5s = expectedFileMd5s == null ? List.of() : List.copyOf(expectedFileMd5s);
        expectedFileNames = expectedFileNames == null ? List.of() : List.copyOf(expectedFileNames);
        requiredEvidenceGroups = requiredEvidenceGroups == null ? List.of() : List.copyOf(requiredEvidenceGroups);
    }

    public EvalCase(String id, String question, List<String> expectedFileMd5s,
                    List<String> expectedFileNames, String referenceAnswer) {
        this(id, question, expectedFileMd5s, expectedFileNames, referenceAnswer, List.of());
    }

    /** 同组短语必须在同一个原始小分块中出现。文件有 MD5 时以 MD5 标识。 */
    public record EvidenceGroup(String key, String fileMd5, String fileName, List<String> allPhrases) {
        public EvidenceGroup {
            allPhrases = List.copyOf(allPhrases);
        }
    }

    public boolean hasExpectedDocs() {
        return !expectedFileMd5s.isEmpty() || !expectedFileNames.isEmpty();
    }
}
