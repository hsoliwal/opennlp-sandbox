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

import java.util.Collections;
import java.util.List;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class UpdatableSimpleNaiveBayesClassifierTest {

  @Test
  void refreshesPriorsWhenAnotherClassGrows() {
    var classifier = new UpdatableSimpleNaiveBayesClassifier();
    classifier.addExample("A", List.of("x"));
    assertEquals("A", classifier.calculateClass(List.of()));
    classifier.addExample("B", List.of("x"));
    classifier.addExample("B", List.of("x"));
    assertEquals("B", classifier.calculateClass(List.of()));
  }

  @Test
  void usesFullVocabularyInEitherTrainingOrder() {
    var first = new UpdatableSimpleNaiveBayesClassifier();
    var second = new UpdatableSimpleNaiveBayesClassifier();
    List<String> shortDoc = List.of("x");
    List<String> longDoc = List.of("y", "z", "z", "z");
    first.addExample("A", shortDoc);
    first.addExample("B", longDoc);
    second.addExample("B", longDoc);
    second.addExample("A", shortDoc);

    // With equal priors the likelihoods for y are 1/5 in A and 2/8 in B.
    assertEquals("B", first.calculateClass(List.of("y")));
    assertEquals("B", second.calculateClass(List.of("y")));
  }

  @Test
  void countsDocumentsWithNoTokens() {
    var classifier = new UpdatableSimpleNaiveBayesClassifier();
    classifier.addExample("A", List.of("x"));
    classifier.addExample("B", List.of());
    classifier.addExample("B", List.of());
    assertEquals("B", classifier.calculateClass(List.of()));
  }

  @Test
  void countsRepeatedTokensAcrossClasses() {
    var classifier = new UpdatableSimpleNaiveBayesClassifier();
    classifier.addExample("A", List.of("x", "y"));
    classifier.addExample("B", List.of("x", "x", "y"));
    assertEquals("B", classifier.calculateClass(List.of("x")));
  }

  @Test
  void selectsTheOnlyClassForALongDocument() {
    var classifier = new UpdatableSimpleNaiveBayesClassifier();
    List<String> document = Collections.nCopies(1_000_000, "unseen");
    assertNull(classifier.calculateClass(document));

    classifier.addExample("A", List.of("seen"));
    assertEquals("A", classifier.calculateClass(document));
  }
}
