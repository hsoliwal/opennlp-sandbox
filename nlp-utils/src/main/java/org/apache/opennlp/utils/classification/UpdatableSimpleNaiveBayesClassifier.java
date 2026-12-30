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
package org.apache.opennlp.utils.classification;

import java.util.Collection;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeSet;

public class UpdatableSimpleNaiveBayesClassifier implements NaiveBayesClassifier<List<String>, String> {


  private final Collection<String> vocabulary = new TreeSet<>(); // the bag of all the words in the corpus
  private final Map<String, Integer> classCounts = new LinkedHashMap<>();
  private double noDocs = 0d;
  private final Map<String, Map<String, Integer>> nm = new HashMap<>();
  private final Map<String, Long> tokenCounts = new HashMap<>();

  /**
   * Adds one document to the class. An empty document contributes to its prior.
   * Every class uses the current vocabulary when scoring the next query.
   *
   * @param klass the document class
   * @param words the document tokens, including repeated occurrences
   */
  public void addExample(String klass, List<String> words) {
    vocabulary.addAll(words);
    classCounts.merge(klass, 1, Integer::sum);
    noDocs++;

    Map<String, Integer> wordCountsForClass = nm.get(klass);
    if (wordCountsForClass == null) {
      wordCountsForClass = new HashMap<>();
      nm.put(klass, wordCountsForClass);
    }
    for (String w : words) {
      wordCountsForClass.merge(w, 1, Integer::sum);
    }
    tokenCounts.merge(klass, (long) words.size(), Long::sum);
  }

  private double calculateDen(String c) {
    // Add one count per vocabulary term and one for unknown words.
    return tokenCounts.get(c) + (double) vocabulary.size() + 1;
  }

  @Override
  public String calculateClass(List<String> words) {
    double max = Double.NEGATIVE_INFINITY;
    String foundClass = null;
    for (String cl : nm.keySet()) {
      double prior = calculatePrior(cl);
      double likeliHood = calculateLikelihood(words, cl);
      double clVal = prior + likeliHood;
      if (clVal > max) {
        max = clVal;
        foundClass = cl;
      }
    }
    System.err.println("class found: " + foundClass);
    return foundClass;
  }

  private Double calculateLikelihood(List<String> words, String c) {
    Map<String, Integer> wordFreqs = nm.get(c);
    double den = calculateDen(c);
    // for each word
    double result = 0d;
    for (String word : words) {
      // num : count the no of times the word appears in documents of class c (+1)
      int freq = wordFreqs.get(word) != null ? wordFreqs.get(word) : 0;
      double num = freq + 1d; // +1 is added because of add 1 smoothing

      // P(w|c) = num/den
      double wordProbability = Math.log(num / den);

      result += wordProbability;
    }

    // P(d|c) = P(w1|c)*...*P(wn|c)
    return result;
  }

  private Double calculatePrior(String currentClass) {
    return Math.log(docCount(currentClass) / noDocs);
  }

  private double docCount(String countedClass) {
    Integer integer = classCounts.get(countedClass);
    return integer != null ? (double) integer : 0d;
  }

}
