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

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * a probabilistic CFG
 */
public class ProbabilisticContextFreeGrammar {

  private final Collection<String> nonTerminalSymbols;
  private final Collection<String> terminalSymbols;
  private final Map<Rule, Double> rules;
  private final String startSymbol;
  private final boolean randomExpansion;

  private static final Rule EMPTY_RULE = new Rule("EMPTY~", "");

  private static final String NON_TERMINAL_MATCHER = "[\\w\\~\\*\\-\\.\\,\\'\\:\\_\\\"]";
  private static final String TERMINAL_MATCHER = "[\\*òàùìèé\\|\\w\\'\\.\\,\\:\\_Ù\\?È\\%\\;À\\-\\\"]";

  private static final Pattern TERMINAL_PATTERN = Pattern.compile("\\(("+ NON_TERMINAL_MATCHER +"+)\\s("+ TERMINAL_MATCHER +"+)\\)");
  private static final Pattern NON_TERMINAL_PATTERN = Pattern.compile(
          "\\(("+ NON_TERMINAL_MATCHER +"+)" + // source NT
                  "\\s("+ NON_TERMINAL_MATCHER +"+)((\\s"+ NON_TERMINAL_MATCHER +"+)*)\\)" // expansion NTs
  );

  public ProbabilisticContextFreeGrammar(Collection<String> nonTerminalSymbols, Collection<String> terminalSymbols,
                                         Map<Rule, Double> rules, String startSymbol, boolean randomExpansion) {

    assert nonTerminalSymbols.contains(startSymbol) : "start symbol doesn't belong to non-terminal symbols set";

    this.nonTerminalSymbols = nonTerminalSymbols;
    this.terminalSymbols = terminalSymbols;
    this.rules = rules;
    this.startSymbol = startSymbol;
    this.randomExpansion = randomExpansion;
  }

  public ProbabilisticContextFreeGrammar(Collection<String> nonTerminalSymbols, Collection<String> terminalSymbols, Map<Rule, Double> rules, String startSymbol) {
    this(nonTerminalSymbols, terminalSymbols, rules, startSymbol, false);
  }

  public Collection<String> getNonTerminalSymbols() {
    return nonTerminalSymbols;
  }

  public Collection<String> getTerminalSymbols() {
    return terminalSymbols;
  }

  public Map<Rule, Double> getRules() {
    return rules;
  }

  public String getStartSymbol() {
    return startSymbol;
  }


  public String[] leftMostDerivation(String... words) {
    ArrayList<String> expansion = new ArrayList<>(words.length);

    assert words.length > 0 && startSymbol.equals(words[0]);

    for (String word : words) {
      expansion.addAll(getTerminals(word));
    }
    return expansion.toArray(new String[0]);
  }

  private Collection<String> getTerminals(String word) {
    if (terminalSymbols.contains(word)) {
      Collection<String> c = new LinkedList<>();
      c.add(word);
      return c;
    } else {
      assert nonTerminalSymbols.contains(word) : "word " + word + " is not contained in non terminals";
      String[] expansions = getExpansionForSymbol(word);
      Collection<String> c = new LinkedList<>();
      for (String e : expansions) {
        c.addAll(getTerminals(e));
      }
      return c;
    }
  }

  private String[] getExpansionForSymbol(String currentSymbol) {
    Rule r = getRuleForSymbol(currentSymbol);
    return r.getExpansion();
  }

  private Rule getRuleForSymbol(String word) {
    ArrayList<Rule> possibleRules = new ArrayList<>();
    for (Rule r : rules.keySet()) {
      if (word.equals(r.getEntry())) {
        if (!randomExpansion) {
          return r;
        }
        possibleRules.add(r);
      }
    }
    if (possibleRules.size() > 0) {
      return possibleRules.get(new Random().nextInt(possibleRules.size()));
    } else {
      throw new RuntimeException("could not find a rule for expanding symbol " + word);
    }
  }

  /**
   * Returns the best tree rooted at x over the inclusive span [i, j].
   * Positions refer to the original sentence. A missing binary parse has
   * probability zero and no rule. A lexical query retains its requested rule.
   */
  public ParseTree pi(List<String> sentence, int i, int j, String x) {
    if (i == j) {
      Rule rule = new Rule(x, sentence.get(i));
      return new ParseTree(q(rule), i, rule);
    }
    if (i < j) {
      ParseTree tree = bestParse(sentence.subList(i, j + 1), x, i);
      if (tree != null) {
        return tree;
      }
    }
    return new ParseTree(0, 0, null);
  }

  /**
   * Finds a most probable full parse rooted at the start symbol using lexical and binary
   * productions. Returns null for an empty sentence or when no such parse exists.
   * A valid tree may report zero probability if the product underflows.
   */
  public ParseTree cky(List<String> sentence) {
    return bestParse(sentence, startSymbol, 0);
  }

  private ParseTree bestParse(List<String> sentence, String rootSymbol, int offset) {
    int n = sentence.size();
    if (n == 0) {
      return null;
    }

    // chart[start][end - start] keeps a separate winner for each nonterminal.
    List<List<Map<String, Candidate>>> chart = new ArrayList<>(n);
    for (int i = 0; i < n; i++) {
      List<Map<String, Candidate>> row = new ArrayList<>(n - i);
      chart.add(row);
      Map<String, Candidate> leaves = new HashMap<>();
      row.add(leaves);
      String word = sentence.get(i);
      if (!terminalSymbols.contains(word)) {
        return null;
      }
      for (String symbol : nonTerminalSymbols) {
        Rule rule = new Rule(symbol, word);
        double probability = q(rule);
        if (probability > 0) {
          leaves.put(symbol, new Candidate(Math.log(probability), new ParseTree(probability, offset + i, rule)));
        }
      }
      if (leaves.isEmpty()) {
        return null;
      }
    }

    Collection<Rule> binary = getNTRules();
    for (int width = 1; width < n; width++) {
      for (int i = 0; i < n - width; i++) {
        int j = i + width;
        Map<String, Candidate> cell = new HashMap<>();
        chart.get(i).add(cell);
        for (Rule rule : binary) {
          double probability = q(rule);
          if (!(probability > 0)) {
            continue;
          }
          double logWeight = Math.log(probability);
          String[] children = rule.getExpansion();
          for (int split = i; split < j; split++) {
            Candidate left = chart.get(i).get(split - i).get(children[0]);
            Candidate right = chart.get(split + 1).get(j - split - 1).get(children[1]);
            if (left == null || right == null) {
              continue;
            }

            double score = logWeight + left.score() + right.score();
            Candidate best = cell.get(rule.getEntry());
            if (best == null || score > best.score()) {
              double product = probability * left.tree().getProbability() * right.tree().getProbability();
              ParseTree tree = new ParseTree(product, offset + split, rule, left.tree(), right.tree());
              cell.put(rule.getEntry(), new Candidate(score, tree));
            }
          }
        }
      }
    }
    Candidate root = chart.get(0).get(n - 1).get(rootSymbol);
    return root == null ? null : root.tree();
  }

  private record Candidate(double score, ParseTree tree) {
  }

  private Collection<Rule> getNTRules() {
    Collection<Rule> ntRules = new LinkedList<>();
    for (Rule r : rules.keySet()) {
      String[] expansion = r.getExpansion();
      if (expansion.length == 2 && nonTerminalSymbols.contains(expansion[0]) && nonTerminalSymbols.contains(expansion[1])) {
        ntRules.add(r);
      }
    }
    return ntRules;
  }

  private double q(Rule rule) {
    return rules.keySet().contains(rule) ? rules.get(rule) : 0;
  }

  public static class ParseTree {

    private final double probability;
    private final int splitPoint;
    private final Rule rule;
    private ParseTree leftTree;
    private ParseTree rightTree;

    private ParseTree(double probability, int splitPoint, Rule rule) {
      this.probability = probability;
      this.splitPoint = splitPoint;
      this.rule = rule;
    }

    public ParseTree(double probability, int splitPoint, Rule rule, ParseTree leftTree, ParseTree rightTree) {
      this.probability = probability;
      this.splitPoint = splitPoint;
      this.rule = rule;
      this.leftTree = leftTree;
      this.rightTree = rightTree;
    }

    public double getProbability() {
      return probability;
    }

    public int getSplitPoint() {
      return splitPoint;
    }

    public Rule getRule() {
      return rule;
    }

    public ParseTree getLeftTree() {
      return leftTree;
    }

    public ParseTree getRightTree() {
      return rightTree;
    }

    @Override
    public String toString() {
      if (getRule() != EMPTY_RULE) {
        return "(" +
                (rule != null ? rule.getEntry() : null) + " " +
                (leftTree != null && rightTree != null ?
                        leftTree + " " + rightTree.toString() :
                        (rule != null ? rule.getExpansion()[0] : null)
                ) +
                ')';
      } else {
        return "";
      }
    }

  }

  public static Map<Rule, Double> parseRules(String... parseTreeString) {
    Map<Rule, Double> rules = new HashMap<>();
    parseRules(rules, false, parseTreeString);
    return rules;
  }

  public static void parseRules(Map<Rule, Double> rules, boolean trim, String... parseStrings) {
    parseGrammar(rules, "S", trim, parseStrings);
  }

  public static ProbabilisticContextFreeGrammar parseGrammar(boolean trim, String... parseTreeStrings) {
    return parseGrammar(new HashMap<>(), "S", trim, parseTreeStrings);
  }

  public static ProbabilisticContextFreeGrammar parseGrammar(String... parseTreeStrings) {
    return parseGrammar(new HashMap<>(), "S", true, parseTreeStrings);
  }

  /**
   * Induces a grammar from bracketed trees. Outer whitespace is ignored.
   * With trim enabled, runs of whitespace separate tokens like a single space.
   *
   * @throws IllegalArgumentException if a required reduction cannot make progress
   */
  public static ProbabilisticContextFreeGrammar parseGrammar(Map<Rule, Double> rulesMap, String startSymbol, boolean trim, String... parseStrings) {

    Map<Rule, Double> rules = new HashMap<>();

    Collection<String> nonTerminals = new HashSet<>();
    Collection<String> terminals = new HashSet<>();

    rules.put(EMPTY_RULE, 1d);
    rulesMap.put(EMPTY_RULE, 1d);
    nonTerminals.add(EMPTY_RULE.getEntry());
    terminals.add(EMPTY_RULE.getExpansion()[0]);

    for (String parseTreeString : parseStrings) {

      if (trim) {
        parseTreeString = parseTreeString.replaceAll("\\s+", " ").replace("( ", "(").replace(" )", ")");
      }

      String toConsume = parseTreeString.trim();

      Matcher m = TERMINAL_PATTERN.matcher(parseTreeString);
      while (m.find()) {
        String nt = m.group(1);
        nonTerminals.add(nt);
        String t = m.group(2);
        Rule key = new Rule(nt, t);
        if (!rules.containsKey(key)) {
          rules.put(key, 1d);
          terminals.add(t);
        }
        toConsume = toConsume.replace(m.group(), nt);
      }

      while (toConsume.contains(" ") && !toConsume.trim().equals("( " + startSymbol + " )")) {
        int previousLength = toConsume.length();
        Matcher m2 = NON_TERMINAL_PATTERN.matcher(toConsume);
        while (m2.find()) {
          String nt = m2.group(1);
          String t1 = m2.group(2);
          String t2 = m2.group(3);

          Rule key;
          if (t2 != null) {
            String[] t2s = t2.trim().split(" ");
            String[] nts = new String[t2s.length + 1];
            nts[0] = t1;
            System.arraycopy(t2s, 0, nts, 1, t2s.length);
            key = new Rule(nt, nts);
            nonTerminals.addAll(Arrays.asList(nts));
          } else {
            key = new Rule(nt, t1);
            nonTerminals.add(t1);
          }
          nonTerminals.add(key.getEntry());

          if (!rules.containsKey(key)) {
            rules.put(key, 1d);
          }
          toConsume = toConsume.replace(m2.group(), nt);
        }
        if (toConsume.length() >= previousLength) {
          throw new IllegalArgumentException("Unable to reduce bracketed parse tree");
        }
      }
    }

    // A generated link must never become an alias for a source or caller-owned symbol.
    Collection<String> reserved = new HashSet<>(nonTerminals);
    reserved.addAll(terminals);
    reserved.add(startSymbol);
    for (Rule existing : rulesMap.keySet()) {
      reserved.add(existing.getEntry());
      reserved.addAll(Arrays.asList(existing.getExpansion()));
    }
    int next = nonTerminals.size();
    for (Rule rule : rules.keySet()) {
      next = normalize(rule, nonTerminals, terminals, rulesMap, reserved, next);
    }

    return new ProbabilisticContextFreeGrammar(nonTerminals, terminals, rulesMap, startSymbol, true);
  }

  /** Emit lexical or binary rules and return the next candidate suffix for generated symbols. */
  private static int normalize(Rule rule, Collection<String> nonTerminals, Collection<String> terminals,
                               Map<Rule, Double> rulesMap, Collection<String> reserved, int next) {
    String[] expansion = rule.getExpansion();
    String firstExpansion = expansion[0];
    if (expansion.length == 1) {
      if (!terminals.contains(firstExpansion)) {
        if (nonTerminals.contains(firstExpansion)) {
          // nt1 -> nt2 should be expanded in nt1 -> nt2,E
          Rule newRule = new Rule(rule.getEntry(), firstExpansion, EMPTY_RULE.getEntry());
          addRule(newRule, rulesMap);
        } else {
          throw new RuntimeException("rule "+rule+" expands to neither a terminal or non terminal");
        }
      } else {
        addRule(rule, rulesMap);
      }
    } else if (expansion.length > 2) {
      // Build a right-branching chain without publishing intermediate, non-binary suffixes.
      String head = rule.getEntry();
      for (int i = 0; i < expansion.length - 2; i++) {
        String link;
        do {
          link = "GEN~" + next++;
        } while (!reserved.add(link));
        nonTerminals.add(link);
        rulesMap.put(new Rule(head, expansion[i], link), 1d);
        head = link;
      }
      // Preserve the original final pair's weight adjustment.
      Rule pair = new Rule(head, expansion[expansion.length - 2], expansion[expansion.length - 1]);
      rulesMap.put(pair, 1d);
      addRule(pair, rulesMap);
    } else {
      addRule(rule, rulesMap);
    }
    return next;
  }

  private static void addRule(Rule rule, Map<Rule, Double> rulesMap) {
    Double prob = rulesMap.get(rule);
    if (prob != null && prob > 0d) {
      if (prob > 0.9d) {
        prob += 1d - prob - 0.01d;
      } else {
        prob += 0.01;
      }
    } else {
      prob = 0.3d;
    }

    rulesMap.put(rule, prob);
  }
}
