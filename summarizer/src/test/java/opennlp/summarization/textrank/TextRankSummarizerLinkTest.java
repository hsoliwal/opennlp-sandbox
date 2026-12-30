/*
 * Licensed to the Apache Software Foundation (ASF) under one or more
 * contributor license agreements. See the NOTICE file distributed with
 * this work for additional information regarding copyright ownership.
 * The ASF licenses this file to You under the Apache License, Version 2.0
 * (the "License"); you may not use this file except in compliance with
 * the License. You may obtain a copy of the License at
 *
 * http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package opennlp.summarization.textrank;

import java.util.List;

import opennlp.summarization.DocProcessor;
import opennlp.summarization.Score;
import opennlp.summarization.Sentence;
import opennlp.tools.stemmer.PorterStemmer;
import opennlp.tools.stemmer.Stemmer;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** Tests projection of ranked graph neighbors using document-position sentence IDs. */
class TextRankSummarizerLinkTest {

  private static final class FixtureProcessor implements DocProcessor {
    @Override
    public List<Sentence> getSentences(String text) {
      throw new UnsupportedOperationException("Explicit fixture sentences");
    }

    @Override
    public String[] getWords(String sent) {
      return sent == null || sent.isBlank() ? new String[0] : sent.trim().split("\\s+");
    }

    @Override
    public Stemmer getStemmer() {
      return new PorterStemmer();
    }
  }

  @Test
  void preservesNonzeroNeighborIdAndOmitsForwardEdge() {
    assertLinks(List.of(new Sentence(0, "quartz", 0, 0),
        new Sentence(1, "kiwi", 0, 1), new Sentence(2, "kiwi", 0, 2)),
        List.of(List.of(), List.of(), List.of(1)));
  }

  @Test
  void keepsIndependentSparseEdgesDistinct() {
    assertLinks(List.of(new Sentence(0, "kiwi", 0, 0), new Sentence(1, "quartz", 0, 1),
        new Sentence(2, "kiwi", 0, 2), new Sentence(3, "quartz", 0, 3)),
        List.of(List.of(), List.of(), List.of(0), List.of(1)));
  }

  private static void assertLinks(List<Sentence> sentences, List<List<Integer>> expected) {
    final TextRankSummarizer summarizer = new TextRankSummarizer(new FixtureProcessor());
    final List<Score> scores = summarizer.rankSentences(sentences, 50);
    final List<List<Integer>> actual = sentences.stream()
        .map(sentence -> sentence.getLinks().stream().map(Sentence::getSentId).toList()).toList();
    assertEquals(sentences.size(), scores.size(), "Ranking must retain every sentence");
    for (Score score : scores) {
      assertEquals(score, sentences.get(score.getSentId()).getPageRankScore());
    }
    assertEquals(expected, actual, "Only earlier referenced sentence IDs are projected");
  }
}
