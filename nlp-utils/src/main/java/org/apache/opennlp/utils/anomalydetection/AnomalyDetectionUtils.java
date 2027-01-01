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

/**
 * Utility class for anomaly detection
 */
public class AnomalyDetectionUtils {

  /**
   * calculate Mu distribution parameters for a {@link org.apache.opennlp.utils.TrainingSet}'s set of features
   *
   * @param inputs the {@link org.apache.opennlp.utils.TrainingSet} to fit
   * @return the <code>double[]</code> containing the Mu parameters for each feature
   */
  public static double[] fitMus(TrainingSet inputs) {
    assert inputs != null && inputs.size() > 0 : "empty dataset";
    int size = inputs.iterator().next().getInputs().length;
    double[] result = new double[size];
    for (int i = 0; i < size; i++) {
      for (TrainingExample trainingExample : inputs) {
        result[i] += trainingExample.getInputs()[i];
      }
      result[i] /= inputs.size();
    }
    return result;
  }

  /**
   * Calculates population variances, dividing by the training set size.
   *
   * @param mus    mean parameters
   * @param inputs the {@link TrainingSet} to fit
   * @return the variance of each feature in input order
   */
  public static double[] fitSigmas(double[] mus, TrainingSet inputs) {
    assert inputs != null && inputs.size() > 0 : "empty dataset";
    int size = inputs.iterator().next().getInputs().length;
    double[] result = new double[size];
    for (int i = 0; i < size; i++) {
      for (TrainingExample trainingExample : inputs) {
        result[i] += Math.pow(trainingExample.getInputs()[i] - mus[i], 2);
      }
      result[i] /= inputs.size();
    }
    return result;
  }

  /**
   * Returns the joint probability density for independent Gaussian features.
   * A density can exceed one.
   *
   * @param x      the input
   * @param mus    the means for the modeled features
   * @param sigmas the positive finite variances returned by {@link #fitSigmas(double[], TrainingSet)}
   * @return the joint density of the given input
   * @throws ArithmeticException if a variance is zero
   * @throws NumberFormatException if a variance is negative or nonfinite
   */
  public static double getGaussianProbability(TrainingExample x, double[] mus, double[] sigmas) {
    return calculateGaussianProbability(x, mus, sigmas);
  }

  /**
   * Fits an independent Gaussian to each feature and returns their joint density.
   *
   * @param x   the input
   * @param set the training set
   * @return the joint density of the given input
   * @throws ArithmeticException if a feature has zero variance
   */
  public static double getGaussianProbability(TrainingExample x, TrainingSet set) {
    double[] mus = fitMus(set);
    double[] sigmas = fitSigmas(mus, set);
    return calculateGaussianProbability(x, mus, sigmas);
  }

  private static double calculateGaussianProbability(TrainingExample x, double[] mus,
                                                     double[] sigmas) {
    assert mus.length == sigmas.length : "parameters not aligned";
    // Accumulate log densities so intermediate products cannot overflow or underflow.
    double logDensity = 0d;
    for (int i = 0; i < mus.length; i++) {
      double variance = sigmas[i];
      if (variance == 0d) {
        throw new ArithmeticException("Zero variance");
      }
      if (variance < 0d || !Double.isFinite(variance)) {
        throw new NumberFormatException("Expected a positive finite variance");
      }
      double z = (x.getInputs()[i] - mus[i]) / Math.sqrt(variance);
      if (Double.isNaN(z)) {
        throw new NumberFormatException("Undefined standardized observation");
      }
      logDensity -= 0.5d * (Math.log(2d * Math.PI) + Math.log(variance) + z * z);
    }
    return Math.exp(logDensity);
  }

}
