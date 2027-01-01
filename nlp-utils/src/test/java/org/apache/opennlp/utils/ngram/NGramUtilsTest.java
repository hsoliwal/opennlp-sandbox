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
package org.apache.opennlp.utils.ngram;

import java.util.Collection;
import java.util.LinkedList;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Testcase for {@link org.apache.opennlp.utils.ngram.NGramUtils}
 */
class NGramUtilsTest {
  @Test
  void testBigram() {
    Collection<String[]> set = new LinkedList<>();
    set.add(new String[] {"<s>", "I", "am", "Sam", "</s>"});
    set.add(new String[] {"<s>", "Sam", "I", "am", "</s>"});
    set.add(new String[] {"<s>", "I", "do", "not", "like", "green", "eggs", "and", "ham", "</s>"});
    set.add(new String[] {});
    Double d = NGramUtils.calculateBigramMLProbability("I", "<s>", set);
    assertTrue(d > 0);
    assertEquals(Double.valueOf(0.6666666666666666d), d);
    d = NGramUtils.calculateBigramMLProbability("</s>", "Sam", set);
    assertEquals(Double.valueOf(0.5d), d);
    d = NGramUtils.calculateBigramMLProbability("Sam", "<s>", set);
    assertEquals(Double.valueOf(0.3333333333333333d), d);
  }

  @Test
  void testBigramSentenceBoundary() {
    Collection<String[]> set = new LinkedList<>();
    set.add(new String[] {"a"});
    set.add(new String[] {});
    set.add(new String[] {"b"});
    assertEquals(0d, NGramUtils.calculateBigramMLProbability("b", "a", set));
  }

  @Test
  void testOverlappingBigrams() {
    Collection<Integer[]> set = new LinkedList<>();
    set.add(new Integer[] {4, 4, 4});
    assertEquals(2d / 3d, NGramUtils.calculateBigramMLProbability(4, 4, set));
  }

  @Test
  void testLaterTrigramStart() {
    Collection<String[]> set = new LinkedList<>();
    set.add(new String[] {"a", "b", "x", "a", "b", "c"});
    assertEquals(0.5d, NGramUtils.calculateTrigramMLProbability("a", "b", "c", set));
  }

  @Test
  void testRepeatedTrigram() {
    Collection<String[]> set = new LinkedList<>();
    set.add(new String[] {"a", "b", "c", "a", "b", "c"});
    assertEquals(1d, NGramUtils.calculateTrigramMLProbability("a", "b", "c", set));
  }

  @Test
  void testOverlappingTrigrams() {
    Collection<String[]> set = new LinkedList<>();
    set.add(new String[] {"a", "a", "a", "a"});
    assertEquals(2d / 3d, NGramUtils.calculateTrigramMLProbability("a", "a", "a", set));
  }

  @Test
  void testRepeatedContextSmoothing() {
    Collection<String[]> set = new LinkedList<>();
    set.add(new String[] {"a", "a", "a", "b"});
    assertEquals(0.75d, NGramUtils.calculateLaplaceSmoothingProbability("a", "a", set, 1d));
    assertEquals(11d / 16d, NGramUtils.calculateBigramPriorSmoothingProbability("a", "a", set, 1d));
    double p = NGramUtils.calculateLinearInterpolationProbability("a", "a", "b", set, 0.5d, 0.25d, 0.25d);
    assertEquals(19d / 48d, p, 1e-15);
  }

  @Test
  void testDiscountOnlyObservedSuccessors() {
    Collection<String[]> set = new LinkedList<>();
    set.add(new String[] {"a", "b", "c", "d"});
    assertEquals(0.5d, NGramUtils.calculateMissingBigramProbabilityMass("a", 0.5d, set));
  }

  @Test
  void testDiscountEachSuccessorOnce() {
    Collection<Integer[]> set = new LinkedList<>();
    set.add(new Integer[] {1, 2, 1, 2, 1, 3});
    assertEquals(1d / 3d, NGramUtils.calculateMissingBigramProbabilityMass(1, 0.5d, set), 1e-15);
  }

  @Test
  void testDiscountKeepsSentenceEndMass() {
    Collection<String[]> set = new LinkedList<>();
    set.add(new String[] {"a", "a"});
    set.add(new String[] {});
    set.add(new String[] {"b", "c"});
    assertEquals(0.75d, NGramUtils.calculateMissingBigramProbabilityMass("a", 0.5d, set));
    assertEquals(1d, NGramUtils.calculateMissingBigramProbabilityMass("c", 1d, set));
  }

  @Test
  void testUnrelatedSentenceDoesNotChangeDiscount() {
    Collection<String[]> set = new LinkedList<>();
    set.add(new String[] {"a", "a", "a"});
    double original = NGramUtils.calculateMissingBigramProbabilityMass("a", 0.25d, set);
    set.add(new String[] {"x", "y"});
    assertEquals(original, NGramUtils.calculateMissingBigramProbabilityMass("a", 0.25d, set), 1e-15);
  }

  @Test
  void testDiscountBoundaries() {
    Collection<String[]> set = new LinkedList<>();
    set.add(new String[] {});
    assertEquals(1d, NGramUtils.calculateMissingBigramProbabilityMass("a", 0.5d, set));
    set.add(new String[] {"x", "y", "x"});
    assertTrue(NGramUtils.calculateMissingBigramProbabilityMass("a", 0d, set).isNaN());
    assertEquals(Double.POSITIVE_INFINITY, NGramUtils.calculateMissingBigramProbabilityMass("a", 0.5d, set));
    assertEquals(0.5d, NGramUtils.calculateMissingBigramProbabilityMass("x", 0d, set));
  }

  @Test
  void testTrigram() {
    Collection<String[]> set = new LinkedList<>();
    set.add(new String[] {"<s>", "I", "am", "Sam", "</s>"});
    set.add(new String[] {"<s>", "Sam", "I", "am", "</s>"});
    set.add(new String[] {"<s>", "I", "do", "not", "like", "green", "eggs", "and", "ham", "</s>"});
    set.add(new String[] {});
    Double d = NGramUtils.calculateTrigramMLProbability("I", "am", "Sam", set);
    assertEquals(Double.valueOf(0.5), d);
    d = NGramUtils.calculateTrigramMLProbability("Sam", "I", "am", set);
    assertEquals(Double.valueOf(1d), d);
  }

  @Test
  void testLinearInterpolation() {
    Collection<String[]> set = new LinkedList<>();
    set.add(new String[] {"the", "green", "book", "STOP"});
    set.add(new String[] {"my", "blue", "book", "STOP"});
    set.add(new String[] {"his", "green", "house", "STOP"});
    set.add(new String[] {"book", "STOP"});
    Double lambda = 1d / 3d;
    Double d = NGramUtils.calculateLinearInterpolationProbability("the", "green", "book", set, lambda, lambda, lambda);
    assertNotNull(d);
    assertTrue(d > 0);
    assertEquals(Double.valueOf(0.5714285714285714d), d, "wrong result");
  }

  @Test
  void testLinearInterpolation2() {
    Collection<String[]> set = new LinkedList<>();
    set.add(new String[] {"D", "N", "V", "STOP"});
    set.add(new String[] {"D", "N", "V", "STOP"});
    Double lambda = 1d / 3d;
    Double d = NGramUtils.calculateLinearInterpolationProbability("N", "V", "STOP", set, lambda, lambda, lambda);
    assertNotNull(d);
    assertTrue(d > 0);
    assertEquals(Double.valueOf(0.75d), d, "wrong result");
  }

}
