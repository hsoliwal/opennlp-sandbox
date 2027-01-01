/*
 * Licensed to the Apache Software Foundation (ASF) under one
 * or more contributor license agreements.  See the NOTICE file
 * distributed with this work for additional information
 * regarding copyright ownership.  The ASF licenses this file
 * to you under the Apache License, Version 2.0 (the
 * "License"); you may not use this file except in compliance
 * with the License.  You may obtain a copy of the License at
 *
 *   http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing,
 * software distributed under the License is distributed on an
 * "AS IS" BASIS, WITHOUT WARRANTIES OR CONDITIONS OF ANY
 * KIND, either express or implied.  See the License for the
 * specific language governing permissions and limitations
 * under the License.
 */
package org.apache.opennlp.utils.cfg;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.HashMap;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Testcase for {@link org.apache.opennlp.utils.cfg.ProbabilisticContextFreeGrammar}
 */
class ProbabilisticContextFreeGrammarTest {

  private static LinkedList<String> nonTerminals;
  private static String startSymbol;
  private static LinkedList<String> terminals;
  private static Map<Rule, Double> rules;

  @BeforeAll
  static void setUp() {
    nonTerminals = new LinkedList<>();
    nonTerminals.add("S");
    nonTerminals.add("NP");
    nonTerminals.add("VP");
    nonTerminals.add("DT");
    nonTerminals.add("Vi");
    nonTerminals.add("Vt");
    nonTerminals.add("NN");
    nonTerminals.add("IN");
    nonTerminals.add("NNP");
    nonTerminals.add("Adv");

    startSymbol = "S";

    terminals = new LinkedList<>();
    terminals.add("works");
    terminals.add("saw");
    terminals.add("man");
    terminals.add("woman");
    terminals.add("dog");
    terminals.add("the");
    terminals.add("with");
    terminals.add("in");
    terminals.add("joe");
    terminals.add("john");
    terminals.add("sam");
    terminals.add("michael");
    terminals.add("michelle");
    terminals.add("scarlett");
    terminals.add("and");
    terminals.add("but");
    terminals.add("while");
    terminals.add("of");
    terminals.add("for");
    terminals.add("badly");
    terminals.add("nicely");

    rules = new HashMap<>();
    rules.put(new Rule("S", "NP", "VP"), 1d);
    rules.put(new Rule("VP", "Vi", "Adv"), 0.3);
    rules.put(new Rule("VP", "Vt", "NP"), 0.7);
    rules.put(new Rule("NP", "DT", "NN"), 1d);
    rules.put(new Rule("Vi", "works"), 1d);
    rules.put(new Rule("Vt", "saw"), 1d);
    rules.put(new Rule("NN", "man"), 0.5);
    rules.put(new Rule("NN", "woman"), 0.2);
    rules.put(new Rule("NN", "dog"), 0.3);
    rules.put(new Rule("DT", "the"), 1d);
    rules.put(new Rule("IN", "with"), 0.2);
    rules.put(new Rule("IN", "in"), 0.1);
    rules.put(new Rule("IN", "for"), 0.4);
    rules.put(new Rule("IN", "of"), 0.4);
    rules.put(new Rule("NNP", "joe"), 0.1);
    rules.put(new Rule("NNP", "john"), 0.1);
    rules.put(new Rule("NNP", "sam"), 0.1);
    rules.put(new Rule("NNP", "michael"), 0.1);
    rules.put(new Rule("NNP", "michelle"), 0.1);
    rules.put(new Rule("NNP", "scarlett"), 0.5);
    rules.put(new Rule("Adv", "badly"), 0.3);
    rules.put(new Rule("Adv", "nicely"), 0.7);
  }

  @Test
  void ckyAcceptsLexicalStart() {
    var grammar = new ProbabilisticContextFreeGrammar(nonTerminals, terminals, rules, "NN");
    var tree = grammar.cky(List.of("dog"));
    assertNotNull(tree);
    assertEquals(new Rule("NN", "dog"), tree.getRule());
    assertEquals(0.3, tree.getProbability());
    assertEquals(0, tree.getSplitPoint());
    assertNull(tree.getLeftTree());
    assertNull(tree.getRightTree());
    assertNull(grammar.cky(List.of()));
  }

  @Test
  void ckyAcceptsTwoTokens() {
    var grammar = new ProbabilisticContextFreeGrammar(nonTerminals, terminals, rules, "NP");
    var tree = grammar.cky(List.of("the", "dog"));
    assertNotNull(tree);
    assertEquals("(NP (DT the) (NN dog))", tree.toString());
    assertEquals(0, tree.getSplitPoint());
    assertEquals(1, tree.getRightTree().getSplitPoint());
    assertEquals(0.3, tree.getProbability());
  }

  @Test
  void ckyConsidersLastSplit() {
    var local = new HashMap<>(rules);
    local.put(new Rule("S", "NP", "Vi"), 0.8);
    var grammar = new ProbabilisticContextFreeGrammar(nonTerminals, terminals, local, "S");
    var tree = grammar.cky(List.of("the", "dog", "works"));
    assertNotNull(tree);
    assertEquals(1, tree.getSplitPoint());
    assertEquals("(S (NP (DT the) (NN dog)) (Vi works))", tree.toString());
    assertEquals(0.24, tree.getProbability(), 1e-12);
  }

  @Test
  void ckyRequiresConfiguredRoot() {
    var grammar = new ProbabilisticContextFreeGrammar(nonTerminals, terminals, rules, "S");
    assertNull(grammar.cky(List.of("saw", "the", "dog")));
  }

  @Test
  void ckyRequiresBothChildLabels() {
    var grammar = new ProbabilisticContextFreeGrammar(nonTerminals, terminals, rules, "VP");
    // The final two words form a VP where the Vt production requires an NP.
    assertNull(grammar.cky(List.of("saw", "works", "nicely")));
  }

  @Test
  void ckyRejectsPartialCoverage() {
    var grammar = new ProbabilisticContextFreeGrammar(nonTerminals, terminals, rules, "VP");
    assertNull(grammar.cky(List.of("saw", "the", "dog", "man")));
  }

  @Test
  void ckyChoosesBestCompatibleDerivation() {
    var grammar = new ProbabilisticContextFreeGrammar(List.of("S", "A", "B"), List.of("x", "y", "z"),
        Map.of(new Rule("S", "A", "B"), 1d, new Rule("A", "x"), 0.2,
            new Rule("A", "A", "B"), 0.8, new Rule("B", "y"), 0.4,
            new Rule("B", "z"), 0.4, new Rule("B", "B", "B"), 0.2), "S");
    var tree = grammar.cky(List.of("x", "y", "z"));
    assertNotNull(tree);
    assertEquals(1, tree.getSplitPoint());
    assertEquals("(S (A (A x) (B y)) (B z))", tree.toString());
    assertEquals(0.0256, tree.getProbability(), 1e-12);
  }

  @Test
  void ckyRanksPositiveProductsEvenWhenBothUnderflow() {
    var grammar = new ProbabilisticContextFreeGrammar(List.of("S", "A", "B"), List.of("x"),
        Map.of(new Rule("S", "A", "A"), 0.9, new Rule("S", "B", "B"), 0.1,
            new Rule("A", "x"), 1e-250, new Rule("B", "x"), 1e-200), "S");
    var tree = grammar.cky(List.of("x", "x"));
    assertNotNull(tree);
    assertEquals(new Rule("S", "B", "B"), tree.getRule());
    assertEquals(0d, tree.getProbability());
  }

  @Test
  void piRejectsIncompatibleChild() {
    var pcfg = new ProbabilisticContextFreeGrammar(nonTerminals, terminals, rules, "S");
    var tree = pcfg.pi(List.of("saw", "works", "nicely"), 0, 2, "VP");
    assertNull(tree.getRule());
    assertEquals(0d, tree.getProbability());
  }

  @Test
  void piUsesRequestedRootDespiteBetterUnrelatedRule() {
    var local = new HashMap<>(rules);
    local.put(new Rule("S", "DT", "NN"), 0.25);
    var pcfg = new ProbabilisticContextFreeGrammar(nonTerminals, terminals, local, "S");
    var tree = pcfg.pi(List.of("the", "dog"), 0, 1, "S");
    assertEquals("(S (DT the) (NN dog))", tree.toString());
    assertEquals(0.075, tree.getProbability(), 1e-12);
  }

  @Test
  void piPreservesAbsolutePositionsAndLexicalQueries() {
    var pcfg = new ProbabilisticContextFreeGrammar(nonTerminals, terminals, rules, "S");
    var sentence = List.of("outside", "saw", "the", "man", "outside");
    var tree = pcfg.pi(sentence, 1, 3, "VP");
    assertEquals("(VP (Vt saw) (NP (DT the) (NN man)))", tree.toString());
    assertEquals(1, tree.getSplitPoint());
    assertEquals(1, tree.getLeftTree().getSplitPoint());
    assertEquals(2, tree.getRightTree().getSplitPoint());
    assertEquals(3, tree.getRightTree().getRightTree().getSplitPoint());
    var leaf = pcfg.pi(sentence, 3, 3, "Vi");
    assertEquals(new Rule("Vi", "man"), leaf.getRule());
    assertEquals(3, leaf.getSplitPoint());
    assertEquals(0d, leaf.getProbability());
    assertNull(pcfg.pi(sentence, 3, 2, "VP").getRule());
  }

  @Test
  void piKeepsBestUnderflowedTree() {
    var pcfg = new ProbabilisticContextFreeGrammar(List.of("S", "A", "B"), List.of("x"),
        Map.of(new Rule("S", "A", "A"), 0.9, new Rule("S", "B", "B"), 0.1,
            new Rule("A", "x"), 1e-250, new Rule("B", "x"), 1e-200), "S");
    var tree = pcfg.pi(List.of("x", "x"), 0, 1, "S");
    assertEquals(0d, tree.getProbability());
    assertEquals(new Rule("S", "B", "B"), tree.getRule());
  }

  @Test
  void testIntermediateProbability() {
    ArrayList<String> sentence = new ArrayList<>();
    sentence.add("the");
    sentence.add("dog");
    sentence.add("saw");
    sentence.add("the");
    sentence.add("man");
    sentence.add("with");
    sentence.add("the");
    sentence.add("woman");

    ProbabilisticContextFreeGrammar pcfg = new ProbabilisticContextFreeGrammar(nonTerminals, terminals, rules, startSymbol);

    // The first two words form an NP. No S production spans them.
    assertEquals(0d, pcfg.pi(sentence, 0, 1, pcfg.getStartSymbol()).getProbability());
    double pi = pcfg.pi(sentence, 0, 1, "NP").getProbability();
    assertEquals(0.3d, pi);

    pi = pcfg.pi(sentence, 2, 4, "VP").getProbability();
    assertEquals(0.35d, pi);
  }

  @Test
  void testFullSentenceCKY() {
    ProbabilisticContextFreeGrammar pcfg = new ProbabilisticContextFreeGrammar(nonTerminals, terminals, rules, startSymbol, true);

    // fixed sentence one
    List<String> sentence = new ArrayList<>();
    sentence.add("the");
    sentence.add("dog");
    sentence.add("saw");
    sentence.add("the");
    sentence.add("man");

    ProbabilisticContextFreeGrammar.ParseTree parseTree = pcfg.cky(sentence);
    check(pcfg, parseTree, sentence);

    // fixed sentence two
    sentence = new ArrayList<>();
    sentence.add("the");
    sentence.add("man");
    sentence.add("works");
    sentence.add("nicely");

    parseTree = pcfg.cky(sentence);
    check(pcfg, parseTree, sentence);

    // random sentence generated by the grammar
    String[] expansion = pcfg.leftMostDerivation("S");
    sentence = Arrays.asList(expansion);

    parseTree = pcfg.cky(sentence);
    check(pcfg, parseTree, sentence);
  }

  private void check(ProbabilisticContextFreeGrammar pcfg, ProbabilisticContextFreeGrammar.ParseTree parseTree, List<String> sentence) {
    Rule rule = parseTree.getRule();
    assertNotNull(rule);
    assertEquals(pcfg.getStartSymbol(), rule.getEntry());
    int s = parseTree.getSplitPoint();
    assertTrue(s >= 0);
    double pi = parseTree.getProbability();
    assertTrue(pi <= 1 && pi >= 0);
    List<String> expandedTerminals = getTerminals(parseTree);
    for (int i = 0; i < sentence.size(); i++) {
      assertEquals(sentence.get(i), expandedTerminals.get(i));
    }

  }

  private List<String> getTerminals(ProbabilisticContextFreeGrammar.ParseTree parseTree) {
    if (parseTree.getLeftTree() == null && parseTree.getRightTree() == null) {
      return Arrays.asList(parseTree.getRule().getExpansion());
    }

    ArrayList<String> list = new ArrayList<>();
    list.addAll(getTerminals(parseTree.getLeftTree()));
    list.addAll(getTerminals(parseTree.getRightTree()));
    return list;
  }

  @Test
  void inductionAcceptsOuterPadding() {
    var grammar = assertTimeoutPreemptively(java.time.Duration.ofSeconds(2),
        () -> ProbabilisticContextFreeGrammar.parseGrammar("  (S (A x) (B y)) "));
    assertEquals("(S (A x) (B y))", grammar.cky(List.of("x", "y")).toString());
  }

  @Test
  void inductionPreservesRawRuleMapWithOuterPadding() {
    var expected = ProbabilisticContextFreeGrammar.parseRules("(S (A x) (B y))");
    var actual = assertTimeoutPreemptively(java.time.Duration.ofSeconds(2),
        () -> ProbabilisticContextFreeGrammar.parseRules("(S (A x) (B y)) "));
    assertEquals(expected, actual);
  }

  @Test
  void inductionKeepsWhitespaceBetweenSymbols() {
    var grammar = assertTimeoutPreemptively(java.time.Duration.ofSeconds(2),
        () -> ProbabilisticContextFreeGrammar.parseGrammar("(S\t(A x)\n(B y))"));
    var expected = ProbabilisticContextFreeGrammar.parseRules("(S (A x) (B y))");
    assertEquals(expected, grammar.getRules());
    assertEquals(expected, ProbabilisticContextFreeGrammar.parseGrammar("(S (A x) (B y)\n)").getRules());
    assertEquals(expected, ProbabilisticContextFreeGrammar.parseGrammar("(\nS (A x) (B y))").getRules());
    assertEquals("(S (A x) (B y))", grammar.cky(List.of("x", "y")).toString());
  }

  @Test
  void inductionAdmitsLexicalStart() {
    var grammar = ProbabilisticContextFreeGrammar.parseGrammar("(S dog)");
    assertTrue(grammar.getNonTerminalSymbols().contains("S"));
    assertEquals("(S dog)", grammar.cky(List.of("dog")).toString());
    assertNull(grammar.cky(List.of("cat")));
  }

  @Test
  void inductionAdmitsExplicitLexicalStart() {
    Map<Rule, Double> map = new HashMap<>();
    var grammar = ProbabilisticContextFreeGrammar.parseGrammar(map, "ROOT", true, "(ROOT cat)");
    assertSame(map, grammar.getRules());
    assertEquals("ROOT", grammar.getStartSymbol());
    assertTrue(grammar.getNonTerminalSymbols().contains("ROOT"));
    assertEquals(new Rule("ROOT", "cat"), grammar.cky(List.of("cat")).getRule());
  }

  @Test
  void inductionRejectsUnreducibleInput() {
    assertTimeoutPreemptively(java.time.Duration.ofSeconds(2),
        () -> assertThrows(IllegalArgumentException.class,
            () -> ProbabilisticContextFreeGrammar.parseGrammar("(S (A x) ???)")));
  }

  @Test
  void normalizationKeepsDistinctChildren() {
    var grammar = ProbabilisticContextFreeGrammar.parseGrammar("(S (GEN~5 x) (B y) (C z))");
    assertNotNull(grammar.cky(List.of("x", "y", "z")));
    assertNull(grammar.cky(List.of("x", "x")));
  }

  @Test
  void normalizationKeepsLexicalLabel() {
    var grammar = ProbabilisticContextFreeGrammar.parseGrammar("(S (A x) (GEN~5 y) (C z))");
    assertEquals(0d, grammar.pi(List.of("y", "z"), 0, 1, "GEN~5").getProbability());
    assertNotNull(grammar.cky(List.of("x", "y", "z")));
  }

  @Test
  void normalizationPreservesCallerWeight() {
    Map<Rule, Double> rules = new HashMap<>();
    Rule prior = new Rule("GEN~5", "B", "C");
    rules.put(prior, 0.47);
    var grammar = ProbabilisticContextFreeGrammar.parseGrammar(rules, "S", true, "(S (A x) (B y) (C z))");
    assertSame(rules, grammar.getRules());
    assertEquals(0.47, rules.get(prior));
    assertNotNull(grammar.cky(List.of("x", "y", "z")));
  }

  @Test
  void normalizationReservesCallerExpansion() {
    Map<Rule, Double> rules = new HashMap<>();
    rules.put(new Rule("P", "A", "GEN~5"), 0.7);
    var grammar = ProbabilisticContextFreeGrammar.parseGrammar(rules, "S", true, "(S (A x) (B y) (C z))");
    assertFalse(grammar.getNonTerminalSymbols().contains("GEN~5"));
    assertNotNull(grammar.cky(List.of("x", "y", "z")));
  }

  @Test
  void normalizationEmitsOnlyBinaryLinks() {
    var grammar = ProbabilisticContextFreeGrammar.parseGrammar("(S (A x) (B y) (C z) (D w))");
    assertTrue(grammar.getRules().keySet().stream().allMatch(r -> r.getExpansion().length <= 2));
    assertEquals(1d, grammar.getRules().get(new Rule("S", "A", "GEN~6")));
    assertEquals(1d, grammar.getRules().get(new Rule("GEN~6", "B", "GEN~7")));
    assertEquals(0.99, grammar.getRules().get(new Rule("GEN~7", "C", "D")));
    assertNotNull(grammar.cky(List.of("x", "y", "z", "w")));
  }

  @Test
  void normalizationSkipsConsecutiveOccupiedNames() {
    var grammar = ProbabilisticContextFreeGrammar.parseGrammar("(S (GEN~6 x) (GEN~7 y) (C z) (D w))");
    assertEquals(8, grammar.getNonTerminalSymbols().size());
    assertNotNull(grammar.cky(List.of("x", "y", "z", "w")));
    assertNull(grammar.cky(List.of("x", "x")));
  }

  @Test
  void testParseString() {
    String string = "(S (VP (Adv last) (Vb tidy)) (NP (Adj biogenic) (NN Gainesville)))";
    Map<Rule, Double> rules = ProbabilisticContextFreeGrammar.parseRules(string);
    assertNotNull(rules);
    assertEquals(8, rules.size());
  }

  @Test
  void testReadingItalianPennTreebankParseTreeSamples() {
    String newsSample = "( (S \n" +
        "    (VP (VMA~RE Slitta) \n" +
        "        (PP-LOC (PREP a) \n" +
        "            (NP (NOU~PR Tirana))) \n" +
        "         (NP-EXTPSBJ-433 \n" +
        "             (NP (ART~DE la) (NOU~CS decisione)) \n" +
        "             (PP (PREP sullo) \n" +
        "                 (NP \n" +
        "                     (NP (ART~DE sullo) (NOU~CS stato)) \n" +
        "                     (PP (PREP di) \n" +
        "                         (NP (NOU~CS emergenza))))))) \n" +
        "          (NP-SBJ (-NONE- *-433)) \n" +
        "          (. .)) ) ";
    Map<Rule, Double> rules = new HashMap<>();
    ProbabilisticContextFreeGrammar.parseRules(rules, true, newsSample);
    assertNotNull(rules);

    String newsSample2 = "( (S \n" +
        "    (NP-SBJ (ART~DE La) (NOU~CS mafia) (ADJ~QU italiana)) \n" +
        "    (VP (VMA~RE opera) \n" +
        "        (PP-LOC (PREP in) \n" +
        "            (NP (NOU~PR Albania)))) \n" +
        "      (. .)) ) ";
    Map<Rule, Double> rules2 = new HashMap<>();
    ProbabilisticContextFreeGrammar.parseRules(rules2, true, newsSample2);
    assertNotNull(rules2);

    // aggregated
    Map<Rule, Double> rules3 = new HashMap<>();
    ProbabilisticContextFreeGrammar.parseRules(rules3, true, newsSample, newsSample2);
    assertNotNull(rules3);

    ProbabilisticContextFreeGrammar contextFreeGrammar = ProbabilisticContextFreeGrammar.parseGrammar(newsSample, newsSample2);
    assertNotNull(contextFreeGrammar);
    String[] derivation = contextFreeGrammar.leftMostDerivation("S");
    assertNotNull(derivation);
    assertTrue(derivation.length > 1);
  }

  @Disabled
  @Test
  void testReadingItalianPennTreebankParseTree() throws Exception {
    InputStream resourceAsStream = getClass().getResourceAsStream("/it-tb-news.txt");
    BufferedReader bufferedReader = new BufferedReader(new InputStreamReader(resourceAsStream));
    Collection<String> sentences = parseSentences(bufferedReader);
    ProbabilisticContextFreeGrammar cfg = ProbabilisticContextFreeGrammar.parseGrammar(sentences.toArray(new String[0]));
    assertNotNull(cfg);
    String[] derivation = cfg.leftMostDerivation("S");
    assertNotNull(derivation);
    System.err.println(Arrays.toString(derivation));
    ProbabilisticContextFreeGrammar.ParseTree parseTree1 = cfg.cky(Arrays.asList(derivation));
    assertNotNull(parseTree1);
    System.err.println(parseTree1);

    String sentence = "Il Governo di Berisha appare in difficolta'";
    List<String> fixedSentence = Arrays.asList(sentence.split(" "));
    ProbabilisticContextFreeGrammar.ParseTree parseTree2 = cfg.cky(fixedSentence);
    assertNotNull(parseTree2);
  }

  private Collection<String> parseSentences(BufferedReader bufferedReader) throws IOException {

    Collection<String> sentences = new LinkedList<>();
    String line;
    StringBuilder sentence = new StringBuilder();
    while ((line = bufferedReader.readLine()) != null) {
      if (line.contains("(") || line.contains(")")) {
        sentence.append(line);
      } else if (line.contains("*****")) {
        // only use single sentences
        String s = sentence.toString();
        if (s.trim().split("\\(S ").length == 2 && s.trim().startsWith("( (S")) {
          sentences.add(s);
        }
        sentence = new StringBuilder();
      }
    }
    if (!sentence.isEmpty()) {
      sentences.add(sentence.toString());
    }

    return sentences;
  }
}
