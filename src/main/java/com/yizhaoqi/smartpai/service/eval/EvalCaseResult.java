package com.yizhaoqi.smartpai.service.eval;

import java.util.List;

/**
 * 单条用例的评测明细
 */
public record EvalCaseResult(
        String caseId,
        String question,
        String referenceAnswer,
        List<String> expectedFileMd5s,
        List<String> expectedFileNames,
        /* 检索 */
        String retrievalMode,
        List<RetrievedChunk> retrieved,
        Boolean retrievalHit,
        Integer firstRelevantRank,
        Double reciprocalRank,
        Double expectedDocCoverage,
        /* 生成 */
        String answer,
        /* 评委 */
        Integer judgeScore,
        Boolean judgeCorrect,
        String judgeReason,
        String judgeRawOutput,
        /* 结论 */
        EvalDiagnosis diagnosis,
        boolean needsHumanReview,
        String reviewReason,
        String error,
        long latencyMs,
        EvidenceRetrieval evidence
) {

    public EvalCaseResult(String caseId, String question, String referenceAnswer,
                          List<String> expectedFileMd5s, List<String> expectedFileNames,
                          String retrievalMode, List<RetrievedChunk> retrieved, Boolean retrievalHit,
                          Integer firstRelevantRank, Double reciprocalRank, Double expectedDocCoverage,
                          String answer, Integer judgeScore, Boolean judgeCorrect, String judgeReason,
                          String judgeRawOutput, EvalDiagnosis diagnosis, boolean needsHumanReview,
                          String reviewReason, String error, long latencyMs) {
        this(caseId, question, referenceAnswer, expectedFileMd5s, expectedFileNames, retrievalMode, retrieved,
                retrievalHit, firstRelevantRank, reciprocalRank, expectedDocCoverage, answer, judgeScore, judgeCorrect,
                judgeReason, judgeRawOutput, diagnosis, needsHumanReview, reviewReason, error, latencyMs, null);
    }

    public record EvidenceRetrieval(boolean hit, boolean complete, int requiredGroups, Integer firstRelevantRank,
                                    List<EvidenceMatch> matches) {
    }

    public record EvidenceMatch(String key, int rank, String fileMd5, Integer chunkId, Integer pageNumber) {
    }

    public record RetrievedChunk(int rank, String fileMd5, String fileName, Integer chunkId, Double score, boolean relevant) {
    }

    public boolean judged() {
        return judgeScore != null && judgeCorrect != null;
    }
}
