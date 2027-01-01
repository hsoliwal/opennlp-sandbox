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
package org.apache.opennlp.utils.anomalydetection;

import org.apache.opennlp.utils.TrainingExample;
import org.apache.opennlp.utils.TrainingSet;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * Testcase for {@link org.apache.opennlp.utils.anomalydetection.AnomalyDetectionUtils}
 */
class AnomalyDetectionUtilsTest {

  private TrainingSet symmetricSample() {
    TrainingSet set = new TrainingSet();
    set.add(new TrainingExample(new double[] {-2d, -0.5d}, 0d));
    set.add(new TrainingExample(new double[] {2d, 0.5d}, 0d));
    return set;
  }

  @Test
  void testGaussianDistributionProbabilityFromFitParameters() {
    TrainingSet trainingSet = symmetricSample();
    double[] mus = AnomalyDetectionUtils.fitMus(trainingSet);
    double[] sigmas = AnomalyDetectionUtils.fitSigmas(mus, trainingSet);
    assertArrayEquals(new double[] {0d, 0d}, mus);
    assertArrayEquals(new double[] {4d, 0.25d}, sigmas);
    TrainingExample mean = new TrainingExample(new double[] {0d, 0d}, 0d);
    assertEquals(1d / (2d * Math.PI),
        AnomalyDetectionUtils.getGaussianProbability(mean, mus, sigmas), 1e-15);
  }

  @Test
  void testGaussianDistributionProbabilityFromTrainingSet() {
    TrainingExample point = new TrainingExample(new double[] {2d, -0.5d}, 0d);
    assertEquals(Math.exp(-1d) / (2d * Math.PI),
        AnomalyDetectionUtils.getGaussianProbability(point, symmetricSample()), 1e-15);
  }

  @Test
  void testStandardNormalAtMean() {
    TrainingExample mean = new TrainingExample(new double[] {0d}, 0d);
    assertEquals(1d / Math.sqrt(2d * Math.PI),
        AnomalyDetectionUtils.getGaussianProbability(mean, new double[] {0d}, new double[] {1d}), 1e-15);
  }

  @Test
  void testOneStandardDeviationFromMean() {
    double[] mus = {3d};
    double[] variances = {4d};
    TrainingExample mean = new TrainingExample(new double[] {3d}, 0d);
    TrainingExample point = new TrainingExample(new double[] {5d}, 0d);
    double peak = AnomalyDetectionUtils.getGaussianProbability(mean, mus, variances);
    double offPeak = AnomalyDetectionUtils.getGaussianProbability(point, mus, variances);
    assertEquals(Math.exp(-0.5d), offPeak / peak, 1e-15);
  }

  @Test
  void testNarrowDensityCanExceedOne() {
    TrainingExample mean = new TrainingExample(new double[] {0d}, 0d);
    assertEquals(4d / Math.sqrt(2d * Math.PI),
        AnomalyDetectionUtils.getGaussianProbability(mean, new double[] {0d}, new double[] {0.0625d}), 1e-15);
  }

  @Test
  void testExtremeFeatureScalesCancel() {
    TrainingExample point = new TrainingExample(new double[6], 0d);
    double[] variances = {1e-250, 1e-250, 1e-250, 1e250, 1e250, 1e250};
    assertEquals(1d / Math.pow(2d * Math.PI, 3d),
        AnomalyDetectionUtils.getGaussianProbability(point, new double[6], variances), 1e-14);
  }

  @Test
  void testEmptyProductAndInvalidVariances() {
    TrainingExample point = new TrainingExample(new double[] {0d}, 0d);
    assertEquals(1d, AnomalyDetectionUtils.getGaussianProbability(point, new double[0], new double[0]));
    assertThrows(ArithmeticException.class, () ->
        AnomalyDetectionUtils.getGaussianProbability(point, new double[1], new double[1]));
    for (double invalid : new double[] {-1d, Double.NaN, Double.POSITIVE_INFINITY}) {
      assertThrows(NumberFormatException.class, () ->
          AnomalyDetectionUtils.getGaussianProbability(point, new double[1], new double[] {invalid}));
    }
  }
}
