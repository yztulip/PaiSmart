package com.yizhaoqi.smartpai.service.eval;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.yizhaoqi.smartpai.entity.SearchResult;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class EvidenceRetrievalTest {
    @Test
    void checksSmallChunksBeforeExpansionAndRequiresEveryGroup() {
        EvalCase evalCase = EvalDatasetParser.parseLine("""
                {"question":"q","referenceAnswer":"a","expectedFileNames":["a.pdf","b.pdf"],
                 "requiredEvidenceGroups":[
                  {"key":"price","fileMd5":"a","allPhrases":["价格测算","配置标准"]},
                  {"key":"publicity","fileName":"b.pdf","allPhrases":["5个工作日"]}]}
                """, 1, new ObjectMapper());
        SearchResult wrongParagraph = new SearchResult("a", 1, "验收说明", 0.9, "a.pdf")
                .withParentContext("价格测算与配置标准", "a#1-3");
        SearchResult publicity = new SearchResult("b", 6, "５ 个 工作日", 0.7, "B.PDF");
        SearchResult pricing = new SearchResult("a", 4, "价格 测算依据包括配置标准", 0.6, "a.pdf");

        assertEquals(1, RetrievalMetrics.firstRelevantRank(List.of(wrongParagraph), evalCase, 5));
        assertFalse(RetrievalMetrics.evidenceRetrieval(List.of(wrongParagraph), evalCase, 5).hit());

        List<SearchResult> ranked = List.of(wrongParagraph, publicity, pricing);
        var partial = RetrievalMetrics.evidenceRetrieval(ranked, evalCase, 2);
        assertTrue(partial.hit());
        assertFalse(partial.complete());
        assertEquals(2, partial.firstRelevantRank());
        assertEquals(1, partial.matches().size());

        var complete = RetrievalMetrics.evidenceRetrieval(ranked, evalCase, 3);
        assertTrue(complete.complete());
        assertEquals(2, complete.matches().size());
        assertEquals(4, complete.matches().get(0).chunkId());
    }

    @Test
    void legacyCasesStayUnlabeledAndRejectEmptyEvidenceStrings() {
        ObjectMapper mapper = new ObjectMapper();
        EvalCase legacy = EvalDatasetParser.parseLine("""
                {"question":"q","referenceAnswer":"a","expectedFileNames":["a.pdf"]}
                """, 1, mapper);
        assertNull(RetrievalMetrics.evidenceRetrieval(List.of(), legacy, 5));
        assertThrows(IllegalArgumentException.class, () -> EvalDatasetParser.parseLine("""
                {"question":"q","referenceAnswer":"a",
                 "requiredEvidenceGroups":[{"key":"g","fileMd5":"a","allPhrases":["　"]}]}
                """, 2, mapper));
    }
}
