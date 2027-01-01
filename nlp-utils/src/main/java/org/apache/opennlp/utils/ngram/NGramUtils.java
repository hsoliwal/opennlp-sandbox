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
import java.util.HashSet;

/**
 * A utility class for calculating probabilities of tri/bi/uni-grams.
 * Counts include overlapping occurrences within each sentence.
 * A sequence cannot span two sentences.
 */
public class NGramUtils {

  private static <T> Double count(T x0, T x1, T x2, Collection<T[]> sentences) {
    double result = 0d;
    for (T[] sentence : sentences) {
      for (int i = 2; i < sentence.length; i++) {
        if (x0.equals(sentence[i - 2]) && x1.equals(sentence[i - 1]) && x2.equals(sentence[i])) {
          result++;
        }
      }
    }
    return result;
  }

  private static <T> Double count(T sequentWord, T precedingWord, Collection<T[]> set) {
    double result = 0d;
    for (T[] sentence : set) {
      for (int i = 1; i < sentence.length; i++) {
        if (precedingWord.equals(sentence[i - 1]) && sequentWord.equals(sentence[i])) {
          result++;
        }
      }
    }
    return result;
  }

  private static <T> Double count(T word, Collection<T[]> set) {
    Double result = 0d;
    for (T[] sentence : set) {
      for (T w : sentence) {
        if (word.equals(w))
          result++;
      }
    }
    return result;
  }

  public static <T> Double calculateLaplaceSmoothingProbability(T sequentWord, T precedingWord, Collection<T[]> set, Double k) {
    return (count(sequentWord, precedingWord, set) + k) / (count(precedingWord, set) + k * set.size());
  }

  public static <T> Double calculateBigramMLProbability(T sequentWord, T precedingWord, Collection<T[]> set) {
    return count(sequentWord, precedingWord, set) / count(precedingWord, set);
  }

  public static <T> Double calculateTrigramMLProbability(T x0, T x1, T x2, Collection<T[]> sentences) {
    return count(x0, x1, x2, sentences) / count(x1, x0, sentences);
  }

  public static Double calculateBigramPriorSmoothingProbability(String sequentWord, String precedingWord, Collection<String[]> set, Double k) {
    return (count(sequentWord, precedingWord, set) + k * calculateUnigramMLProbability(sequentWord, set)) / (count(precedingWord, set) + k * set.size());
  }

  public static <T> Double calculateUnigramMLProbability(T word, Collection<T[]> set) {
    double vocSize = 0d;
    for (T[] s : set) {
      vocSize += s.length;
    }
    return count(word, set) / vocSize;
  }

  public static <T> Double calculateLinearInterpolationProbability(T x0, T x1, T x2, Collection<T[]> sentences,
                                                                   Double lambda1, Double lambda2, Double lambda3) {
    assert lambda1 + lambda2 + lambda3 == 1 : "lambdas sum should be equals to 1";
    assert lambda1 > 0 && lambda2 > 0 && lambda3 > 0 : "lambdas should all be greater than 0";

    return lambda1 * calculateTrigramMLProbability(x0, x1, x2, sentences) +
            lambda2 * calculateBigramMLProbability(x2, x1, sentences) +
            lambda3 * calculateUnigramMLProbability(x2, sentences);

  }

  /**
   * Returns the mass left after absolute discounting. Each distinct successor of
   * {@code x1} contributes one discount, regardless of its frequency. Sentence-final
   * occurrences of {@code x1} leave one unit each because they have no successor.
   *
   * @param x1 the conditioning token
   * @param discount the amount removed from each observed bigram count, from zero to one
   * @param set the sentences to examine independently
   * @param <T> the token type
   * @return the residual fraction for an observed token, or one for an empty vocabulary.
   *         With a nonempty vocabulary and no occurrences of {@code x1}, the historical
   *         zero denominator gives NaN at zero discount and positive infinity otherwise.
   */
  public static <T> Double calculateMissingBigramProbabilityMass(T x1, Double discount, Collection<T[]> set) {
    Collection<T> successors = new HashSet<>();
    double occurrences = 0d;
    double endings = 0d;
    boolean hasTokens = false;
    for (T[] sentence : set) {
      hasTokens |= sentence.length > 0;
      for (int i = 0; i < sentence.length; i++) {
        if (x1.equals(sentence[i])) {
          occurrences++;
          if (i + 1 == sentence.length) {
            endings++;
          } else {
            successors.add(sentence[i + 1]);
          }
        }
      }
    }
    if (occurrences == 0d) {
      // Keep the previous zero-denominator result for an absent context.
      return hasTokens ? discount / occurrences : 1d;
    }
    return (endings + discount * successors.size()) / occurrences;
  }

}
