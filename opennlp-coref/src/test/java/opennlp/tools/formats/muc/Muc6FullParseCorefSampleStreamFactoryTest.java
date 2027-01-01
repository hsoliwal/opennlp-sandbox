/*
 * Licensed to the Apache Software Foundation (ASF) under one or more
 * contributor license agreements.  See the NOTICE file distributed with
 * this work for additional information regarding copyright ownership.
 * The ASF licenses this file to You under the Apache License, Version 2.0
 * (the "License"); you may not use this file except in compliance with
 * the License. You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package opennlp.tools.formats.muc;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.List;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import opennlp.tools.coref.AbstractCorefTest;
import opennlp.tools.coref.CorefSample;
import opennlp.tools.coref.mention.Parse;
import opennlp.tools.util.ObjectStream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

public class Muc6FullParseCorefSampleStreamFactoryTest extends AbstractCorefTest {

  private static final String MODEL_TOKENS = "opennlp-en-ud-ewt-tokens-1.3-2.5.4.bin";
  private static final String MODEL_PARSER = "en-parser-chunking.bin";
  private static final String MODEL_NER_PER = "en-ner-person.bin";
  private static final String MODEL_NER_ORG = "en-ner-organization.bin";

  @TempDir
  Path modelDirectory;

  private String[] args;

  // SUT
  private Muc6FullParseCorefSampleStreamFactory streamFactory;

  @BeforeAll
  public static void initEnv() throws IOException {
    Muc6FullParseCorefSampleStreamFactory.registerFactory();
    downloadVersion15Model(MODEL_PARSER);
    downloadVersion15Model(MODEL_NER_PER);
    downloadVersion15Model(MODEL_NER_ORG);
  }

  @BeforeEach
  public void setUp() throws IOException, NoSuchAlgorithmException {
    // The Maven test artifact carries the same English model as the original fixture.
    Path tokenizer = modelDirectory.resolve(MODEL_TOKENS);
    try (InputStream input = getClass().getResourceAsStream("/" + MODEL_TOKENS)) {
      assertNotNull(input, MODEL_TOKENS);
      byte[] bytes = input.readAllBytes();
      assertEquals("95139111197ba9f1165fc12be8d4cbac05ea3912f995d167efa1a0e04e3e649a",
          HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(bytes)));
      Files.write(tokenizer, bytes);
    }
    streamFactory= new Muc6FullParseCorefSampleStreamFactory();
    args = new String[]{"-data", Muc6FullParseCorefSampleStreamFactoryTest.class.
            getResource("/models/training/coref/muc").getPath(),
            "-tokenizerModel", tokenizer.toString(),
            "-parserModel", OPENNLP_DIR.resolve(MODEL_PARSER).toString(),
            "-personModel", OPENNLP_DIR.resolve(MODEL_NER_PER).toString(),
            "-organizationModel", OPENNLP_DIR.resolve(MODEL_NER_ORG).toString()
    };
  }

  @Test
  void testCreate() throws IOException {
    try (ObjectStream<CorefSample> samples = streamFactory.create(args)) {
      assertNotNull(samples);
      CorefSample cs = samples.read();
      assertNotNull(cs);
      List<Parse> parses = cs.getParses();
      assertNotNull(parses);
      assertEquals(17, parses.size());
    }
  }

}
