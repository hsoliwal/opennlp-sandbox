// SPDX-License-Identifier: Apache-2.0
package opennlp.summarization.textrank;

import java.util.ArrayList;
import java.util.Hashtable;
import java.util.List;

import opennlp.summarization.DocProcessor;
import opennlp.summarization.Score;
import opennlp.summarization.Sentence;
import opennlp.summarization.preprocess.StopWords;
import opennlp.tools.stemmer.PorterStemmer;
import opennlp.tools.stemmer.Stemmer;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Sequential invocation isolation and finite boundary behavior of the Apache donor. */
class TextRankInvocationContractTest {

  private static final List<String> CONNECTED = List.of("alpha beta", "alpha gamma");
  private static final List<String> SHORTER = List.of("quartz");

  @Test
  void nullBlankAndTokenlessSimilarityIsFiniteZero() {
    TextRank ranker = newRanker();
    Hashtable<String, Double> weights = new Hashtable<>();

    assertEquals(0.0, ranker.getWeightedSimilarity(null, null, weights));
    assertEquals(0.0, ranker.getWeightedSimilarity("", "", weights));
    assertEquals(0.0, ranker.getWeightedSimilarity(" ", "\t", weights));
    assertEquals(0.0, ranker.getWeightedSimilarity("!", "?", weights));
    assertEquals(0.0, ranker.getWeightedSimilarity("alpha", null, weights));
    assertEquals(0.0, ranker.getWeightedSimilarity("!", "alpha", weights));
  }

  @Test
  void ordinaryWeightedSimilarityRemainsUnchanged() {
    TextRank ranker = newRanker();
    Hashtable<String, Double> weights = new Hashtable<>();
    weights.put("alpha", 2.0);

    assertEquals(0.5, ranker.getWeightedSimilarity("alpha beta", "alpha gamma", weights));
    assertEquals(0.0, ranker.getWeightedSimilarity("alpha", "quartz", weights));
  }

  @Test
  void rankerReusedForShorterDocumentMatchesFreshRanker() {
    TextRank reused = newRanker();
    rank(reused, CONNECTED);
    assertFalse(reused.getLinks().isEmpty());

    List<Score> fresh = rank(newRanker(), SHORTER);
    List<Score> actual = rank(reused, SHORTER);

    assertEquals(scoreRows(fresh), scoreRows(actual));
    assertTrue(reused.getLinks().isEmpty());
  }

  @Test
  void repeatedSameDocumentDoesNotDuplicateGraphOrChangeRanking() {
    TextRank reused = newRanker();
    List<String> expected = scoreRows(rank(reused, CONNECTED));
    int edgeCount = edgeCount(reused);

    assertTrue(edgeCount > 0);
    assertEquals(expected, scoreRows(rank(reused, CONNECTED)));
    assertEquals(edgeCount, edgeCount(reused));
  }

  @Test
  void emptyInputClearsAnExistingGraph() {
    TextRank reused = newRanker();
    rank(reused, CONNECTED);
    assertFalse(reused.getLinks().isEmpty());

    assertTrue(rank(reused, List.of()).isEmpty());
    assertTrue(reused.getLinks().isEmpty());
  }

  @Test
  void directGraphBuildAlsoResetsPriorGraph() {
    TextRank reused = newRanker();
    rank(reused, CONNECTED);

    List<Score> second = reused.getNeighborsSigmaWtSim(SHORTER, index(SHORTER), new Hashtable<>());

    assertEquals(1, second.size());
    assertEquals(0, second.getFirst().getSentId());
    assertEquals(0.0, second.getFirst().getScore());
    assertTrue(reused.getLinks().isEmpty());
  }

  private static TextRank newRanker() {
    return new TextRank(new FixtureProcessor(), new StopWords(), token -> 1.0);
  }

  private static List<Score> rank(TextRank ranker, List<String> sentences) {
    return ranker.getRankedSentences(sentences, index(sentences), sentences);
  }

  private static List<String> scoreRows(List<Score> scores) {
    return scores.stream().map(Score::toString).toList();
  }

  private static int edgeCount(TextRank ranker) {
    return ranker.getLinks().values().stream().mapToInt(List::size).sum();
  }

  private static Hashtable<String, List<Integer>> index(List<String> sentences) {
    FixtureProcessor processor = new FixtureProcessor();
    Hashtable<String, List<Integer>> index = new Hashtable<>();
    for (int i = 0; i < sentences.size(); i++) {
      for (String word : processor.getWords(sentences.get(i))) {
        String stem = processor.getStemmer().stem(word).toString();
        index.computeIfAbsent(stem, token -> new ArrayList<>()).add(i);
      }
    }
    return index;
  }

  private static final class FixtureProcessor implements DocProcessor {
    private final Stemmer stemmer = new PorterStemmer();

    @Override
    public List<Sentence> getSentences(String text) {
      throw new UnsupportedOperationException("Fixture uses materialized sentences");
    }

    @Override
    public String[] getWords(String sent) {
      if (sent == null || sent.isBlank() || sent.equals("!") || sent.equals("?")) {
        return new String[0];
      }
      return sent.split("\\s+");
    }

    @Override
    public Stemmer getStemmer() {
      return stemmer;
    }
  }
}
